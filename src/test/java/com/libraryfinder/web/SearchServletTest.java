package com.libraryfinder.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.libraryfinder.api.dto.BookInfo;

/** 담기 후 돌아갈 주소와 검색 결과 한 줄 만들기 (서버 없이). */
class SearchServletTest {

    @Test
    void 돌아갈_주소는_검색어를_인코딩해_만든다() {
        assertEquals("/lf/search", SearchServlet.url("/lf", "", 3));
        assertEquals("/lf/search?title=%EC%86%8C%EB%85%84", SearchServlet.url("/lf", "소년", 1));
        assertEquals("/lf/search?title=a&page=2", SearchServlet.url("/lf", "a", 2));
    }

    @Test
    void 검색어로_주소를_바꾸거나_줄을_끊을_수_없다() {
        String url = SearchServlet.url("/lf", "x\r\nLocation: http://evil.example/#", 1);
        assertTrue(url.startsWith("/lf/search?title="), url);
        assertFalse(url.contains("\r") || url.contains("\n") || url.contains("#") || url.contains("://"), url);
    }

    @Test
    void ISBN이_올바를_때만_담을_수_있고_표지는_http만() {
        BookInfo ok = new BookInfo("9788936434120", "소년이 온다", "한강", "창비", "2014", "", "https://img/a.jpg");
        SearchRow row = SearchRow.of(ok, false);
        assertTrue(row.addable());
        assertEquals("https://img/a.jpg", row.coverUrl());

        BookInfo noIsbn = new BookInfo("", "옛날 책", "", "", "", "", "javascript:alert(1)");
        SearchRow bad = SearchRow.of(noIsbn, false);
        assertFalse(bad.addable());
        assertEquals(null, bad.coverUrl());
    }
}
