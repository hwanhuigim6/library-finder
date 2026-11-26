package com.libraryfinder.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.libraryfinder.util.Validators;

/**
 * 화면 2에서 고른 비교 조건: 책 1–10권 + 광역(필수) + 세부지역(선택). 검증을 통과한 값만 담는다.
 * 화면(JS)에서 막지 않아도, 주소창·직접 보낸 요청이 여기서 걸러진다.
 *
 * @param isbns 고른 순서대로, 중복 없음
 * @param dtl   ""이면 광역 전체
 */
public record Selection(List<String> isbns, String region, String dtl) {

    public static final int MIN_BOOKS = 1;
    /** [가정] 상세를 펼칠 때 bookExist 호출 수를 제한하려고 (PLAN.md 4장). */
    public static final int MAX_BOOKS = 10;
    /** 이보다 많은 isbn 값은 화면에서 올 수 없는 요청이므로 하나씩 보지 않고 거부한다. */
    public static final int MAX_RAW_VALUES = 100;

    public Selection {
        isbns = List.copyOf(isbns);
    }

    /** @param errors 비어 있으면 통과 (selection이 null이 아님) */
    public record Check(Selection selection, List<String> errors) {
        public boolean ok() {
            return errors.isEmpty();
        }
    }

    /**
     * @param rawIsbns 요청의 isbn 값들 (null 가능)
     * @param wished   관심 목록의 ISBN — 목록에 없는 책은 비교 대상이 될 수 없다
     */
    public static Check check(String[] rawIsbns, String rawRegion, String rawDtl,
                              RegionCatalog regions, Set<String> wished) {
        List<String> errors = new ArrayList<>();
        String[] raw = rawIsbns == null ? new String[0] : rawIsbns;
        String region = Validators.trimToEmpty(rawRegion);
        String dtl = Validators.trimToEmpty(rawDtl);

        // 1) 책
        Set<String> isbns = new LinkedHashSet<>();
        if (raw.length > MAX_RAW_VALUES) {
            errors.add("책 선택 값이 너무 많습니다 (" + raw.length + "개).");
        } else {
            boolean badFormat = false;
            boolean notWished = false;
            for (String r : raw) {
                String isbn = Validators.normalizeIsbn(r);
                if (!Validators.isValidIsbn13(isbn)) {
                    badFormat = true;
                } else if (!wished.contains(isbn)) {
                    notWished = true;
                } else {
                    isbns.add(isbn);   // 같은 ISBN이 두 번 와도 한 권으로 센다
                }
            }
            if (badFormat) {
                errors.add("ISBN13 형식이 올바르지 않은 값이 섞여 있습니다.");
            }
            if (notWished) {
                errors.add("관심 목록에 없는 책이 섞여 있습니다 (다른 창에서 뺐을 수 있습니다). 목록을 다시 확인하세요.");
            }
            if (!badFormat && !notWished) {
                if (isbns.size() < MIN_BOOKS) {
                    errors.add("비교할 책을 " + MIN_BOOKS + "권 이상 고르세요.");
                } else if (isbns.size() > MAX_BOOKS) {
                    errors.add("한 번에 " + MAX_BOOKS + "권까지 비교할 수 있습니다 (지금 " + isbns.size() + "권 선택).");
                }
            }
        }

        // 2) 지역 — region 테이블(매뉴얼 부록)에 있는 값만
        if (regions.isEmpty()) {
            errors.add("지역 코드표(region 테이블)가 비어 있습니다. sql/02_region_seed.sql을 실행하세요.");
        } else if (region.isEmpty()) {
            errors.add("광역 지역을 고르세요.");
        } else if (!regions.isProvince(region)) {
            errors.add("광역 지역코드가 올바르지 않습니다.");
        } else if (!dtl.isEmpty() && !regions.isDistrictOf(region, dtl)) {
            // 코드는 숫자일 때만 메시지에 넣는다 (화면 출력은 어차피 c:out)
            errors.add("세부지역이 고른 광역 지역(" + regions.provinceName(region) + ")에 속하지 않습니다"
                    + (dtl.matches("\\d{1,5}") ? " (세부지역 코드 " + dtl + ")." : "."));
        }

        if (!errors.isEmpty()) {
            return new Check(null, List.copyOf(errors));
        }
        return new Check(new Selection(new ArrayList<>(isbns), region, dtl), List.of());
    }
}
