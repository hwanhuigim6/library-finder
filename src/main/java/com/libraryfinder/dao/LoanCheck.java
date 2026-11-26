package com.libraryfinder.dao;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.libraryfinder.util.Times;

/**
 * loan_check 한 행: 도서관 1곳 × 책 1권의 마지막 대출 상태 조회 (PLAN.md 5장).
 * checkedAt이 null이면 한 번도 성공하지 못함. lastError가 있으면 마지막 시도는 실패.
 *
 * @param hasBook       'Y'/'N' (마지막 성공 조회)
 * @param loanAvailable 'Y'/'N'
 * @param basisDate     대출 상태의 기준일 = 조회일 − 1일 (매뉴얼: 조회일 전날의 대출 상태)
 */
public record LoanCheck(
        String libCode,
        String isbn13,
        String hasBook,
        String loanAvailable,
        LocalDate basisDate,
        LocalDateTime checkedAt,
        LocalDateTime lastAttemptAt,
        String lastError) {

    public String checkedAtText() {
        return Times.text(checkedAt);
    }

    public String lastAttemptAtText() {
        return Times.text(lastAttemptAt);
    }

    public String basisDateText() {
        return basisDate == null ? "" : basisDate.toString();
    }
}
