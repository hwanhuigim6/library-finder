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

    /**
     * 화면 배지용 기준일: 오늘(한국 시간) 기준 어제면 "어제", 그보다 전이면 "11-29"처럼 월-일.
     * 정보나루는 조회일 전날의 대출 상태만 주므로, "지금 빌릴 수 있다"로 읽히지 않게 배지에 붙인다.
     */
    public String basisDayWord() {
        return basisDayWord(Times.now().toLocalDate());
    }

    public String basisDayWord(LocalDate today) {
        if (basisDate == null) {
            return "";
        }
        if (basisDate.equals(today.minusDays(1))) {
            return "어제";
        }
        return String.format("%02d-%02d", basisDate.getMonthValue(), basisDate.getDayOfMonth());
    }
}
