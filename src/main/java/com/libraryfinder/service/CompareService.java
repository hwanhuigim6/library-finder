package com.libraryfinder.service;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import com.libraryfinder.dao.BookDao;
import com.libraryfinder.dao.CompareDao;
import com.libraryfinder.dao.CompareDao.LibraryCount;
import com.libraryfinder.dao.LoanCheck;
import com.libraryfinder.dao.LoanCheckDao;

/** 화면 3 데이터 (PLAN.md 6장 R6). 정보나루를 부르지 않고 DB만 읽는다. */
public class CompareService {

    private final BookDao bookDao;
    private final CompareDao compareDao;
    private final LoanCheckDao loanCheckDao;

    public CompareService(BookDao bookDao, CompareDao compareDao, LoanCheckDao loanCheckDao) {
        this.bookDao = bookDao;
        this.compareDao = compareDao;
        this.loanCheckDao = loanCheckDao;
    }

    /**
     * @param min         1 ≤ min ≤ 선택 권수 (호출하는 쪽에서 맞춰 둔다)
     * @param openLibCode 펼칠 도서관 (없으면 null) — 저장된 loan_check만 읽는다. 조회(bookExist)는 POST /loan-check가 한다
     */
    public CompareView build(Selection s, int min, String openLibCode) throws SQLException {
        List<LibraryCount> counts = compareDao.aggregate(s.isbns(), s.region(), s.dtl(), min);
        Map<String, LoanCheck> loans = Map.of();
        boolean listed = openLibCode != null
                && counts.stream().anyMatch(lc -> lc.library().libCode().equals(openLibCode));
        if (listed) {
            loans = loanCheckDao.find(openLibCode, s.isbns());
        }
        return CompareView.assemble(
                s.isbns(),
                bookDao.findAll(s.isbns()),
                compareDao.fetches(s.isbns(), s.region(), s.dtl()),
                counts,
                compareDao.heldIsbnsByLibrary(s.isbns(), s.region(), s.dtl()),
                min,
                listed ? openLibCode : null,
                loans);
    }
}
