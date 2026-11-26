package com.libraryfinder.service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import com.libraryfinder.api.ApiException;
import com.libraryfinder.api.Data4LibClient;
import com.libraryfinder.api.dto.BookExistResult;
import com.libraryfinder.dao.LoanCheck;
import com.libraryfinder.dao.LoanCheckDao;
import com.libraryfinder.util.Times;

/**
 * 펼친 도서관 1곳의 대출 상태 조회 (PLAN.md 6장 R7).
 *  - 그 도서관이 소장한 선택 책만, 책마다 bookExist 1번.
 *  - 오늘 이미 성공한 조회가 있으면 부르지 않는다 (대출 상태는 "조회일 전날" 기준이라 하루 안에는 바뀌지 않는다).
 *  - 실패한 책은 그 행에 사유만 남기고 다음 책을 계속 조회한다.
 */
public class LoanCheckService {

    private static final Logger LOG = Logger.getLogger(LoanCheckService.class.getName());

    private final Data4LibClient client;
    private final LoanCheckDao dao;

    public LoanCheckService(Data4LibClient client, LoanCheckDao dao) {
        this.client = client;
        this.dao = dao;
    }

    /** @param firstError 실패가 있으면 첫 사유, 없으면 null */
    public record Outcome(int called, int skipped, int failed, String firstError) {
    }

    /** 오늘 성공한 조회가 없으면 true (기록 없음, 성공한 적 없음, 마지막 시도 실패, 어제 이전 조회). */
    static boolean needsCheck(LoanCheck c, LocalDate today) {
        return c == null || c.checkedAt() == null || c.lastError() != null
                || !c.checkedAt().toLocalDate().equals(today);
    }

    /** @param heldIsbns 이 도서관이 소장한 선택 책 (CompareDao.heldIsbns로 확인한 것) */
    public Outcome refresh(String libCode, List<String> heldIsbns) throws SQLException {
        LocalDateTime now = Times.now();
        LocalDate today = now.toLocalDate();
        Map<String, LoanCheck> existing = dao.find(libCode, heldIsbns);
        int called = 0;
        int skipped = 0;
        int failed = 0;
        String firstError = null;

        for (String isbn : heldIsbns) {
            if (!needsCheck(existing.get(isbn), today)) {
                LOG.info("대출 조회 생략(오늘 조회함): lib=" + libCode + " isbn=" + isbn);
                skipped++;
                continue;
            }
            called++;
            try {
                BookExistResult r = client.bookExist(libCode, isbn);
                dao.saveSuccess(libCode, isbn, r, today.minusDays(1), now);
                LOG.info("대출 조회 저장: lib=" + libCode + " isbn=" + isbn
                        + " hasBook=" + r.hasBook() + " loanAvailable=" + r.loanAvailable());
            } catch (ApiException e) {
                failed++;
                if (firstError == null) {
                    firstError = e.getMessage();
                }
                LOG.warning("대출 조회 실패: lib=" + libCode + " isbn=" + isbn + " — " + e.getMessage());
                // 키가 없거나 하루 상한에 닿아 부르지도 않은 것은 기록하지 않는다 (HoldingCollector와 같은 규칙)
                if (e.getKind().attempted()) {
                    dao.recordFailure(libCode, isbn, e.getMessage(), now);
                }
            }
        }
        return new Outcome(called, skipped, failed, firstError);
    }
}
