package com.libraryfinder.api.dto;

import java.util.List;

/**
 * libSrchByBook 응답 한 페이지.
 * numFound = 전체 검색결과 건수, resultNum = 이번 응답 건수 (매뉴얼 13장).
 */
public record LibSrchPage(int numFound, int resultNum, List<LibraryInfo> libs) {

    public LibSrchPage {
        libs = List.copyOf(libs);
    }
}
