package com.libraryfinder.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.libraryfinder.api.ApiException.Kind;
import com.libraryfinder.api.dto.BookExistResult;
import com.libraryfinder.api.dto.BookInfo;
import com.libraryfinder.api.dto.BookSearchPage;
import com.libraryfinder.api.dto.LibSrchPage;
import com.libraryfinder.api.dto.LibraryInfo;

/**
 * 정보나루 JSON 응답 문자열 → DTO. 네트워크와 무관한 순수 변환이라 단위 테스트로 검증한다.
 *
 * 매뉴얼은 XML 항목명만 보여 주므로 JSON 모양은 처음에 [가정]이었다 (PLAN.md 2.5절).
 * 2026-11-23 실제 응답으로 확인: 목록 원소는 {"lib": {...}}·{"doc": {...}}로 감싸져 오고,
 * 같은 칸이 API에 따라 숫자(srchBooks "pageNo":1) 또는 문자열(libSrchByBook "pageNo":"1")로 온다 (VERIFY.md).
 * 그래서 다음 경우를 모두 받아들이도록 너그럽게 읽는다.
 *  - 목록 원소가 {"lib": {...}} 로 감싸져 있거나, 감싸지 않은 {...} 이거나
 *  - 목록이 배열이 아니라 객체 하나로 오거나 (결과가 1건일 때 생길 수 있음)
 *  - 숫자가 숫자 또는 문자열로 오거나
 * 반대로 "실패"로 판정하는 경우는 엄격하게 본다 (JSON 아님, response 없음, error 있음, numFound 없음).
 */
public class Data4LibParser {

    private final ObjectMapper mapper = new ObjectMapper();

    /** 도서 소장 도서관 조회 (libSrchByBook). */
    public LibSrchPage parseLibSrchByBook(String body) throws ApiException {
        JsonNode response = responseNode(body);
        int numFound = requiredInt(response, "numFound");

        List<LibraryInfo> libs = new ArrayList<>();
        for (JsonNode lib : items(response, "libs", "lib")) {
            String libCode = text(lib, "libCode");
            if (libCode.isEmpty()) {
                throw new ApiException(Kind.MISSING_FIELD, "도서관 항목에 libCode가 없습니다.");
            }
            libs.add(new LibraryInfo(
                    libCode,
                    text(lib, "libName"),
                    text(lib, "address"),
                    text(lib, "tel"),
                    text(lib, "homepage"),
                    text(lib, "closed"),
                    text(lib, "operatingTime"),
                    text(lib, "latitude"),
                    text(lib, "longitude")));
        }
        int resultNum = optionalInt(response, "resultNum", libs.size());
        return new LibSrchPage(numFound, resultNum, libs);
    }

    /** 도서 검색 (srchBooks). */
    public BookSearchPage parseSrchBooks(String body) throws ApiException {
        JsonNode response = responseNode(body);
        int numFound = requiredInt(response, "numFound");

        List<BookInfo> books = new ArrayList<>();
        for (JsonNode doc : items(response, "docs", "doc")) {
            books.add(new BookInfo(
                    text(doc, "isbn13"),
                    text(doc, "bookname"),
                    text(doc, "authors"),
                    text(doc, "publisher"),
                    text(doc, "publication_year"),
                    text(doc, "vol"),
                    text(doc, "bookImageURL")));
        }
        return new BookSearchPage(numFound, books);
    }

    /**
     * 도서관별 도서 소장여부 및 대출 가능여부 (bookExist, 매뉴얼 11장): response.result.hasBook / loanAvailable.
     * [확인] 값은 "Y"/"N" (매뉴얼에 형식이 없어 2026-11-23 실제 응답으로 확인). 혹시 몰라 true/false도 받는다.
     * 그 밖의 값은 "모름"이므로 소장·대출 여부를 추측하지 않고 실패로 본다.
     */
    public BookExistResult parseBookExist(String body) throws ApiException {
        JsonNode response = responseNode(body);
        JsonNode result = response.get("result");
        if (result != null && result.isArray() && !result.isEmpty()) {
            result = result.get(0);
        }
        if (result == null || !result.isObject()) {
            throw new ApiException(Kind.MISSING_FIELD, "result 객체가 없습니다.");
        }
        return new BookExistResult(yesNo(result, "hasBook"), yesNo(result, "loanAvailable"));
    }

