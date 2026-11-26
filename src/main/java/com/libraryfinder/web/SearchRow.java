package com.libraryfinder.web;

import com.libraryfinder.api.dto.BookInfo;
import com.libraryfinder.util.Validators;

/**
 * 검색 결과 한 줄 (search.jsp용).
 *
 * @param book     정보나루 응답의 책 정보 (화면에서는 c:out으로만 출력)
 * @param wished   이미 관심 목록에 있으면 true → [담김]
 * @param addable  ISBN13이 올바를 때만 [담기]를 보여 준다
 * @param coverUrl 표지 주소. http(s)일 때만, 아니면 null. 표시만 하고 저장·복사하지 않는다 (매뉴얼 이용 조건).
 */
public record SearchRow(BookInfo book, boolean wished, boolean addable, String coverUrl) {

    public static SearchRow of(BookInfo book, boolean wished) {
        return new SearchRow(book, wished,
                Validators.isValidIsbn13(book.isbn13()),
                Validators.safeHttpUrl(book.imageUrl()));
    }
}
