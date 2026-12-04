package com.libraryfinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.libraryfinder.api.ApiException.Kind;
import com.libraryfinder.api.dto.BookSearchPage;
import com.libraryfinder.api.dto.LibSrchPage;

/**
 * 파서 단위 테스트. 아래 JSON은 매뉴얼의 항목명으로 손으로 만든 [가정] 샘플이다.
 * 실제 응답은 src/test/resources/samples/real/ 에 저장하면 RealSampleTest가 따로 검증한다.
 */
class Data4LibParserTest {

    private final Data4LibParser parser = new Data4LibParser();

    @Test
    void libSrchByBook_감싼_원소를_읽는다() throws ApiException {
        String json = """
                {"response": {
                  "request": {"isbn": "9788936434120", "region": "11"},
                  "pageNo": 1, "pageSize": 2, "numFound": 3, "resultNum": 2,
                  "libs": [
                    {"lib": {"libCode": "100001", "libName": "가상 첫째도서관", "address": "서울 가상구 1",
                             "tel": "02-000-0001", "fax": "", "latitude": "37.5", "longitude": "127.0",
                             "homepage": "https://example.org/1", "closed": "매주 월요일", "operatingTime": "09:00~18:00"}},
                    {"lib": {"libCode": "100002", "libName": "가상 둘째도서관"}}
                  ]}}
                """;
        LibSrchPage page = parser.parseLibSrchByBook(json);

        assertEquals(3, page.numFound());
        assertEquals(2, page.resultNum());
        assertEquals(2, page.libs().size());
        assertEquals("100001", page.libs().get(0).libCode());
        assertEquals("가상 첫째도서관", page.libs().get(0).libName());
        assertEquals("매주 월요일", page.libs().get(0).closed());
        assertEquals("", page.libs().get(1).address(), "없는 필드는 빈 문자열");
    }

    @Test
    void 숫자가_문자열이고_목록이_객체_하나여도_읽는다() throws ApiException {
        String json = """
                {"response": {"numFound": "1", "resultNum": "1",
                  "libs": {"lib": {"libCode": "100003", "libName": "가상 셋째도서관"}}}}
                """;
        LibSrchPage page = parser.parseLibSrchByBook(json);

        assertEquals(1, page.numFound());
        assertEquals(1, page.libs().size());
        assertEquals("100003", page.libs().get(0).libCode());
    }

    @Test
    void 감싸지_않은_원소도_읽는다() throws ApiException {
        String json = """
                {"response": {"numFound": 1, "libs": [{"libCode": "100004", "libName": "가상 넷째도서관"}]}}
                """;
        LibSrchPage page = parser.parseLibSrchByBook(json);

        assertEquals("100004", page.libs().get(0).libCode());
        assertEquals(1, page.resultNum(), "resultNum이 없으면 받은 개수");
    }

    @Test
    void 정상_0건은_예외가_아니다() throws ApiException {
        String json = """
                {"response": {"numFound": 0, "resultNum": 0, "libs": []}}
                """;
        LibSrchPage page = parser.parseLibSrchByBook(json);

        assertEquals(0, page.numFound());
        assertTrue(page.libs().isEmpty());
    }

    @Test
    void libs_필드가_없어도_numFound가_있으면_빈_페이지다() throws ApiException {
        LibSrchPage page = parser.parseLibSrchByBook("{\"response\": {\"numFound\": 0}}");
        assertTrue(page.libs().isEmpty());
    }

    @Test
    void error_필드는_실패다() {
        String json = """
                {"response": {"error": "가정 샘플: 인증키 오류"}}
                """;
        ApiException e = assertThrows(ApiException.class, () -> parser.parseLibSrchByBook(json));
        assertEquals(Kind.API_ERROR, e.getKind());
        assertTrue(e.getMessage().contains("인증키 오류"));
    }

    @Test
    void 최상위_error도_실패다() {
        ApiException e = assertThrows(ApiException.class,
                () -> parser.parseLibSrchByBook("{\"error\": \"가정 샘플\"}"));
        assertEquals(Kind.API_ERROR, e.getKind());
    }

    @Test
    void XML_응답은_실패다_format_json을_빠뜨린_경우() {
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><response><numFound>0</numFound></response>";
        ApiException e = assertThrows(ApiException.class, () -> parser.parseLibSrchByBook(xml));
        assertEquals(Kind.NOT_JSON, e.getKind());
    }

    @Test
    void HTML_오류_페이지도_실패다() {
        ApiException e = assertThrows(ApiException.class,
                () -> parser.parseLibSrchByBook("<html><body>Service Unavailable</body></html>"));
        assertEquals(Kind.NOT_JSON, e.getKind());
    }

    @Test
    void 빈_본문은_실패다() {
        ApiException e = assertThrows(ApiException.class, () -> parser.parseLibSrchByBook("  "));
        assertEquals(Kind.NOT_JSON, e.getKind());
    }

    @Test
    void response가_없으면_실패다() {
        ApiException e = assertThrows(ApiException.class, () -> parser.parseLibSrchByBook("{\"numFound\": 0}"));
        assertEquals(Kind.MISSING_FIELD, e.getKind());
    }

    @Test
    void numFound가_없으면_실패다_0건으로_착각하지_않는다() {
        ApiException e = assertThrows(ApiException.class,
                () -> parser.parseLibSrchByBook("{\"response\": {\"libs\": []}}"));
        assertEquals(Kind.MISSING_FIELD, e.getKind());

        // 숫자로 쓸 수 없는 값(int 범위 초과)도 0건이나 엉뚱한 수가 아니라 실패
        for (String tooBig : new String[] {"99999999999", "\"99999999999\""}) {
            e = assertThrows(ApiException.class,
                    () -> parser.parseLibSrchByBook("{\"response\": {\"numFound\": " + tooBig + "}}"));
            assertEquals(Kind.MISSING_FIELD, e.getKind(), tooBig);
        }
    }

    @Test
    void libCode가_없는_도서관은_실패다() {
        String json = """
                {"response": {"numFound": 1, "libs": [{"lib": {"libName": "코드 없는 도서관"}}]}}
                """;
        ApiException e = assertThrows(ApiException.class, () -> parser.parseLibSrchByBook(json));
        assertEquals(Kind.MISSING_FIELD, e.getKind());
    }

    @Test
    void srchBooks_도서를_읽는다() throws ApiException {
        String json = """
                {"response": {"numFound": 1,
                  "docs": [{"doc": {"bookname": "가상 제목", "authors": "가상 저자 지음", "publisher": "가상출판",
                                    "publication_year": "2014", "isbn13": "9788936434120", "addition_symbol": "03810",
                                    "vol": "", "class_no": "813.7", "class_nm": "문학", "loan_count": "1234",
                                    "bookImageURL": "https://example.org/cover.jpg", "bookDtlUrl": "https://example.org/d"}}]}}
                """;
        BookSearchPage page = parser.parseSrchBooks(json);

        assertEquals(1, page.numFound());
        assertEquals("9788936434120", page.books().get(0).isbn13());
        assertEquals("가상 제목", page.books().get(0).title());
        assertEquals("2014", page.books().get(0).pubYear());
        assertEquals("https://example.org/cover.jpg", page.books().get(0).imageUrl());
    }
}
