package com.libraryfinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** 요청 주소 조립과 인증키 가리기 (네트워크 없이). */
class Data4LibClientTest {

    private static final String KEY = "test-key+/=";   // URL 인코딩이 필요한 문자를 일부러 넣음

    @Test
    void 요청_주소에_format_json과_매뉴얼의_변수명이_들어간다() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("isbn", "9788936434120");
        params.put("region", "11");
        String url = Data4LibClient.buildUrl("http://data4library.kr/api/", "libSrchByBook", KEY, params);

        assertTrue(url.startsWith("http://data4library.kr/api/libSrchByBook?authKey="));
        assertTrue(url.contains("&format=json"));
        assertTrue(url.contains("&isbn=9788936434120"));
        assertTrue(url.contains("&region=11"));
    }

    @Test
    void 검색어의_특수문자는_인코딩되어_다른_변수를_끼워_넣을_수_없다() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("title", "소년이 온다&pageSize=1000");
        params.put("pageNo", "1");
        String url = Data4LibClient.buildUrl("http://x/api/", "srchBooks", KEY, params);

        assertTrue(url.contains("&title=%EC%86%8C%EB%85%84%EC%9D%B4+%EC%98%A8%EB%8B%A4%26pageSize%3D1000&pageNo=1"), url);
        assertFalse(url.contains("&pageSize=1000"), url);
    }

    @Test
    void 인증키는_원문과_인코딩된_형태_모두_가린다() {
        String url = Data4LibClient.buildUrl("http://x/api/", "srchBooks", KEY, Map.of("title", "소년이 온다"));
        String masked = Data4LibClient.mask(url, KEY);

        assertFalse(masked.contains("test-key"), masked);
        assertTrue(masked.contains("authKey=****"));
        assertEquals("응답 {\"authKey\":\"****\"}", Data4LibClient.mask("응답 {\"authKey\":\"" + KEY + "\"}", KEY));
    }
}
