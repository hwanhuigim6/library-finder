package com.libraryfinder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.libraryfinder.api.dto.BookInfo;
import com.libraryfinder.api.dto.LibraryInfo;
import com.libraryfinder.dao.CompareDao.FetchRow;
import com.libraryfinder.dao.CompareDao.LibraryCount;
import com.libraryfinder.dao.FetchRecord;

/**
 * 화면 3 묶기 규칙 (PLAN.md 7장): 분모는 선택 권수 그대로, 확인 불가 책은 "없음"으로 세지 않는다.
 * 책 A·B 정상, C 예전 데이터(최신 실패), D 한 번도 성공 못 함, E 수집 기록 없음.
 */
class CompareViewTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 11, 22, 10, 15);

    private static BookInfo book(String isbn, String title) {
        return new BookInfo(isbn, title, "", "", "", "", "");
    }

    private static LibraryInfo lib(String code, String name, String homepage) {
        return new LibraryInfo(code, name, "", "", homepage, "", "", "", "");
    }

    private static FetchRow ok(String isbn, int libs) {
        return new FetchRow(new FetchRecord(1, isbn, "11", "", T, libs, T, null), libs);
    }

    private final List<String> isbns = List.of("A", "B", "C", "D", "E");
    private final Map<String, BookInfo> books = new LinkedHashMap<>();
    private final Map<String, FetchRow> fetches = new LinkedHashMap<>();

    CompareViewTest() {
        for (String i : isbns) {
            books.put(i, book(i, "책" + i));
        }
        fetches.put("A", ok("A", 2));
        fetches.put("B", ok("B", 1));
        fetches.put("C", new FetchRow(new FetchRecord(3, "C", "11", "", T.minusDays(3), 1, T, "HTTP 500"), 1));
        fetches.put("D", new FetchRow(new FetchRecord(4, "D", "11", "", null, null, T, "타임아웃"), 0));
        // E: 기록 없음
    }

    @Test
    void 상태와_확인_불가_수() {
        CompareView v = CompareView.assemble(isbns, books, fetches, List.of(), Map.of(), 1);
        assertEquals(5, v.total());
        assertEquals(2, v.unknownCount());          // D(확인 불가) + E(수집 안 함)
        assertEquals(3, v.usableCount());
        assertEquals(List.of(FetchStatus.OK, FetchStatus.OK, FetchStatus.STALE, FetchStatus.UNKNOWN,
                FetchStatus.NOT_COLLECTED), v.books().stream().map(CompareView.BookRow::status).toList());
        assertEquals("2026-11-19 10:15", v.books().get(2).succeededAtText());
        assertEquals("HTTP 500", v.books().get(2).lastError());
        assertNull(v.books().get(4).lastError());
        assertEquals("", v.books().get(4).succeededAtText());
        assertFalse(v.nothingCollected());
    }

    @Test
    void 도서관별_소장_책과_없는_책() {
        List<LibraryCount> counts = List.of(
                new LibraryCount(lib("L1", "가 도서관", "https://lib.example/"), 3),
                new LibraryCount(lib("L2", "나 도서관", "javascript:alert(1)"), 1));
        Map<String, Set<String>> held = Map.of("L1", Set.of("C", "A", "B"), "L2", Set.of("B"));

        CompareView v = CompareView.assemble(isbns, books, fetches, counts, held, 1);
        CompareView.LibraryRow l1 = v.libraries().get(0);
        assertEquals(3, l1.heldCount());
        assertEquals(List.of("책A", "책B", "책C"), l1.held().stream().map(BookInfo::title).toList());   // 선택 순서
        assertEquals(List.of(), l1.missing());   // D·E는 확인 불가라 "없음"에 넣지 않는다
        assertEquals("https://lib.example/", l1.homepageUrl());

        CompareView.LibraryRow l2 = v.libraries().get(1);
        assertEquals(List.of("책B"), l2.held().stream().map(BookInfo::title).toList());
        assertEquals(List.of("책A", "책C"), l2.missing().stream().map(BookInfo::title).toList());
        assertNull(l2.homepageUrl(), "javascript: 주소는 링크로 쓰지 않는다");
    }

    @Test
    void 주소창으로_바로_열어_아무것도_수집하지_않음() {
        CompareView v = CompareView.assemble(List.of("A", "B"), books, Map.of(), List.of(), Map.of(), 1);
        assertTrue(v.nothingCollected());
        assertEquals(2, v.unknownCount());
    }

    @Test
    void book_행이_없어도_깨지지_않음() {
        CompareView v = CompareView.assemble(List.of("Z"), Map.of(), Map.of(), List.of(), Map.of(), 1);
        assertEquals("ISBN Z", v.books().get(0).book().title());
    }
}
