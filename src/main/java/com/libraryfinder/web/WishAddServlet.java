package com.libraryfinder.web;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

import com.libraryfinder.api.ApiException;
import com.libraryfinder.api.Data4LibClient;
import com.libraryfinder.api.dto.BookInfo;
import com.libraryfinder.config.MissingConfigException;
import com.libraryfinder.dao.BookDao;
import com.libraryfinder.dao.WishDao;
import com.libraryfinder.service.BookService;
import com.libraryfinder.util.Times;
import com.libraryfinder.util.Validators;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * [담기] (PLAN.md 6장 R2). POST /wishlist/add (isbn13, 돌아갈 검색어 title, page)
 *
 * 화면이 보낸 것은 ISBN뿐이다. 제목·저자 같은 책 정보는 서버가 ISBN으로 정보나루에 다시 물어 확인한 것만 저장한다
 * (이미 book에 있으면 그것을 쓴다). 처리 후 검색 화면으로 redirect (PRG: 새로고침해도 다시 담기지 않음).
 *
 * 돌아갈 주소는 화면에서 받지 않고 검색어와 페이지로 서버가 다시 만든다 → 다른 사이트로 튀는 redirect가 생길 수 없다.
 */
@WebServlet("/wishlist/add")
public class WishAddServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private BookService bookService;
    private WishDao wishDao;

    @Override
    public void init() {
        this.bookService = new BookService(new Data4LibClient(), new BookDao());
        this.wishDao = new WishDao();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String isbn = Validators.normalizeIsbn(req.getParameter("isbn13"));
        String title = Validators.clip(Validators.trimToEmpty(req.getParameter("title")), SearchServlet.MAX_TITLE);
        int page = Validators.parsePage(req.getParameter("page"), SearchServlet.MAX_PAGE);

        String back = SearchServlet.url(req.getContextPath(), title, page);
        if (!Validators.isValidIsbn13(isbn)) {
            Flash.put(req, "warning", "ISBN13 형식이 올바르지 않아 담지 않았습니다.");
        } else {
            add(req, Visitor.id(req, resp), isbn);
            back += "#book-" + isbn;    // 담은 책 위치로 돌아간다 (isbn은 숫자 13자리로 검증됨)
        }
        resp.sendRedirect(back);
    }

    private void add(HttpServletRequest req, String ownerId, String isbn) {
        try {
            Optional<BookInfo> book = bookService.findOrFetch(isbn);
            if (book.isEmpty()) {
                // 정상 0건: 정보나루에 그 ISBN이 없다 (실패와 다른 메시지)
                Flash.put(req, "warning", "ISBN " + isbn + " — 정보나루 도서 검색에서 찾을 수 없어 담지 않았습니다 (결과 0건).");
            } else if (wishDao.add(ownerId, isbn, Times.now())) {
                Flash.put(req, "success", "『" + book.get().title() + "』 — 관심 목록에 담았습니다.");
            } else {
                Flash.put(req, "info", "『" + book.get().title() + "』 — 이미 관심 목록에 있습니다.");
            }
        } catch (ApiException e) {
            Flash.put(req, "danger", "책 정보를 확인하지 못해 담지 않았습니다 — " + e.getMessage());
        } catch (MissingConfigException e) {
            Flash.put(req, "danger", e.getMessage());
        } catch (SQLException e) {
            Flash.put(req, "danger", Errors.db("담지", e));
        }
    }
}
