package com.libraryfinder.service;

/** 책 1권 수집 결과. 화면에 보여 줄 메시지를 함께 담는다. */
public record CollectResult(Status status, String message) {

    public enum Status {
        /** API에서 받아 DB에 저장함 (0곳 포함). */
        COLLECTED,
        /** 최근 성공 기록이 있어 API를 부르지 않음. */
        SKIPPED_FRESH,
        /** API·DB 실패. 기존 소장 데이터는 그대로. */
        FAILED,
        /** 입력이 잘못되어 시도하지 않음. */
        REJECTED
    }

    public static CollectResult collected(int numFound, int saved, int pages, int duplicates) {
        String msg = "수집 완료: 정보나루 numFound " + numFound + "곳 → DB 저장 " + saved + "곳 (" + pages + "페이지 호출)";
        if (duplicates > 0) {
            msg += ", 중복 " + duplicates + "건 제거";
        }
        return new CollectResult(Status.COLLECTED, msg);
    }

    public static CollectResult skipped(String lastSucceeded) {
        return new CollectResult(Status.SKIPPED_FRESH,
                "최근(" + lastSucceeded + ")에 수집한 데이터가 있어 API를 부르지 않았습니다. 새로 받으려면 결과 화면의 [다시 수집]을 누르세요.");
    }

    public static CollectResult failed(String reason) {
        return new CollectResult(Status.FAILED, "수집 실패: " + reason + " — 기존 소장 데이터는 바꾸지 않았습니다.");
    }

    public static CollectResult rejected(String reason) {
        return new CollectResult(Status.REJECTED, reason);
    }

    /** Bootstrap alert 색. */
    public String getLevel() {
        return switch (status) {
            case COLLECTED -> "success";
            case SKIPPED_FRESH -> "info";
            case FAILED -> "danger";
            case REJECTED -> "warning";
        };
    }
}
