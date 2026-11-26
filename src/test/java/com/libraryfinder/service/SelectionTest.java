package com.libraryfinder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 화면 2 검증 규칙 (PLAN.md 9장 3단계). 지역표는 실제 seed 파일로 만든다. */
class SelectionTest {

    private static RegionCatalog regions;
    private static List<String> books;      // 체크 숫자가 맞는 ISBN 12개
    private static Set<String> wished;

    @BeforeAll
    static void setUp() throws IOException {
        regions = RegionSeedTest.catalog();
        books = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            books.add(isbn(i));
        }
        wished = new LinkedHashSet<>(books);
    }

    /** 9791100000NN + 체크 숫자 */
    static String isbn(int n) {
        String body = String.format("9791100000%02d", n);
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int d = body.charAt(i) - '0';
            sum += i % 2 == 0 ? d : d * 3;
        }
        return body + (10 - sum % 10) % 10;
    }

    private static Selection.Check check(List<String> isbns, String region, String dtl) {
        return Selection.check(isbns.toArray(String[]::new), region, dtl, regions, wished);
    }

    @Test
    void 정상_1권과_10권_순서와_중복() {
        Selection.Check one = check(List.of(books.get(0)), "11", "");
        assertTrue(one.ok(), one.errors().toString());

        List<String> ten = new ArrayList<>(books.subList(0, 10));
        ten.add(books.get(3));                          // 같은 책이 두 번 와도 한 권
        Selection.Check c = check(ten, "11", "11230");
        assertTrue(c.ok(), c.errors().toString());
        assertEquals(books.subList(0, 10), c.selection().isbns());
        assertEquals("11230", c.selection().dtl());
        assertEquals("서울 강남구", regions.label("11", "11230"));
        assertEquals("서울 전체", regions.label("11", ""));
    }

    @Test
    void 영권과_11권은_거부() {
        Selection.Check zero = check(List.of(), "11", "");
        assertFalse(zero.ok());
        assertNull(zero.selection());
        assertTrue(zero.errors().get(0).contains("1권 이상"), zero.errors().toString());

        Selection.Check nullParam = Selection.check(null, "11", "", regions, wished);
        assertFalse(nullParam.ok());

        Selection.Check eleven = check(books.subList(0, 11), "11", "");
        assertFalse(eleven.ok());
        assertTrue(eleven.errors().get(0).contains("10권까지") && eleven.errors().get(0).contains("11권"),
                eleven.errors().toString());
    }

    @Test
    void 광역과_안_맞는_세부지역은_거부() {
        Selection.Check c = check(books.subList(0, 2), "11", "31010");   // 서울 + 경기 수원시
        assertFalse(c.ok());
        assertTrue(c.errors().get(0).contains("서울") && c.errors().get(0).contains("31010"), c.errors().toString());

        assertFalse(check(books.subList(0, 2), "11", "11999").ok());     // 앞자리는 맞지만 표에 없는 코드
        assertFalse(check(books.subList(0, 2), "23", "23030").ok());     // 매뉴얼에서 (코드삭제)
        assertFalse(check(books.subList(0, 2), "11", "<script>").ok());
    }

    @Test
    void 광역은_필수이고_표에_있어야_한다() {
        assertTrue(check(books.subList(0, 2), "", "").errors().contains("광역 지역을 고르세요."));
        assertFalse(check(books.subList(0, 2), "99", "").ok());
        assertFalse(check(books.subList(0, 2), "1", "").ok());
        assertTrue(check(books.subList(0, 2), " 39 ", "39020").ok());    // 앞뒤 공백은 정리
    }

    @Test
    void 관심_목록에_없거나_형식이_틀린_ISBN은_거부() {
        Selection.Check notWished = Selection.check(new String[] {books.get(0), isbn(50)}, "11", "", regions,
                Set.of(books.get(0)));
        assertFalse(notWished.ok());
        assertTrue(notWished.errors().get(0).contains("관심 목록에 없는"), notWished.errors().toString());

        String badCheckDigit = books.get(0).substring(0, 12) + ((books.get(0).charAt(12) - '0' + 1) % 10);
        assertFalse(check(List.of(badCheckDigit), "11", "").ok());
        assertFalse(check(List.of("abc"), "11", "").ok());
    }

    @Test
    void 지역표가_비어_있으면_거부() {
        Selection.Check c = Selection.check(new String[] {books.get(0)}, "11", "", RegionCatalog.of(List.of()), wished);
        assertFalse(c.ok());
        assertTrue(c.errors().get(0).contains("02_region_seed.sql"), c.errors().toString());
    }

    @Test
    void 터무니없이_많은_값은_하나씩_보지_않고_거부() {
        String[] many = new String[Selection.MAX_RAW_VALUES + 1];
        java.util.Arrays.fill(many, books.get(0));
        assertFalse(Selection.check(many, "11", "", regions, wished).ok());
    }
}
