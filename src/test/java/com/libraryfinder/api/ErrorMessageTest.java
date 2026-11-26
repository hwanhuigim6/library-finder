package com.libraryfinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.ConnectException;
import java.net.UnknownHostException;

import org.junit.jupiter.api.Test;

/** 6단계: 오류 문구가 "무엇을 하면 되는지"까지 알려 주는지. */
class ErrorMessageTest {

    @Test
    void 확인한_오류_코드에는_안내를_붙인다() {
        ApiException e = assertThrows(ApiException.class, () -> new Data4LibParser().parseSrchBooks(
                "{\"response\":{\"errCode\":\"vitalizationErr\",\"error\":\"API 활성화 상태가아닙니다.\"}}"));
        assertEquals(ApiException.Kind.API_ERROR, e.getKind());
        assertEquals("정보나루 오류 응답: API 활성화 상태가아닙니다. — 인증키가 아직 활성화되지 않았습니다. "
                + "정보나루 마이페이지에서 승인 상태를 확인하세요.", e.getMessage());

        assertTrue(Data4LibParser.hint("authErr").contains("D4L_AUTH_KEY"));
        assertEquals(" (오류 코드 limitErr)", Data4LibParser.hint("limitErr"));
        assertEquals("", Data4LibParser.hint(""));
    }

    @Test
    void 통신_예외는_원인을_문장으로() {
        assertTrue(Data4LibClient.describe(new ConnectException()).startsWith("정보나루 서버에 연결하지 못했습니다"));
        assertTrue(Data4LibClient.describe(new IOException(new UnknownHostException("data4library.kr")))
                .startsWith("정보나루 주소를 찾지 못했습니다"));
        assertEquals("통신 오류 (IOException)", Data4LibClient.describe(new IOException("x")));
    }
}
