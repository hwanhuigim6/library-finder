package com.libraryfinder.web;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.IntStream;

import com.libraryfinder.config.MissingConfigException;
import com.libraryfinder.dao.BookDao;
import com.libraryfinder.dao.CompareDao;
import com.libraryfinder.dao.LoanCheckDao;
import com.libraryfinder.dao.RegionDao;
import com.libraryfinder.dao.WishDao;
import com.libraryfinder.dao.WishItem;
import com.libraryfinder.service.CompareService;
import com.libraryfinder.service.RegionCatalog;
import com.libraryfinder.service.Selection;
import com.libraryfinder.util.Validators;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 화면 3 — 비교 결과 (PLAN.md 6장 R6). GET /compare?isbn=…&isbn=…&region=11&dtl=11230&min=1
 *
 * DB만 읽는다 (수집은 POST /collect가 끝냈다). 새로고침·뒤로 가기로 수집이 다시 실행되지 않는다.
 * 주소의 값은 /collect와 같은 규칙(Selection)으로 다시 검증한다.
 */
@WebServlet("/compare")
public class CompareServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private WishDao wishDao;
    private RegionDao regionDao;
    private CompareService compareService;

    @Override
    public void init() {
        this.wishDao = new WishDao();
        this.regionDao = new RegionDao();
        this.compareService = new CompareService(new BookDao(), new CompareDao(), new LoanCheckDao());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("flash", Flash.take(req));
        try {
            RegionCatalog regions = regionDao.load();
            Selection.Check check = Selection.check(req.getParameterValues("isbn"),
                    req.getParameter("region"), req.getParameter("dtl"), regions, wishDao.allIsbns(Visitor.id(req, resp)));
            if (!check.ok()) {
                req.setAttribute("errors", check.errors());
            } else {
                Selection s = check.selection();
                int n = s.isbns().size();
                int min = Validators.parsePage(req.getParameter("min"), n);   // 1..n, 이상한 값은 1
                req.setAttribute("selection", s);
                req.setAttribute("regionLabel", regions.label(s.region(), s.dtl()));
                String open = Validators.trimToEmpty(req.getParameter("open"));
                req.setAttribute("view", compareService.build(s, min,
                        open.matches(LoanCheckServlet.LIB_CODE) ? open : null));
                req.setAttribute("compareUrl", url(req.getContextPath(), s, min));   // 펼침 닫기
                req.setAttribute("minOptions", minOptions(n));
                req.setAttribute("wishlistUrl",
                        WishlistServlet.url(req.getContextPath(), WishItem.Sort.ADDED, s.region(), s.dtl(), s.isbns()));
            }
        } catch (SQLException | MissingConfigException e) {
            req.setAttribute("dbError", Errors.db("결과를 읽지", e));
        }
        req.getRequestDispatcher("/WEB-INF/views/compare.jsp").forward(req, resp);
    }

    /** /compare?region=…&dtl=…&isbn=…&min=… (검증된 Selection에서만 만든다. 값은 URL 인코딩) */
    static String url(String contextPath, Selection s, int min) {
        StringBuilder sb = new StringBuilder(contextPath).append("/compare?region=").append(enc(s.region()));
        if (!s.dtl().isEmpty()) {
            sb.append("&dtl=").append(enc(s.dtl()));
        }
        for (String isbn : s.isbns()) {
            sb.append("&isbn=").append(enc(isbn));
        }
        if (min > 1) {
            sb.append("&min=").append(min);
        }
        return sb.toString();
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    /** "최소 N권 이상 소장" 선택지: 1 … 선택 권수. */
    static List<Integer> minOptions(int n) {
        return IntStream.rangeClosed(1, n).boxed().toList();
    }
}
