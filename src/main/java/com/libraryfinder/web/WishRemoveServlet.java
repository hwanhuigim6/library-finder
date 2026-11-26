package com.libraryfinder.web;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

import com.libraryfinder.api.dto.BookInfo;
import com.libraryfinder.config.MissingConfigException;
import com.libraryfinder.dao.BookDao;
import com.libraryfinder.dao.WishDao;
import com.libraryfinder.util.Validators;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * [빼기] (PLAN.md 6장 R4). POST /wishlist/remove (isbn13 + 화면의 정렬·지역·체크 상태)
 *
 * wish_item 행만 지운다. book과 수집 기록(holding_fetch, holding)은 남긴다.
 * 처리 후 /wishlist로 redirect (PRG). 화면에서 고르던 지역·체크 상태는 그대로 이어 간다.
 */
@WebServlet("/wishlist/remove")
public class WishRemoveServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private WishDao wishDao;
    private BookDao bookDao;

    @Override
    public void init() {
        this.wishDao = new WishDao();
        this.bookDao = new BookDao();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String isbn = Validators.normalizeIsbn(req.getParameter("isbn13"));
        if (!Validators.isValidIsbn13(isbn)) {
            Flash.put(req, "warning", "ISBN13 형식이 올바르지 않아 아무것도 빼지 않았습니다.");
        } else {
            remove(req, Visitor.id(req, resp), isbn);
        }
        resp.sendRedirect(WishlistServlet.backUrl(req, isbn));
    }

    private void remove(HttpServletRequest req, String ownerId, String isbn) {
        try {
            Optional<BookInfo> book = bookDao.find(isbn);
            String name = book.map(b -> "『" + b.title() + "』").orElse("ISBN " + isbn);
            if (wishDao.remove(ownerId, isbn)) {
                Flash.put(req, "success", name + " — 관심 목록에서 뺐습니다. 책 정보와 예전 수집 기록은 지우지 않았습니다.");
            } else {
                Flash.put(req, "info", name + " — 이미 관심 목록에 없습니다.");
            }
        } catch (MissingConfigException e) {
            Flash.put(req, "danger", e.getMessage());
        } catch (SQLException e) {
            Flash.put(req, "danger", Errors.db("빼지", e));
        }
    }
}
