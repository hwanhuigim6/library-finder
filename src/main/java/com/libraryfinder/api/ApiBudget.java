package com.libraryfinder.api;

/**
 * 정보나루 호출 예산. Data4LibClient가 매 호출 직전에 acquire()를 부른다.
 * 공개 서버에서 누구나 버튼을 눌러 인증키 호출량을 다 써 버리지 못하게 하루 상한을 둔다 (DailyCapBudget).
 */
@FunctionalInterface
public interface ApiBudget {

    /** 호출 1번을 쓴다. 오늘 상한에 닿았으면 ApiException(Kind.QUOTA). */
    void acquire() throws ApiException;

    /** 상한 없음 (단위 테스트용). */
    ApiBudget UNLIMITED = () -> {
    };
}
