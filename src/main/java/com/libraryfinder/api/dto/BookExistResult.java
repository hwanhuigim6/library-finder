package com.libraryfinder.api.dto;

/**
 * bookExist 응답의 result (매뉴얼 11장): 그 도서관이 이 ISBN을 소장하는지, 대출 가능한지.
 * 대출 가능 여부는 "조회일 기준 전날의 대출 상태"다 (매뉴얼).
 */
public record BookExistResult(boolean hasBook, boolean loanAvailable) {
}
