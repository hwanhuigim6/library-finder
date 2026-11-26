package com.libraryfinder.web;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.libraryfinder.api.Data4LibClient;
import com.libraryfinder.config.MissingConfigException;
import com.libraryfinder.dao.BookDao;
import com.libraryfinder.dao.HoldingDao;
import com.libraryfinder.dao.RegionDao;
import com.libraryfinder.dao.WishDao;
import com.libraryfinder.service.CollectResult;
import com.libraryfinder.service.HoldingCollector;
import com.libraryfinder.service.RegionCatalog;
import com.libraryfinder.service.Selection;
import com.libraryfinder.util.Validators;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * [이 책들로 도서관 찾기], [다시 수집] (PLAN.md 6장 R5). POST /collect (isbn[], region, dtl, force[], min)
 *
 * 1. 비교 조건 검증 (Selection: 1–10권, 관심 목록에 있음, 지역이 region 표와 맞음). 걸리면 /wishlist로 돌아가 이유를 보여 준다.
 * 2. 책마다 소장 도서관 수집 (HoldingCollector: 7일 안에 성공한 기록이 있으면 API를 부르지 않음, 실패해도 다음 책은 계속).
 * 3. /compare로 redirect (PRG: 결과 화면을 새로고침해도 수집이 다시 실행되지 않는다).
 *
 * force: "all"이면 모든 책, ISBN이면 그 책만 7일 규칙을 무시하고 다시 받는다.
 */
@WebServlet("/collect")
public class CollectServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private WishDao wishDao;
    private RegionDao regionDao;
    private HoldingCollector collector;

    @Override
    public void init() {
        this.wishDao = new WishDao();
        this.regionDao = new RegionDao();
        this.collector = new HoldingCollector(new Data4LibClient(), new BookDao(), new HoldingDao());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Selection.Check check;
        try {
            RegionCatalog regions = regionDao.load();
            check = Selection.check(req.getParameterValues("isbn"),
                    req.getParameter("region"), req.getParameter("dtl"), regions, wishDao.allIsbns(Visitor.id(req, resp)));
        } catch (MissingConfigException e) {
            Flash.put(req, "danger", e.getMessage());
            resp.sendRedirect(WishlistServlet.backUrl(req, null));
            return;
        } catch (SQLException e) {
            Flash.put(req, "danger", Errors.db("비교 조건을 확인하지", e));
            resp.sendRedirect(WishlistServlet.backUrl(req, null));
            return;
        }
        if (!check.ok()) {
            Flash.put(req, "warning", "도서관 찾기를 시작하지 않았습니다 — " + String.join(" ", check.errors()));
            resp.sendRedirect(WishlistServlet.backUrl(req, null));
            return;
        }

        Selection s = check.selection();
        Set<String> force = forceSet(req.getParameterValues("force"));
        Summary summary = new Summary();
        for (String isbn : s.isbns()) {
            boolean forceThis = force.contains("all") || force.contains(isbn);
            summary.add(collector.collect(isbn, s.region(), s.dtl(), forceThis));
        }
        Flash.put(req, summary.level(), summary.message(s.isbns().size()));

        int min = Validators.parsePage(req.getParameter("min"), s.isbns().size());
        resp.sendRedirect(CompareServlet.url(req.getContextPath(), s, min));
    }

    private static Set<String> forceSet(String[] raw) {
        Set<String> out = new LinkedHashSet<>();
        if (raw != null) {
            for (String r : raw) {
                String v = Validators.trimToEmpty(r);
                if (v.equals("all") || Validators.isValidIsbn13(v)) {
                    out.add(v);
                }
            }
        }
        return out;
    }

    /** 책마다 수집 결과를 모아 한 줄 안내로 만든다. 책별 상태·사유는 결과 화면의 "수집 현황"이 DB에서 보여 준다. */
    static final class Summary {
        int collected;
        int skipped;
        int failed;
        final List<String> reasons = new ArrayList<>();

        void add(CollectResult r) {
            switch (r.status()) {
                case COLLECTED -> collected++;
                case SKIPPED_FRESH -> skipped++;
                case FAILED, REJECTED -> {
                    failed++;
                    if (!reasons.contains(r.message())) {
                        reasons.add(r.message());
                    }
                }
            }
        }

        String level() {
            return failed == 0 ? "success" : (failed == collected + skipped + failed ? "danger" : "warning");
        }

        String message(int total) {
            StringBuilder sb = new StringBuilder("선택한 ").append(total).append("권 — ");
            List<String> parts = new ArrayList<>();
            if (collected > 0) {
                parts.add("새로 수집 " + collected + "권");
            }
            if (skipped > 0) {
                parts.add("최근 7일 안에 받은 데이터 사용 " + skipped + "권 (API 호출 안 함)");
            }
            if (failed > 0) {
                parts.add("수집 실패 " + failed + "권");
            }
            sb.append(String.join(", ", parts)).append('.');
            if (!reasons.isEmpty()) {
                sb.append(' ').append(reasons.get(0));   // "수집 실패: (사유) — 기존 소장 데이터는 바꾸지 않았습니다."
                if (reasons.size() > 1) {
                    sb.append(" (그 밖의 사유는 수집 현황 참고)");
                }
            }
            return sb.toString();
        }
    }
}
