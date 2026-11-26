package com.libraryfinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.libraryfinder.api.dto.BookSearchPage;
import com.libraryfinder.api.dto.LibSrchPage;
import com.libraryfinder.api.dto.LibraryInfo;

/**
 * 정보나루 "실제" 응답 샘플 검증 (PLAN.md 2.5절의 미확인 항목을 닫는 용도).
 * src/test/resources/samples/real/ 에 파일을 넣으면 자동으로 검사한다. 파일이 없으면 건너뛴다.
 *
 *   libSrchByBook*.json  → 파싱 성공, 받은 개수 = resultNum, numFound ≥ 받은 개수, libCode 모두 있음
 *   srchBooks*.json      → 파싱 성공, isbn13이 비었거나 13자리, 제목 있음
 *   bookExist*.json      → 파싱 성공 (hasBook·loanAvailable이 Y/N)
 *   error*.json          → 파서가 "실패(API_ERROR)"로 판정해야 함 (틀린 키로 받은 응답)
 */
class RealSampleTest {

    private static final Path DIR = Path.of("src", "test", "resources", "samples", "real");

    private final Data4LibParser parser = new Data4LibParser();

    @Test
    void 실제_응답_샘플을_모두_읽을_수_있다() throws IOException, ApiException {
        List<Path> files = sampleFiles();
        assumeTrue(!files.isEmpty(), "실제 샘플이 아직 없음 — 1단계에서 저장");

        for (Path file : files) {
            String name = file.getFileName().toString();
            String body = Files.readString(file, StandardCharsets.UTF_8);
            assertFalse(body.contains("authKey=") && !body.contains("authKey=****"),
                    name + ": 인증키가 들어 있으면 안 됨");

            if (name.startsWith("libSrchByBook")) {
                LibSrchPage page = parser.parseLibSrchByBook(body);
                assertEquals(page.resultNum(), page.libs().size(), name + ": resultNum과 받은 개수");
                assertTrue(page.numFound() >= page.libs().size(), name + ": numFound ≥ 받은 개수");
                for (LibraryInfo lib : page.libs()) {
                    assertFalse(lib.libCode().isEmpty(), name + ": libCode 비어 있음");
                }
            } else if (name.startsWith("srchBooks")) {
                BookSearchPage page = parser.parseSrchBooks(body);
                assertTrue(page.numFound() >= page.books().size(), name + ": numFound ≥ 받은 개수");
                // 제목 검색에는 ISBN이 없는 옛날 책이 섞일 수 있다 (화면은 [담을 수 없음]으로 처리). 있으면 13자리여야 한다.
                page.books().forEach(b -> assertTrue(b.isbn13().isEmpty() || b.isbn13().matches("\\d{13}"),
                        name + ": isbn13 " + b.isbn13()));
                page.books().forEach(b -> assertFalse(b.title().isEmpty(), name + ": 제목(bookname) 비어 있음"));
            } else if (name.startsWith("bookExist")) {
                // 값 형식(Y/N)이 가정과 다르면 여기서 UNEXPECTED_VALUE로 실패한다 → Data4LibParser.yesNo 수정
                parser.parseBookExist(body);
            } else if (name.startsWith("error")) {
                ApiException e = assertThrows(ApiException.class, () -> parser.parseLibSrchByBook(body),
                        name + ": 오류 응답을 실패로 판정해야 함");
                assertEquals(ApiException.Kind.API_ERROR, e.getKind(),
                        name + ": 오류 형식이 가정(response.error)과 다름 → Data4LibParser.throwIfError 수정 필요");
            }
        }
    }

    private static List<Path> sampleFiles() throws IOException {
        if (!Files.isDirectory(DIR)) {
            return List.of();
        }
        try (Stream<Path> s = Files.list(DIR)) {
            return s.filter(p -> p.getFileName().toString().endsWith(".json")).sorted().toList();
        }
    }
}
