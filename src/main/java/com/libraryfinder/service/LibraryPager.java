package com.libraryfinder.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.libraryfinder.api.ApiException;
import com.libraryfinder.api.ApiException.Kind;
import com.libraryfinder.api.dto.LibSrchPage;
import com.libraryfinder.api.dto.LibraryInfo;

/**
 * libSrchByBook을 마지막 페이지까지 모은다 (PLAN.md 2.2절).
 * DB·네트워크와 떨어진 순수 로직이라, 가짜 페이지를 주는 단위 테스트로 검증한다.
 *
 * 멈추는 조건: 받은 수 ≥ numFound(첫 페이지 값) 이거나 빈 페이지가 오면.
 * 실패 조건: 한 페이지라도 예외 → 그대로 던짐 (부분 결과는 버림),
 *            끝까지 돌았는데 받은 수 < numFound → INCOMPLETE.
 * 같은 도서관이 두 번 오면 한 번만 남긴다 (libCode 기준).
 */
public final class LibraryPager {

    /** 매뉴얼에 기본값·최대값이 없다. 실제로는 1000도 받지만(2026-11-23 확인) 응답 크기를 생각해 100으로 둔다. */
    public static final int PAGE_SIZE = 100;

    /** 무한 반복 방지 안전장치. */
    public static final int MAX_PAGES = 50;

    @FunctionalInterface
    public interface PageFetcher {
        LibSrchPage fetch(int pageNo, int pageSize) throws ApiException;
    }

    /**
     * @param numFound     첫 페이지가 알려 준 전체 건수
     * @param pagesFetched 실제로 호출한 페이지 수
     * @param received     중복 포함 받은 항목 수
     * @param libraries    중복을 뺀 도서관 목록 (받은 순서 유지)
     */
    public record Result(int numFound, int pagesFetched, int received, List<LibraryInfo> libraries) {

        public int duplicates() {
            return received - libraries.size();
        }
    }

    private LibraryPager() {
    }

    public static Result fetchAll(PageFetcher fetcher, int pageSize, int maxPages) throws ApiException {
        Map<String, LibraryInfo> byCode = new LinkedHashMap<>();
        int numFound = 0;
        int received = 0;
        int pages = 0;

        for (int pageNo = 1; pageNo <= maxPages; pageNo++) {
            LibSrchPage page = fetcher.fetch(pageNo, pageSize);
            pages++;
            if (pageNo == 1) {
                numFound = page.numFound();
            }
            if (page.libs().isEmpty()) {
                break;
            }
            received += page.libs().size();
            for (LibraryInfo lib : page.libs()) {
                byCode.putIfAbsent(lib.libCode(), lib);
            }
            if (received >= numFound) {
                break;
            }
        }

        if (received < numFound) {
            throw new ApiException(Kind.INCOMPLETE,
                    "전체 " + numFound + "곳 중 " + received + "곳만 받았습니다 (" + pages + "페이지 호출).");
        }
        return new Result(numFound, pages, received, List.copyOf(byCode.values()));
    }
}
