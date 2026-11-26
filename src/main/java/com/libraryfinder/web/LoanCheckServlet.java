package com.libraryfinder.web;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import com.libraryfinder.api.Data4LibClient;
import com.libraryfinder.config.MissingConfigException;
import com.libraryfinder.dao.CompareDao;
import com.libraryfinder.dao.LoanCheckDao;
import com.libraryfinder.dao.RegionDao;
import com.libraryfinder.dao.WishDao;
import com.libraryfinder.service.LoanCheckService;
import com.libraryfinder.service.Selection;
import com.libraryfinder.util.Validators;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * [대출 상태 보기] (PLAN.md 6장 R7). POST /loan-check (libCode + 비교 조건 isbn[], region, dtl, min)
 *
 * 1. 비교 조건을 /collect와 같은 규칙으로 검증한다.
 * 2. 도서관 코드가 이 조건의 수집 결과에 있는 도서관인지 확인한다 (아니면 아무것도 부르지 않음).
 * 3. 그 도서관이 소장한 선택 책만 bookExist (오늘 조회분이 있으면 생략) → loan_check 저장.
 * 4. /compare?…&open=도서관코드#lib-도서관코드 로 redirect (PRG). 화면은 DB의 loan_check를 읽어 펼친다.
 */
@WebServlet("/loan-check")
public class LoanCheckServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** 도서관 코드 형식 [가정]: 영문·숫자 (실제 코드는 숫자, 가짜 서버는 FAKE001). 주소·HTML id에 그대로 넣으므로 좁게 받는다. */
    static final String LIB_CODE = "[A-Za-z0-9]{1,20}";

    private WishDao wishDao;
    private RegionDao regionDao;
    private CompareDao compareDao;
    private LoanCheckService service;

    @Override
    public void init() {
        this.wishDao = new WishDao();
        this.regionDao = new RegionDao();
        this.compareDao = new CompareDao();
        this.service = new LoanCheckService(new Data4LibClient(), new LoanCheckDao());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String libCode = Validators.trimToEmpty(req.getParameter("libCode"));
        try {
            Selection.Check check = Selection.check(req.getParameterValues("isbn"),
                    req.getParameter("region"), req.getParameter("dtl"), regionDao.load(), wishDao.allIsbns(Visitor.id(req, resp)));
            if (!check.ok()) {
                Flash.put(req, "warning", "대출 상태를 조회하지 않았습니다 — " + String.join(" ", check.errors()));
                resp.sendRedirect(WishlistServlet.backUrl(req, null));
                return;
            }
            Selection s = check.selection();
            int min = Validators.parsePage(req.getParameter("min"), s.isbns().size());
            String back = CompareServlet.url(req.getContextPath(), s, min);

            if (!libCode.matches(LIB_CODE)) {
                Flash.put(req, "warning", "도서관 코드 형식이 올바르지 않아 조회하지 않았습니다.");
                resp.sendRedirect(back);
                return;
            }
            List<String> held = compareDao.heldIsbns(libCode, s.isbns(), s.region(), s.dtl());
            if (held.isEmpty()) {
                Flash.put(req, "warning", "이 조건의 수집 결과에서 고른 책을 소장한 도서관이 아니라 조회하지 않았습니다.");
                resp.sendRedirect(back);
                return;
            }

            LoanCheckService.Outcome o = service.refresh(libCode, held);
            if (o.failed() > 0) {
                Flash.put(req, "warning", "대출 상태: " + held.size() + "권 중 " + o.failed() + "권 조회 실패 — " + o.firstError());
            } else if (o.called() == 0) {
                Flash.put(req, "info", "오늘 이미 조회한 대출 상태를 보여 줍니다 (정보나루 호출 안 함).");
            }
            // libCode는 LIB_CODE 형식으로 검증됨 → 주소와 #id에 그대로 넣어도 안전
            resp.sendRedirect(back + "&open=" + libCode + "#lib-" + libCode);
        } catch (MissingConfigException e) {
            Flash.put(req, "danger", e.getMessage());
            resp.sendRedirect(WishlistServlet.backUrl(req, null));
        } catch (SQLException e) {
            Flash.put(req, "danger", Errors.db("대출 상태를 조회하지", e));
            resp.sendRedirect(WishlistServlet.backUrl(req, null));
        }
    }
}
