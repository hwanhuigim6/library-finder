package com.libraryfinder.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.libraryfinder.api.dto.BookInfo;
import com.libraryfinder.api.dto.LibraryInfo;
import com.libraryfinder.dao.CompareDao.FetchRow;
import com.libraryfinder.dao.CompareDao.LibraryCount;
import com.libraryfinder.dao.FetchRecord;
import com.libraryfinder.dao.LoanCheck;
import com.libraryfinder.util.Validators;

/**
 * 화면 3에 그릴 것 전부 (PLAN.md 4장, 7장). DB에서 읽은 행을 assemble()이 화면용으로 묶는다 — DB 없이 단위 테스트한다.
 *
 * @param books        선택한 책 (선택 순서), 책마다 수집 상태
 * @param total        분모 n = 선택한 권수. 실패한 책이 있어도 바꾸지 않는다
 * @param unknownCount 확인 불가 권수 (수집 기록 없음 + 한 번도 성공 못 함) — 어느 도서관에서도 미소장으로 세지 않는다
 * @param min          "최소 N권 이상 소장" 필터 (집계 SQL의 HAVING 값)
 * @param libraries    min권 이상 소장한 도서관, 소장 권수 많은 순 → 도서관명 순 (SQL 순서 그대로)
 */
public record CompareView(List<BookRow> books, int total, int unknownCount, int min, List<LibraryRow> libraries) {

    /** 수집 현황 한 줄. record가 null이면 아직 수집 안 함. JSP에서는 b.succeededAtText() 처럼 메서드로 부른다 (record). */
    public record BookRow(BookInfo book, FetchStatus status, FetchRecord record, int libraryCount) {

        public String succeededAtText() {
            return record == null ? "" : record.succeededAtText();
        }

        public String lastAttemptAtText() {
            return record == null ? "" : record.lastAttemptAtText();
        }

        public String lastError() {
            return record == null ? null : record.lastError();
        }
    }

    /**
     * 결과 도서관 한 곳.
     *
     * @param held        소장한 선택 책 (선택 순서)
     * @param missing     수집은 됐는데 이 도서관에 없는 선택 책 (확인 불가 책은 넣지 않는다 — 없는지 모르므로)
     * @param homepageUrl http(s)일 때만 값이 있다
     */
    public record LibraryRow(LibraryInfo library, int heldCount, List<BookInfo> held, List<BookInfo> missing,
                             String homepageUrl, boolean open, List<LoanRow> loans) {
    }

    /**
     * 펼친 도서관에서 소장 책 1권의 대출 상태 (5단계). check가 null이면 아직 조회 안 함.
     *
     * @param collectedAtText 그 책 소장 정보의 수집 시각 ("소장 정보: … 수집")
     */
    public record LoanRow(BookInfo book, LoanStatus status, LoanCheck check, String collectedAtText) {

        /** 예전에 성공한 값을 보여 주고 있지만 마지막 조회는 실패. */
        public boolean stale() {
            return check != null && check.checkedAt() != null && check.lastError() != null;
        }
    }

    public CompareView {
        books = List.copyOf(books);
        libraries = List.copyOf(libraries);
    }

    /** 집계에 쓸 수 있는 책 수 (정상 + 예전 데이터). */
    public int usableCount() {
        return total - unknownCount;
    }

    /** 선택한 책 모두 수집 기록이 없음 (주소창으로 바로 열었을 때). */
    public boolean nothingCollected() {
        return books.stream().allMatch(b -> b.status() == FetchStatus.NOT_COLLECTED);
    }

    /** 펼친 도서관 없이 (4단계 화면). */
    public static CompareView assemble(List<String> isbns, Map<String, BookInfo> bookInfo,
                                       Map<String, FetchRow> fetches, List<LibraryCount> counts,
                                       Map<String, Set<String>> heldByLibrary, int min) {
        return assemble(isbns, bookInfo, fetches, counts, heldByLibrary, min, null, Map.of());
    }

    /**
     * @param openLibCode 펼친 도서관 (없으면 null). 목록에 없는 코드면 아무것도 펼치지 않는다
     * @param loans       펼친 도서관의 loan_check 행 (ISBN → 행)
     */
    public static CompareView assemble(List<String> isbns, Map<String, BookInfo> bookInfo,
                                       Map<String, FetchRow> fetches, List<LibraryCount> counts,
                                       Map<String, Set<String>> heldByLibrary, int min,
                                       String openLibCode, Map<String, LoanCheck> loans) {
        List<BookRow> books = new ArrayList<>();
        int unknown = 0;
        for (String isbn : isbns) {
            FetchRow row = fetches.get(isbn);
            FetchRecord record = row == null ? null : row.record();
            FetchStatus status = FetchStatus.of(record);
            if (!status.hasUsableData()) {
                unknown++;
            }
            books.add(new BookRow(book(bookInfo, isbn), status, record, row == null ? 0 : row.libraryCount()));
        }

        List<LibraryRow> libraries = new ArrayList<>();
        for (LibraryCount lc : counts) {
            Set<String> heldIsbns = heldByLibrary.getOrDefault(lc.library().libCode(), Set.of());
            List<BookInfo> held = new ArrayList<>();
            List<BookInfo> missing = new ArrayList<>();
            for (BookRow b : books) {
                if (heldIsbns.contains(b.book().isbn13())) {
                    held.add(b.book());
                } else if (b.status().hasUsableData()) {
                    missing.add(b.book());
                }
            }
            boolean open = lc.library().libCode().equals(openLibCode);
            List<LoanRow> loanRows = new ArrayList<>();
            if (open) {
                for (BookRow b : books) {
                    if (heldIsbns.contains(b.book().isbn13())) {
                        LoanCheck c = loans.get(b.book().isbn13());
                        loanRows.add(new LoanRow(b.book(), LoanStatus.of(c), c, b.succeededAtText()));
                    }
                }
            }
            libraries.add(new LibraryRow(lc.library(), lc.heldCount(), held, missing,
                    Validators.safeHttpUrl(lc.library().homepage()), open, loanRows));
        }
        return new CompareView(books, isbns.size(), unknown, min, libraries);
    }

    /** book 행이 없을 리는 없지만(관심 목록 = book FK), 없더라도 화면이 깨지지 않게 ISBN만 있는 책으로 둔다. */
    private static BookInfo book(Map<String, BookInfo> bookInfo, String isbn) {
        BookInfo b = bookInfo.get(isbn);
        return b != null ? b : new BookInfo(isbn, "ISBN " + isbn, "", "", "", "", "");
    }
}
