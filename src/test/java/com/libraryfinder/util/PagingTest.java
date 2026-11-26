package com.libraryfinder.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 2단계 검증 "2페이지로 가면 21번째 결과부터" 의 계산 부분. */
class PagingTest {

    @Test
    void 두번째_페이지는_21번째부터_40번째까지() {
        Paging p = new Paging(45, 2, 20, 20);
        assertEquals(3, p.totalPages());
        assertEquals(21, p.firstItem());
        assertEquals(40, p.lastItem());
        assertTrue(p.hasPrev());
        assertTrue(p.hasNext());
    }

    @Test
    void 마지막_페이지는_받은_건수만큼만() {
        Paging p = new Paging(45, 3, 20, 5);
        assertEquals(41, p.firstItem());
        assertEquals(45, p.lastItem());
        assertFalse(p.hasNext());
    }

    @Test
    void 딱_나누어떨어지면_페이지가_하나_더_생기지_않는다() {
        assertEquals(2, new Paging(40, 1, 20, 20).totalPages());
        assertEquals(1, new Paging(1, 1, 20, 1).totalPages());
    }

    @Test
    void 결과_0건과_페이지_범위_밖은_다르다() {
        Paging zero = new Paging(0, 1, 20, 0);
        assertEquals(0, zero.totalPages());
        assertFalse(zero.outOfRange(), "0건은 정상 결과");
        assertFalse(zero.hasNext());

        Paging beyond = new Paging(45, 9, 20, 0);
        assertTrue(beyond.outOfRange(), "결과는 있는데 너무 큰 page");
        assertEquals(0, beyond.firstItem());
    }

    @Test
    void 잘못된_값은_만들_수_없다() {
        assertThrows(IllegalArgumentException.class, () -> new Paging(10, 0, 20, 0));
        assertThrows(IllegalArgumentException.class, () -> new Paging(-1, 1, 20, 0));
    }
}
