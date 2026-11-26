package com.libraryfinder.service;

import com.libraryfinder.dao.LoanCheck;

/**
 * 펼친 도서관에서 책 1권의 대출 상태 (PLAN.md 4장, 8장).
 * 마지막 시도가 실패했어도 예전에 성공한 값이 있으면 그 값으로 판단한다 (화면에 "최신 조회 실패"를 따로 표시).
 */
public enum LoanStatus {

    NOT_CHECKED("아직 조회 안 함", "secondary"),
    AVAILABLE("대출 가능", "success"),
    ON_LOAN("대출 중", "secondary"),
    /** 수집한 소장 목록에는 있는데 bookExist는 hasBook=N. 집계 숫자는 바꾸지 않는다 (PLAN.md 7장). */
    MISMATCH("소장 정보 불일치", "warning"),
    /** 한 번도 성공하지 못함 — 그 칸만 실패로 보인다. */
    FAILED("대출 상태 조회 실패", "danger");

    private final String label;
    private final String badge;

    LoanStatus(String label, String badge) {
        this.label = label;
        this.badge = badge;
    }

    public static LoanStatus of(LoanCheck c) {
        if (c == null) {
            return NOT_CHECKED;
        }
        if (c.checkedAt() == null) {
            return FAILED;
        }
        if (!"Y".equals(c.hasBook())) {
            return MISMATCH;
        }
        return "Y".equals(c.loanAvailable()) ? AVAILABLE : ON_LOAN;
    }

    public String getLabel() {
        return label;
    }

    public String getBadge() {
        return badge;
    }
}
