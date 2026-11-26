package com.libraryfinder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.libraryfinder.api.ApiException;
import com.libraryfinder.api.ApiException.Kind;
import com.libraryfinder.api.dto.LibSrchPage;
import com.libraryfinder.api.dto.LibraryInfo;

/** 페이지 처리 규칙 (PLAN.md 2.2절, 8장). 가짜 페이지 제공자로 네트워크 없이 검증한다. */
class LibraryPagerTest {

    /** 전체 total곳을 pageSize씩 잘라 주는 가짜 API. 호출 횟수를 센다. */
    private static final class FakeApi implements LibraryPager.PageFetcher {
        final List<LibraryInfo> all;
        final int total;
        int calls;

        FakeApi(int total) {
            this.total = total;
            this.all = new ArrayList<>();
            for (int i = 1; i <= total; i++) {
                all.add(lib("L" + i));
            }
        }

        @Override
        public LibSrchPage fetch(int pageNo, int pageSize) throws ApiException {
            calls++;
            int from = Math.min((pageNo - 1) * pageSize, all.size());
            int to = Math.min(from + pageSize, all.size());
            List<LibraryInfo> slice = all.subList(from, to);
            return new LibSrchPage(total, slice.size(), slice);
        }
    }

    private static LibraryInfo lib(String code) {
        return new LibraryInfo(code, "도서관 " + code, "", "", "", "", "", "", "");
    }

    @Test
    void 마지막_페이지까지_모은다() throws ApiException {
        FakeApi api = new FakeApi(250);
        LibraryPager.Result r = LibraryPager.fetchAll(api, 100, 50);

        assertEquals(3, api.calls, "100 + 100 + 50");
        assertEquals(250, r.numFound());
        assertEquals(250, r.libraries().size());
        assertEquals(0, r.duplicates());
    }

    @Test
    void 딱_떨어지면_빈_페이지를_더_부르지_않는다() throws ApiException {
        FakeApi api = new FakeApi(200);
        LibraryPager.fetchAll(api, 100, 50);
        assertEquals(2, api.calls);
    }

    @Test
    void 정상_0건은_한_번_부르고_성공이다() throws ApiException {
        FakeApi api = new FakeApi(0);
        LibraryPager.Result r = LibraryPager.fetchAll(api, 100, 50);

        assertEquals(1, api.calls);
        assertEquals(0, r.numFound());
        assertTrue(r.libraries().isEmpty());
    }

    @Test
    void 중간_페이지가_실패하면_전체가_실패다() {
        LibraryPager.PageFetcher failsOnPage2 = (pageNo, _) -> {
            if (pageNo == 2) {
                throw new ApiException(Kind.NETWORK, "가짜 타임아웃");
            }
            return new LibSrchPage(150, 100, List.of(lib("A")));
        };
        ApiException e = assertThrows(ApiException.class, () -> LibraryPager.fetchAll(failsOnPage2, 100, 50));
        assertEquals(Kind.NETWORK, e.getKind());
    }

    @Test
    void 페이지가_먼저_끝나면_불완전_실패다() {
        // numFound는 5라는데 실제로는 3곳만 주고 빈 페이지가 온다
        LibraryPager.PageFetcher shortApi = (pageNo, _) -> pageNo == 1
                ? new LibSrchPage(5, 3, List.of(lib("A"), lib("B"), lib("C")))
                : new LibSrchPage(5, 0, List.of());
        ApiException e = assertThrows(ApiException.class, () -> LibraryPager.fetchAll(shortApi, 3, 50));
        assertEquals(Kind.INCOMPLETE, e.getKind());
    }

    @Test
    void 같은_도서관이_두_번_오면_한_번만_남긴다() throws ApiException {
        LibraryPager.PageFetcher dupApi = (pageNo, _) -> pageNo == 1
                ? new LibSrchPage(4, 2, List.of(lib("A"), lib("B")))
                : new LibSrchPage(4, 2, List.of(lib("B"), lib("C")));
        LibraryPager.Result r = LibraryPager.fetchAll(dupApi, 2, 50);

        assertEquals(3, r.libraries().size());
        assertEquals(1, r.duplicates());
    }

    @Test
    void 최대_페이지에_걸리면_불완전_실패다() {
        FakeApi api = new FakeApi(1000);
        ApiException e = assertThrows(ApiException.class, () -> LibraryPager.fetchAll(api, 10, 5));
        assertEquals(Kind.INCOMPLETE, e.getKind());
        assertEquals(5, api.calls);
    }
}
