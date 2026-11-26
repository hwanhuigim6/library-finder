package com.libraryfinder.service;

import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.libraryfinder.api.ApiException;
import com.libraryfinder.api.Data4LibClient;
import com.libraryfinder.config.MissingConfigException;
import com.libraryfinder.dao.BookDao;
import com.libraryfinder.dao.FetchRecord;
import com.libraryfinder.dao.HoldingDao;
import com.libraryfinder.util.Times;
import com.libraryfinder.util.Validators;

/**
 * 책 1권 × 지역 범위 1개의 소장 도서관 수집 (PLAN.md 6장 R5).
 *  1. 최근 7일 안에 성공한 기록이 있고 force가 아니면 API를 부르지 않는다.
 *  2. 전 페이지를 모은다. 한 페이지라도 실패하면 전체 실패.
 *  3. 성공 → 한 트랜잭션으로 교체 저장. 실패 → 기록만 남기고 기존 소장 데이터는 그대로.
 */
public class HoldingCollector {

    private static final Logger LOG = Logger.getLogger(HoldingCollector.class.getName());

    /** [가정] 장서 데이터 갱신 주기가 문서에 없어 7일로 둔다. */
    public static final Duration FRESH_FOR = Duration.ofDays(7);

    private final Data4LibClient client;
    private final BookDao bookDao;
    private final HoldingDao holdingDao;

    public HoldingCollector(Data4LibClient client, BookDao bookDao, HoldingDao holdingDao) {
        this.client = client;
        this.bookDao = bookDao;
        this.holdingDao = holdingDao;
    }

    public CollectResult collect(String isbn13, String region, String dtlRegion, boolean force) {
        if (!Validators.isValidIsbn13(isbn13)) {
            return CollectResult.rejected("ISBN13 형식이 올바르지 않습니다: " + isbn13);
        }
        if (!Validators.isValidRegion(region) || !Validators.isValidDtlRegion(region, dtlRegion)) {
            return CollectResult.rejected("지역코드가 올바르지 않습니다: region=" + region + ", dtl_region=" + dtlRegion);
        }

        try {
            // holding_fetch가 book을 참조하므로 책 정보가 먼저 있어야 한다.
            if (bookDao.find(isbn13).isEmpty()) {
                return CollectResult.rejected("book 테이블에 없는 ISBN입니다. 책 정보부터 저장해야 합니다.");
            }

            LocalDateTime now = Times.now();
            FetchRecord existing = holdingDao.findFetch(isbn13, region, dtlRegion);
            if (!force && existing != null && existing.succeededAt() != null
                    && existing.succeededAt().isAfter(now.minus(FRESH_FOR))) {
                LOG.info("수집 생략(신선함): isbn=" + isbn13 + " " + scope(region, dtlRegion));
                return CollectResult.skipped(existing.succeededAtText());
            }

            LibraryPager.Result result;
            try {
                result = LibraryPager.fetchAll(
                        (pageNo, pageSize) -> client.libSrchByBook(isbn13, region, dtlRegion, pageNo, pageSize),
                        LibraryPager.PAGE_SIZE, LibraryPager.MAX_PAGES);
            } catch (ApiException e) {
                LOG.warning("수집 실패: isbn=" + isbn13 + " " + scope(region, dtlRegion) + " — " + e.getMessage());
                // 키가 없거나 하루 상한에 닿은 건 API를 부르지도 않은 것이므로 수집 기록에 실패로 남기지 않는다.
                if (e.getKind().attempted()) {
                    holdingDao.recordFailure(isbn13, region, dtlRegion, e.getMessage(), now);
                }
                return CollectResult.failed(e.getMessage());
            }

            if (result.duplicates() > 0) {
                LOG.warning("같은 도서관이 여러 번 와서 " + result.duplicates() + "건을 제거했습니다: isbn=" + isbn13);
            }
            int saved = holdingDao.saveSuccess(isbn13, region, dtlRegion, result.numFound(), result.libraries(), now);
            LOG.info("수집 저장: isbn=" + isbn13 + " " + scope(region, dtlRegion)
                    + " numFound=" + result.numFound() + " saved=" + saved + " pages=" + result.pagesFetched());
            return CollectResult.collected(result.numFound(), saved, result.pagesFetched(), result.duplicates());

        } catch (MissingConfigException e) {
            return CollectResult.failed(e.getMessage());
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "수집 중 DB 오류: isbn=" + isbn13, e);
            tryRecordFailure(isbn13, region, dtlRegion, "DB 저장 실패 (서버 로그 참고)");
            return CollectResult.failed("DB 저장 오류 (서버 로그 참고)");
        }
    }

    /** 로그용 "region=11" 또는 "region=11 dtl=11230". */
    private static String scope(String region, String dtlRegion) {
        return "region=" + region + (dtlRegion == null || dtlRegion.isEmpty() ? "" : " dtl=" + dtlRegion);
    }

    /** DB 저장 실패를 기록하려는 시도. DB 자체가 문제면 이것도 실패할 수 있으므로 로그만 남긴다. */
    private void tryRecordFailure(String isbn13, String region, String dtlRegion, String reason) {
        try {
            holdingDao.recordFailure(isbn13, region, dtlRegion, reason, Times.now());
        } catch (SQLException | RuntimeException e) {
            LOG.log(Level.WARNING, "실패 기록도 저장하지 못했습니다", e);
        }
    }
}
