package com.libraryfinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.libraryfinder.api.dto.BookExistResult;

/** bookExist 파서. JSON 모양과 Y/N 값은 [가정] — 키 승인 후 실제 샘플(RealSampleTest)로 확인한다. */
class BookExistParserTest {

    private final Data4LibParser parser = new Data4LibParser();

    private static String body(String result) {
        return "{\"response\":{\"request\":{\"isbn13\":\"9788936434120\",\"libCode\":\"111003\"},\"result\":" + result + "}}";
    }

    @Test
    void Y_N을_읽는다() throws ApiException {
        BookExistResult r = parser.parseBookExist(body("{\"hasBook\":\"Y\",\"loanAvailable\":\"N\"}"));
        assertTrue(r.hasBook());
        assertFalse(r.loanAvailable());
        assertEquals(new BookExistResult(false, false),
                parser.parseBookExist(body("{\"hasBook\":\" n \",\"loanAvailable\":\"N\"}")));
    }

    @Test
    void true_false와_배열_하나도_읽는다() throws ApiException {
        assertEquals(new BookExistResult(true, true),
                parser.parseBookExist(body("{\"hasBook\":true,\"loanAvailable\":\"true\"}")));
        assertEquals(new BookExistResult(true, false),
                parser.parseBookExist(body("[{\"hasBook\":\"Y\",\"loanAvailable\":\"N\"}]")));
    }

    @Test
    void 모르는_값은_추측하지_않고_실패() {
        ApiException e = assertThrows(ApiException.class,
                () -> parser.parseBookExist(body("{\"hasBook\":\"Y\",\"loanAvailable\":\"1\"}")));
        assertEquals(ApiException.Kind.UNEXPECTED_VALUE, e.getKind());
        assertTrue(e.getMessage().contains("loanAvailable"), e.getMessage());
    }

    @Test
    void result나_필드가_없으면_실패() {
        assertEquals(ApiException.Kind.MISSING_FIELD, assertThrows(ApiException.class,
                () -> parser.parseBookExist("{\"response\":{}}")).getKind());
        assertEquals(ApiException.Kind.MISSING_FIELD, assertThrows(ApiException.class,
                () -> parser.parseBookExist(body("{\"hasBook\":\"Y\"}"))).getKind());
    }

    @Test
    void 오류_응답은_실패() {
        assertEquals(ApiException.Kind.API_ERROR, assertThrows(ApiException.class,
                () -> parser.parseBookExist("{\"response\":{\"errCode\":\"authErr\",\"error\":\"인증정보가 일치하지 않습니다.\"}}"))
                .getKind());
    }
}
