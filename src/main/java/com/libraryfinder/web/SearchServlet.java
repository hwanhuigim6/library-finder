package com.libraryfinder.web;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import com.libraryfinder.api.ApiException;
import com.libraryfinder.api.Data4LibClient;
import com.libraryfinder.api.dto.BookSearchPage;
import com.libraryfinder.config.MissingConfigException;
import com.libraryfinder.dao.WishDao;
import com.libraryfinder.util.Paging;
import com.libraryfinder.util.Validators;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 화면 1 — 책 검색 (PLAN.md 6장 R1). GET /search?title=…&page=…
 *
 * 검색 결과는 저장하지 않으므로 GET에서 정보나루를 직접 부르는 유일한 화면이다.
 * DB에서는 관심 목록 ISBN만 읽어 [담김]을 표시한다.
 * "결과 0건"(정상)과 "API 실패"는 서로 다른 속성(paging.numFound == 0 / apiError)으로 넘긴다 (PLAN.md 8장).
 */
@WebServlet("/search")
public class SearchServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    static final int PAGE_SIZE = 20;      // 매뉴얼 기본값과 같다
    static final int MAX_PAGE = 1000;     // [가정] 주소창에 터무니없는 page를 넣는 것만 막는다
    static final int MAX_TITLE = 100;     // [가정]

    private Data4LibClient client;
    private WishDao wishDao;

    @Override
    public void init() {
        this.client = new Data4LibClient();
        this.wishDao = new WishDao();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String title = Validators.trimToEmpty(req.getParameter("title"));
        int page = Validators.parsePage(req.getParameter("page"), MAX_PAGE);
        req.setAttribute("title", title);
        req.setAttribute("page", page);
        req.setAttribute("flash", Flash.take(req));

        // 1) DB: 이미 담은 책 (실패해도 검색은 보여 준다)
        Set<String> wished = Set.of();
        try {
            wished = wishDao.allIsbns(Visitor.id(req, resp));
            req.setAttribute("wishCount", wished.size());
        } catch (SQLException | MissingConfigException e) {
            req.setAttribute("dbError", Errors.db("관심 목록을 읽지", e) + " [담김] 표시 없이 검색 결과만 보여 줍니다.");
        }

        // 2) 정보나루 검색
        if (title.length() > MAX_TITLE) {
            req.setAttribute("inputError", "검색어는 " + MAX_TITLE + "자까지 입력할 수 있습니다.");
        } else if (!title.isEmpty()) {
            try {
                BookSearchPage result = client.searchByTitle(title, page, PAGE_SIZE);
                Set<String> wishedFinal = wished;
                List<SearchRow> rows = result.books().stream()
                        .map(book -> SearchRow.of(book, wishedFinal.contains(book.isbn13())))
                        .toList();
                req.setAttribute("rows", rows);
                req.setAttribute("paging", new Paging(result.numFound(), page, PAGE_SIZE, rows.size()));
            } catch (ApiException e) {
                req.setAttribute("apiError", e.getMessage());
            }
        }

        req.getRequestDispatcher("/WEB-INF/views/search.jsp").forward(req, resp);
    }

    /** 검색 화면 주소 (담기 후 돌아올 때). 검색어는 URL 인코딩해서 넣으므로 주소가 다른 곳으로 바뀌지 않는다. */
    static String url(String contextPath, String title, int page) {
        StringBuilder sb = new StringBuilder(contextPath).append("/search");
        if (!title.isEmpty()) {
            sb.append("?title=").append(URLEncoder.encode(title, StandardCharsets.UTF_8));
            if (page > 1) {
                sb.append("&page=").append(page);
            }
        }
        return sb.toString();
    }
}