    private static boolean yesNo(JsonNode node, String field) throws ApiException {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            throw new ApiException(Kind.MISSING_FIELD, field + " 필드가 없습니다.");
        }
        if (value.isBoolean()) {
            return value.asBoolean();
        }
        String s = value.asText("").trim().toUpperCase(Locale.ROOT);
        return switch (s) {
            case "Y", "TRUE" -> true;
            case "N", "FALSE" -> false;
            default -> throw new ApiException(Kind.UNEXPECTED_VALUE, field + " = \"" + value.asText() + "\" (Y/N 예상)");
        };
    }

    // ---------------------------------------------------------------- 공통

    /** 본문을 JSON으로 읽고 response 객체를 꺼낸다. 여기서 걸리면 모두 "실패". */
    private JsonNode responseNode(String body) throws ApiException {
        if (body == null || body.isBlank()) {
            throw new ApiException(Kind.NOT_JSON, "응답 본문이 비어 있습니다.");
        }
        JsonNode root;
        try {
            root = mapper.readTree(body);
        } catch (JsonProcessingException e) {
            throw new ApiException(Kind.NOT_JSON,
                    "응답을 JSON으로 읽을 수 없습니다 (format=json 누락 또는 XML·HTML 응답).");
        }
        if (root == null || !root.isObject()) {
            throw new ApiException(Kind.NOT_JSON, "응답 최상위가 JSON 객체가 아닙니다.");
        }
        throwIfError(root);
        JsonNode response = root.get("response");
        if (response == null || !response.isObject()) {
            throw new ApiException(Kind.MISSING_FIELD, "response 객체가 없습니다.");
        }
        throwIfError(response);
        return response;
    }

    /**
     * 오류 응답: HTTP 200 + {"response":{"errCode":"…","error":"…"}} [확인, VERIFY.md].
     * 확인한 오류 코드는 무엇을 하면 되는지 한 줄을 덧붙인다.
     */
    private static void throwIfError(JsonNode node) throws ApiException {
        JsonNode error = node.get("error");
        if (error != null && !error.isNull()) {
            String message = error.isValueNode() ? error.asText() : error.toString();
            if (!message.isBlank()) {
                throw new ApiException(Kind.API_ERROR, message.trim() + hint(text(node, "errCode")));
            }
        }
    }

    /** 오류 코드별 안내 (2026-11-22 틀린 키·승인 대기 키로 실제 응답을 받아 확인한 두 가지). */
    static String hint(String errCode) {
        return switch (errCode) {
            case "" -> "";
            case "authErr" -> " — 인증키가 맞지 않습니다. 서버 환경변수 D4L_AUTH_KEY 값을 확인하세요.";
            case "vitalizationErr" -> " — 인증키가 아직 활성화되지 않았습니다. 정보나루 마이페이지에서 승인 상태를 확인하세요.";
            default -> " (오류 코드 " + errCode + ")";
        };
    }

    /** 목록 필드를 원소 리스트로. 필드가 없으면 빈 리스트 (페이지 끝일 수 있음 — 완전성은 LibraryPager가 판단). */
    private static List<JsonNode> items(JsonNode response, String listField, String itemField) {
        List<JsonNode> out = new ArrayList<>();
        JsonNode list = response.get(listField);
        if (list == null || list.isNull()) {
            return out;
        }
        if (list.isArray()) {
            for (JsonNode element : list) {
                addUnwrapped(out, element, itemField);
            }
        } else if (list.isObject()) {
            JsonNode inner = list.get(itemField);
            if (inner != null && inner.isArray()) {
                for (JsonNode element : inner) {
                    addUnwrapped(out, element, itemField);
                }
            } else {
                addUnwrapped(out, list, itemField);
            }
        }
        return out;
    }

    private static void addUnwrapped(List<JsonNode> out, JsonNode element, String itemField) {
        JsonNode inner = element.get(itemField);
        JsonNode item = (inner != null && inner.isObject()) ? inner : element;
        if (item.isObject()) {
            out.add(item);
        }
    }

    private static int requiredInt(JsonNode node, String field) throws ApiException {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            throw new ApiException(Kind.MISSING_FIELD, field + " 필드가 없습니다.");
        }
        Integer parsed = toInt(value);
        if (parsed == null) {
            throw new ApiException(Kind.MISSING_FIELD, field + " 값이 숫자가 아닙니다: " + value.asText());
        }
        return parsed;
    }

    private static int optionalInt(JsonNode node, String field, int fallback) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return fallback;
        }
        Integer parsed = toInt(value);
        return parsed == null ? fallback : parsed;
    }

    /** 숫자로 읽을 수 없거나 int 범위를 넘으면 null. */
    private static Integer toInt(JsonNode value) {
        if (value.isIntegralNumber()) {
            return value.canConvertToInt() ? value.asInt() : null;
        }
        if (value.isTextual()) {
            String digits = value.asText().trim().replace(",", "");
            if (digits.matches("\\d{1,9}")) {
                return Integer.valueOf(digits);
            }
        }
        return null;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return "";
        }
        return value.asText("").trim();
    }
}
