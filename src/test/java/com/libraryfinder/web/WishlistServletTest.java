package com.libraryfinder.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.libraryfinder.dao.WishItem;

class WishlistServletTest {

    @Test
    void 돌아갈_주소_조립() {
        assertEquals("/lf/wishlist?sel=1", WishlistServlet.url("/lf", WishItem.Sort.ADDED, "", "", List.of()));
        assertEquals("/lf/wishlist?sel=1&sort=title&region=11&dtl=11230&isbn=9788936434120&isbn=9791190090018",
                WishlistServlet.url("/lf", WishItem.Sort.TITLE, "11", "11230",
                        List.of("9788936434120", "9791190090018")));
    }

    @Test
    void 정렬값은_정해진_것만() {
        assertEquals(WishItem.Sort.TITLE, WishItem.Sort.from("title"));
        assertEquals(WishItem.Sort.ADDED, WishItem.Sort.from("b.title; DROP TABLE book"));
        assertEquals(WishItem.Sort.ADDED, WishItem.Sort.from(null));
    }

    @Test
    void 주소에_줄바꿈이나_다른_사이트가_끼어들지_않는다() {
        // url()은 검증된 값만 받지만, 혹시 그대로 와도 인코딩되어 주소 구조가 바뀌지 않는다
        String u = WishlistServlet.url("", WishItem.Sort.ADDED, "11\r\nLocation: http://evil", "//evil.example", List.of());
        assertFalse(u.contains("\r") || u.contains("\n") || u.contains("//evil"), u);
    }
}
