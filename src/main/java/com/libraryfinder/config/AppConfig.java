package com.libraryfinder.config;

import java.util.List;
import java.util.Optional;

/**
 * 비밀값과 설정은 모두 서버 환경변수에서 읽는다 (PLAN.md 3장).
 * 값은 어디에도 출력하지 않는다. 로그와 화면에는 변수 "이름"만 쓴다.
 */
public final class AppConfig {

    public static final String AUTH_KEY = "D4L_AUTH_KEY";
    public static final String DB_URL = "DB_URL";
    public static final String DB_USER = "DB_USER";
    public static final String DB_PASSWORD = "DB_PASSWORD";

    /** 선택: 정보나루 주소를 바꿔 볼 때만 쓴다 (https 시험, 일부러 실패시키는 시험). */
    public static final String BASE_URL = "D4L_BASE_URL";

    /**
     * 매뉴얼(v20260620) 예시는 http지만, https도 같은 응답을 준다 (2026-11-23 실제 호출로 확인, VERIFY.md).
     * 요청 주소에 인증키가 들어가므로 암호화되는 https를 쓴다.
     */
    public static final String DEFAULT_BASE_URL = "https://data4library.kr/api/";

    /** 선택: 정보나루 하루 호출 상한 (공개 서버 보호). 없거나 숫자가 아니면 DEFAULT_DAILY_CAP. */
    public static final String DAILY_CAP = "D4L_DAILY_CAP";

    /** [가정] 정보나루의 실제 한도는 공개되어 있지 않다. 실제 검증(4권 수집 + 대출 조회 2곳)에 약 55번이 들었다. */
    public static final int DEFAULT_DAILY_CAP = 500;

    public static final List<String> REQUIRED = List.of(AUTH_KEY, DB_URL, DB_USER, DB_PASSWORD);

    private AppConfig() {
    }

    /** 비어 있으면 없는 것으로 본다. 비밀번호 앞뒤 공백이 의미 있을 수 있으므로 trim 하지 않는다. */
    public static Optional<String> get(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(value);
    }

    public static String require(String name) {
        return get(name).orElseThrow(() -> new MissingConfigException(name));
    }

    public static boolean isSet(String name) {
        return get(name).isPresent();
    }

    public static List<String> missingRequired() {
        return REQUIRED.stream().filter(name -> !isSet(name)).toList();
    }

    public static int dailyCap() {
        return parseCap(get(DAILY_CAP).orElse(null));
    }

    static int parseCap(String raw) {
        if (raw != null && raw.trim().matches("\\d{1,7}")) {
            int n = Integer.parseInt(raw.trim());
            if (n > 0) {
                return n;
            }
        }
        return DEFAULT_DAILY_CAP;
    }

    public static String baseUrl() {
        String url = get(BASE_URL).map(String::trim).orElse(DEFAULT_BASE_URL);
        return url.endsWith("/") ? url : url + "/";
    }
}
