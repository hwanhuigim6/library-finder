package com.libraryfinder.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ValidatorsTest {

    @Test
    void ISBN13_체크_숫자가_맞으면_통과() {
        assertTrue(Validators.isValidIsbn13("9788936434120"));
        // 공식 매뉴얼 예시에 나온 ISBN들
        assertTrue(Validators.isValidIsbn13("9788983921987"));
        assertTrue(Validators.isValidIsbn13("9788934939603"));
    }

    @Test
    void ISBN13_형식이_틀리면_거부() {
        assertFalse(Validators.isValidIsbn13("9788936434121"), "체크 숫자 틀림");
        assertFalse(Validators.isValidIsbn13("978893643412"), "12자리");
        assertFalse(Validators.isValidIsbn13("97889364341X0"));
        assertFalse(Validators.isValidIsbn13(null));
    }

    @Test
    void ISBN의_하이픈과_공백은_지우고_너무_긴_글자는_자른다() {
        assertEquals("9788936434120", Validators.normalizeIsbn(" 978-89-364-3412-0 "));
        assertEquals("", Validators.normalizeIsbn(null));

        assertEquals("가나다", Validators.clip("가나다", 3), "딱 맞으면 그대로");
        assertEquals("가나", Validators.clip("가나다", 2));
        assertEquals("가", Validators.clip("가📚", 2), "이모지를 반으로 자르지 않는다");
        assertEquals(null, Validators.clip(null, 3));
    }

    @Test
    void 광역_지역코드는_매뉴얼의_17개만() {
        assertEquals(17, Validators.REGIONS.size());
        assertTrue(Validators.isValidRegion("11"));
        assertTrue(Validators.isValidRegion("39"));
        assertFalse(Validators.isValidRegion("12"));
        assertFalse(Validators.isValidRegion(null));
    }

    @Test
    void 세부지역은_비었거나_광역과_앞자리가_같아야_한다() {
        assertTrue(Validators.isValidDtlRegion("11", ""));
        assertTrue(Validators.isValidDtlRegion("11", "11230"));
        assertFalse(Validators.isValidDtlRegion("11", "31010"), "경기 세부지역을 서울과 함께");
        assertFalse(Validators.isValidDtlRegion("11", "1123"));
    }

    @Test
    void page는_숫자가_아니면_1_범위를_넘으면_끝값() {
        assertEquals(1, Validators.parsePage(null, 1000));
        assertEquals(1, Validators.parsePage("abc", 1000));
        assertEquals(1, Validators.parsePage("-3", 1000));
        assertEquals(1, Validators.parsePage("0", 1000));
        assertEquals(2, Validators.parsePage(" 2 ", 1000));
        assertEquals(1000, Validators.parsePage("99999", 1000));
        assertEquals(1, Validators.parsePage("99999999999999", 1000), "int 범위를 넘는 값");
    }

    @Test
    void 화면에_넣는_주소는_http와_https만() {
        assertEquals("https://image.aladin.co.kr/a.jpg", Validators.safeHttpUrl(" https://image.aladin.co.kr/a.jpg "));
        assertEquals("http://x/a.jpg", Validators.safeHttpUrl("http://x/a.jpg"));
        assertEquals(null, Validators.safeHttpUrl("javascript:alert(1)"));
        assertEquals(null, Validators.safeHttpUrl("//evil.example/a.jpg"));
        assertEquals(null, Validators.safeHttpUrl(""));
        assertEquals(null, Validators.safeHttpUrl(null));
    }
}
