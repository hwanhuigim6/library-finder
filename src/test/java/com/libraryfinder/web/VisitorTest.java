package com.libraryfinder.web;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 공개 배포: 방문자 ID (쿠키 값) 형식. 쿠키에 다른 값을 넣어 와도 새 ID를 받게 된다. */
class VisitorTest {

    @Test
    void 새_ID는_32자리_16진수이고_매번_다르다() {
        String a = Visitor.newId();
        String b = Visitor.newId();
        assertTrue(Visitor.isValid(a), a);
        assertNotEquals(a, b);
    }

    @Test
    void 형식이_틀린_쿠키값은_받지_않는다() {
        assertFalse(Visitor.isValid(null));
        assertFalse(Visitor.isValid("legacy"));
        assertFalse(Visitor.isValid("' OR 1=1 --"));
        assertFalse(Visitor.isValid("ABCDEF0123456789ABCDEF0123456789"));   // 대문자는 만들지 않는다
        assertFalse(Visitor.isValid("0123456789abcdef0123456789abcde"));    // 31자리
    }
}
