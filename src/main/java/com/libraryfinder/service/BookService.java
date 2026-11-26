package com.libraryfinder.service;

import java.sql.SQLException;
import java.util.Optional;

import com.libraryfinder.api.ApiException;
import com.libraryfinder.api.Data4LibClient;
import com.libraryfinder.api.dto.BookInfo;
import com.libraryfinder.dao.BookDao;
import com.libraryfinder.util.Times;

/**
 * 책 정보 저장. 화면에서 온 값을 그대로 믿지 않고, ISBN으로 정보나루에 다시 물어본 결과만 저장한다 (PLAN.md 6장 R2).
 */
public class BookService {

    private final Data4LibClient client;
    private final BookDao bookDao;

    public BookService(Data4LibClient client, BookDao bookDao) {
        this.client = client;
        this.bookDao = bookDao;
    }

    /**
     * DB에 있으면 그대로, 없으면 정보나루에서 받아 저장한다.
     *
     * @return 책 정보. 정보나루에 그 ISBN이 없으면(정상 0건) 빈 Optional.
     * @throws ApiException 정보나루 호출 실패 (이때는 아무것도 저장하지 않음)
     */
    public Optional<BookInfo> findOrFetch(String isbn13) throws ApiException, SQLException {
        Optional<BookInfo> saved = bookDao.find(isbn13);
        if (saved.isPresent()) {
            return saved;
        }
        Optional<BookInfo> fetched = client.searchByIsbn(isbn13).books().stream()
                .filter(book -> isbn13.equals(book.isbn13()))
                .filter(book -> !book.title().isEmpty())
                .findFirst();
        if (fetched.isPresent()) {
            bookDao.upsert(fetched.get(), Times.now());
        }
        return fetched;
    }
}
