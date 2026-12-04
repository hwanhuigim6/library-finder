package com.libraryfinder.api;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;

import com.libraryfinder.api.ApiException.Kind;
import com.libraryfinder.api.dto.BookExistResult;
import com.libraryfinder.api.dto.BookSearchPage;
import com.libraryfinder.api.dto.LibSrchPage;
import com.libraryfinder.config.AppConfig;

/**
 * 정보나루 Open API 호출. HTTP 요청 → 본문 문자열 → Data4LibParser.
 * "실패" 판정(PLAN.md 8장)은 여기와 파서 두 곳에서만 한다.
 * authKey는 로그·예외 메시지에 들어가지 않도록 항상 가린다.
 */
public class Data4LibClient {

    private static final Logger LOG = Logger.getLogger(Data4LibClient.class.getName());

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);   // [가정]
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);  // [가정]

    private final HttpClient http;
    private final Data4LibParser parser = new Data4LibParser();

    private final ApiBudget budget;

    /** 하루 호출 상한(D4L_DAILY_CAP, 기본 500)을 지키는 클라이언트. */
    public Data4LibClient() {
        this(new DailyCapBudget());
    }

    public Data4LibClient(ApiBudget budget) {
        this.budget = budget;
        this.http = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /** 도서 소장 도서관 조회. 매뉴얼 13장: isbn, region 필수 / dtl_region, pageNo, pageSize 선택. */
    public LibSrchPage libSrchByBook(String isbn13, String region, String dtlRegion, int pageNo, int pageSize)
            throws ApiException {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("isbn", isbn13);          // 변수명이 isbn13이 아니라 isbn
        params.put("region", region);
        if (dtlRegion != null && !dtlRegion.isEmpty()) {
            params.put("dtl_region", dtlRegion);
        }
        params.put("pageNo", String.valueOf(pageNo));
        params.put("pageSize", String.valueOf(pageSize));
        return parser.parseLibSrchByBook(get("libSrchByBook", params));
    }

    /**
     * 제목으로 도서 검색 (화면 1). 매뉴얼 16장: title, pageNo, pageSize. sort·order·exactMatch는 기본값
     * (대출건수순, 내림차순, 일치검색 아님)을 쓰려고 보내지 않는다.
     */
    public BookSearchPage searchByTitle(String title, int pageNo, int pageSize) throws ApiException {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("title", title);
        params.put("pageNo", String.valueOf(pageNo));
        params.put("pageSize", String.valueOf(pageSize));
        return parser.parseSrchBooks(get("srchBooks", params));
    }

    /** 도서관 1곳 × 책 1권의 소장·대출 가능 여부. 매뉴얼 11장: libCode, isbn13 필수. 페이지 없음. */
    public BookExistResult bookExist(String libCode, String isbn13) throws ApiException {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("libCode", libCode);
        params.put("isbn13", isbn13);
        return parser.parseBookExist(get("bookExist", params));
    }

    /** ISBN 하나로 도서 검색 (책 정보 재조회용). 매뉴얼 16장. */
    public BookSearchPage searchByIsbn(String isbn13) throws ApiException {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("isbn13", isbn13);
        params.put("pageNo", "1");
        params.put("pageSize", "10");
        return parser.parseSrchBooks(get("srchBooks", params));
    }

    // ---------------------------------------------------------------- HTTP

    private String get(String api, Map<String, String> params) throws ApiException {
        String key = authKey();
        budget.acquire();   // 하루 상한에 닿았으면 여기서 ApiException(QUOTA) — 정보나루를 부르지 않는다
        String url = buildUrl(AppConfig.baseUrl(), api, key, params);
        String safeUrl = mask(url, key);

        HttpResponse<String> response;
        try {
            // Accept 헤더는 보내지 않는다. 정보나루는 "Accept: application/json"을 받으면
            // JSON을 만들 수 있으면서도 HTTP 406을 돌려준다 (2026-11-22 실제 호출로 확인).
            // JSON 응답은 format=json 파라미터로 정한다.
            // 주소가 잘못되면 URI.create의 예외 문구에 인증키가 든 주소 전체가 들어가므로, 요청을 만드는 것도 try 안에서 한다
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(REQUEST_TIMEOUT)
                    .GET()
                    .build();
            LOG.info("정보나루 호출: " + safeUrl);
            response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            throw failure(Kind.NETWORK, "응답 시간 초과", safeUrl);
        } catch (IOException e) {
            throw failure(Kind.NETWORK, describe(e), safeUrl);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw failure(Kind.NETWORK, "요청이 중단되었습니다", safeUrl);
        } catch (IllegalArgumentException e) {
            throw failure(Kind.NETWORK, "잘못된 주소 (D4L_BASE_URL 확인)", safeUrl);
        }

        if (response.statusCode() != 200) {
            throw failure(Kind.HTTP, "HTTP " + response.statusCode(), safeUrl);
        }
        return response.body();
    }

    private static String authKey() throws ApiException {
        return AppConfig.get(AppConfig.AUTH_KEY).map(String::trim).orElseThrow(() ->
                new ApiException(Kind.NOT_CONFIGURED, "서버 환경변수 " + AppConfig.AUTH_KEY
                        + "(정보나루 인증키)가 없습니다. README의 '환경변수'를 참고해 설정한 뒤 서버를 다시 시작하세요."));
    }

    /** 통신 예외를 사람이 읽을 문장으로 (원인 사슬에서 연결 실패·주소 못 찾음을 찾는다). */
    static String describe(IOException e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof java.net.UnknownHostException || t instanceof java.nio.channels.UnresolvedAddressException) {
                return "정보나루 주소를 찾지 못했습니다 (인터넷 연결 확인)";
            }
            if (t instanceof java.net.ConnectException) {
                return "정보나루 서버에 연결하지 못했습니다 (인터넷 연결 또는 D4L_BASE_URL 확인)";
            }
        }
        return "통신 오류 (" + e.getClass().getSimpleName() + ")";
    }

    private static ApiException failure(Kind kind, String detail, String safeUrl) {
        LOG.warning("정보나루 호출 실패 [" + kind + "] " + detail + " — " + safeUrl);
        return new ApiException(kind, detail);
    }

    static String buildUrl(String baseUrl, String api, String key, Map<String, String> params) {
        StringBuilder sb = new StringBuilder(baseUrl).append(api)
                .append("?authKey=").append(encode(key))
                .append("&format=json");           // 빼면 XML로 응답 (매뉴얼 공통)
        params.forEach((name, value) -> sb.append('&').append(encode(name)).append('=').append(encode(value)));
        return sb.toString();
    }

    /** 문자열 안의 인증키(원문·URL 인코딩 모두)를 ****로 바꾼다. */
    static String mask(String text, String key) {
        if (text == null || key == null || key.isEmpty()) {
            return text;
        }
        return text.replace(key, "****").replace(encode(key), "****");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
