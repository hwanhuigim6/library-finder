package com.libraryfinder.api;

/**
 * 정보나루 호출 "실패". 정상 결과 0건은 예외가 아니다 (PLAN.md 8장).
 * 메시지에는 authKey가 절대 들어가지 않는다.
 */
public class ApiException extends Exception {

    private static final long serialVersionUID = 1L;

    public enum Kind {
        NOT_CONFIGURED("설정 없음"),
        NETWORK("네트워크 오류"),
        HTTP("HTTP 오류"),
        NOT_JSON("JSON 아님"),
        API_ERROR("정보나루 오류 응답"),
        MISSING_FIELD("응답 필드 누락"),
        UNEXPECTED_VALUE("해석할 수 없는 값"),
        INCOMPLETE("수집 불완전"),
        /** 앱이 정한 하루 호출 상한에 닿음 (DailyCapBudget). 정보나루를 부르지 않았다. */
        QUOTA("오늘 조회량 소진");

        private final String label;

        Kind(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        /** 정보나루에 실제로 요청을 보냈다가 실패한 경우만 true. 키가 없거나 상한에 닿아 부르지도 않았으면 false → 수집 기록에 실패로 남기지 않는다. */
        public boolean attempted() {
            return this != NOT_CONFIGURED && this != QUOTA;
        }
    }

    private final Kind kind;

    public ApiException(Kind kind, String detail) {
        super(kind.getLabel() + ": " + detail);
        this.kind = kind;
    }

    public Kind getKind() {
        return kind;
    }
}
