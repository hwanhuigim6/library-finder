package com.libraryfinder.service;

import com.libraryfinder.dao.FetchRecord;

/**
 * 수집 상태 4가지 (PLAN.md 8장). "0곳"과 "모름"을 구별하는 핵심.
 *   OK         : 마지막 시도 성공 (0곳이어도 정상)
 *   STALE      : 예전에 성공한 데이터는 있지만 최신 시도는 실패
 *   UNKNOWN    : 한 번도 성공하지 못함 → 집계에서 "미소장"으로 세지 않는다
 *   NOT_COLLECTED : 수집 기록 자체가 없음
 */
public enum FetchStatus {

    NOT_COLLECTED("아직 수집 안 함", "secondary"),
    OK("정상", "success"),
    STALE("최신 수집 실패 · 예전 데이터 사용 중", "warning"),
    UNKNOWN("확인 불가", "danger");

    private final String label;
    private final String badge;

    FetchStatus(String label, String badge) {
        this.label = label;
        this.badge = badge;
    }

    public static FetchStatus of(FetchRecord record) {
        if (record == null) {
            return NOT_COLLECTED;
        }
        if (record.succeededAt() == null) {
            return UNKNOWN;
        }
        return record.lastError() == null ? OK : STALE;
    }

    /** 이 상태에서 소장 데이터를 집계에 써도 되는가. */
    public boolean hasUsableData() {
        return this == OK || this == STALE;
    }

    public String getLabel() {
        return label;
    }

    /** Bootstrap 배지 색 이름 (text-bg-…). */
    public String getBadge() {
        return badge;
    }
}
