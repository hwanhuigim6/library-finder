package com.libraryfinder.api.dto;

/** libSrchByBook 응답의 lib 한 건 (매뉴얼 13장 응답 명세). 값이 없으면 빈 문자열. */
public record LibraryInfo(
        String libCode,
        String libName,
        String address,
        String tel,
        String homepage,
        String closed,
        String operatingTime,
        String latitude,
        String longitude) {
}
