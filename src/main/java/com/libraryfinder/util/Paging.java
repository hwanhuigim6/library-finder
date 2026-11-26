package com.libraryfinder.util;

/**
 * 검색 결과 페이지 계산. srchBooks 응답에는 numFound(전체 건수)만 있고 pageNo·pageSize가 없으므로
 * 전체 페이지 수는 ⌈numFound ÷ 요청한 pageSize⌉로 계산한다 (PLAN.md 2.1절).
 *
 * @param numFound 전체 건수 (응답 값)
 * @param page     요청한 페이지 (1부터)
 * @param pageSize 요청한 한 페이지 크기
 * @param received 이번 페이지에서 실제로 받은 건수 ("21–40" 표시는 이 값으로 계산)
 */
public record Paging(int numFound, int page, int pageSize, int received) {

    public Paging {
        if (page < 1 || pageSize < 1 || numFound < 0 || received < 0) {
            throw new IllegalArgumentException("page·pageSize는 1 이상, numFound·received는 0 이상");
        }
    }

    public int totalPages() {
        return (numFound + pageSize - 1) / pageSize;
    }

    /** 이번 페이지 첫 항목 번호 (1부터). 받은 것이 없으면 0. */
    public int firstItem() {
        return received == 0 ? 0 : (page - 1) * pageSize + 1;
    }

    /** 이번 페이지 마지막 항목 번호. 받은 것이 없으면 0. */
    public int lastItem() {
        return received == 0 ? 0 : firstItem() + received - 1;
    }

    public boolean hasPrev() {
        return page > 1;
    }

    public boolean hasNext() {
        return page < totalPages();
    }

    /** 결과는 있는데 이 페이지가 비었다 = 주소창에 너무 큰 page를 넣은 경우. 0건 검색과 구별한다. */
    public boolean outOfRange() {
        return numFound > 0 && received == 0;
    }
}
