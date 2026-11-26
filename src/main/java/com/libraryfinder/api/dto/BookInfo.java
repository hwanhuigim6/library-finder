package com.libraryfinder.api.dto;

/**
 * srchBooks 응답의 doc 한 건 중 저장하는 값 (매뉴얼 16장 응답 명세).
 * imageUrl(bookImageURL)은 화면 표시용 URL만 저장한다. 이미지 파일은 저장하지 않는다.
 */
public record BookInfo(
        String isbn13,
        String title,
        String authors,
        String publisher,
        String pubYear,
        String vol,
        String imageUrl) {
}
