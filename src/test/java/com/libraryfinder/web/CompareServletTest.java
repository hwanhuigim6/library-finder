package com.libraryfinder.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.libraryfinder.service.CollectResult;
import com.libraryfinder.service.Selection;

class CompareServletTest {

    @Test
    void 결과_화면_주소() {
        Selection s = new Selection(List.of("9788936434120", "9791190090018"), "11", "11230");
        assertEquals("/lf/compare?region=11&dtl=11230&isbn=9788936434120&isbn=9791190090018",
                CompareServlet.url("/lf", s, 1));
        assertEquals("/lf/compare?region=31&isbn=9788936434120&min=2",
                CompareServlet.url("/lf", new Selection(List.of("9788936434120"), "31", ""), 2));
    }

    @Test
    void 최소_권수_선택지() {
        assertEquals(List.of(1, 2, 3, 4), CompareServlet.minOptions(4));
    }

    @Test
    void 수집_요약_안내() {
        CollectServlet.Summary s = new CollectServlet.Summary();
        s.add(new CollectResult(CollectResult.Status.COLLECTED, "ok"));
        s.add(new CollectResult(CollectResult.Status.SKIPPED_FRESH, "skip"));
        s.add(CollectResult.failed("HTTP 오류: HTTP 500"));
        s.add(CollectResult.failed("HTTP 오류: HTTP 500"));
        assertEquals("warning", s.level());
        String m = s.message(4);
        assertTrue(m.startsWith("선택한 4권 — 새로 수집 1권, 최근 7일 안에 받은 데이터 사용 1권 (API 호출 안 함), 수집 실패 2권."), m);
        assertTrue(m.contains("HTTP 500") && !m.contains("그 밖의 사유"), m);   // 같은 사유는 한 번만

        CollectServlet.Summary allFail = new CollectServlet.Summary();
        allFail.add(CollectResult.failed("a"));
        allFail.add(CollectResult.failed("b"));
        assertEquals("danger", allFail.level());
        assertTrue(allFail.message(2).contains("그 밖의 사유"));

        CollectServlet.Summary good = new CollectServlet.Summary();
        good.add(new CollectResult(CollectResult.Status.COLLECTED, "ok"));
        assertEquals("success", good.level());
    }
}
