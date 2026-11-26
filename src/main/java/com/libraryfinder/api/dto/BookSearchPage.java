package com.libraryfinder.api.dto;

import java.util.List;

/** srchBooks 응답 한 페이지. numFound = 전체 검색결과 건수. */
public record BookSearchPage(int numFound, List<BookInfo> books) {

    public BookSearchPage {
        books = List.copyOf(books);
    }
}
