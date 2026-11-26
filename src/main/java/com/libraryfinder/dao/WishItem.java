package com.libraryfinder.dao;

import java.time.LocalDateTime;

import com.libraryfinder.api.dto.BookInfo;
import com.libraryfinder.util.Times;

/** 관심 목록 한 줄 = wish_item ⋈ book. */
public record WishItem(BookInfo book, LocalDateTime addedAt) {

    /** JSP용 "2026-11-22 14:03". */
    public String addedAtText() {
        return Times.text(addedAt);
    }

    /** 관심 목록 정렬. ORDER BY 절은 여기 적힌 것만 쓴다 (주소창 값을 SQL에 넣지 않는다). */
    public enum Sort {
        ADDED("added", "담은 순", "w.added_at DESC, w.isbn13"),
        TITLE("title", "제목순", "b.title, w.isbn13");

        private final String param;
        private final String label;
        final String orderBy;

        Sort(String param, String label, String orderBy) {
            this.param = param;
            this.label = label;
            this.orderBy = orderBy;
        }

        public String getParam() {
            return param;
        }

        public String getLabel() {
            return label;
        }

        /** 모르는 값이면 기본값(담은 순). */
        public static Sort from(String param) {
            for (Sort s : values()) {
                if (s.param.equals(param)) {
                    return s;
                }
            }
            return ADDED;
        }
    }
}
