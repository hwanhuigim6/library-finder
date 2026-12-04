package com.libraryfinder.util;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 사용자 입력 검증. 정보나루에 보내기 전에 서버에서 한 번 더 확인한다.
 * 광역 지역코드는 공식 매뉴얼 부록(62쪽)의 17개.
 * 정식 화면(관심 목록·수집)은 region 테이블(sql/02_region_seed.sql)로 검증한다 — service.Selection.
 * 여기의 REGIONS와 isValidDtlRegion(앞 두 자리만 비교)은 HoldingCollector가 한 번 더 확인할 때 쓴다 (마지막 안전장치).
 * 두 표가 같은지는 RegionSeedTest가 확인한다.
 */
public final class Validators {

    /** 광역 지역코드 → 이름 (매뉴얼 순서 그대로). */
    public static final Map<String, String> REGIONS;

    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("11", "서울");
        m.put("21", "부산");
        m.put("22", "대구");
        m.put("23", "인천");
        m.put("24", "광주");
        m.put("25", "대전");
        m.put("26", "울산");
        m.put("29", "세종");
        m.put("31", "경기");
        m.put("32", "강원");
        m.put("33", "충북");
        m.put("34", "충남");
        m.put("35", "전북");
        m.put("36", "전남");
        m.put("37", "경북");
        m.put("38", "경남");
        m.put("39", "제주");
        REGIONS = Collections.unmodifiableMap(m);
    }

    private Validators() {
    }

    /** "978-89-364-3412-0" 처럼 하이픈·공백이 섞여 와도 숫자만 남긴다. null이면 빈 문자열. */
    public static String normalizeIsbn(String raw) {
        return raw == null ? "" : raw.replaceAll("[\\s-]", "");
    }

    /** 숫자 13자리이고 ISBN-13 체크 숫자(마지막 자리)가 맞으면 true. */
    public static boolean isValidIsbn13(String isbn) {
        if (isbn == null || !isbn.matches("\\d{13}")) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = isbn.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        int check = (10 - sum % 10) % 10;
        return check == isbn.charAt(12) - '0';
    }

    public static boolean isValidRegion(String region) {
        return region != null && REGIONS.containsKey(region);
    }

    /** 세부지역은 비어 있거나(광역 전체), 5자리이면서 앞 2자리가 광역코드와 같아야 한다. */
    public static boolean isValidDtlRegion(String region, String dtlRegion) {
        if (dtlRegion == null || dtlRegion.isEmpty()) {
            return true;
        }
        return region != null && dtlRegion.matches("\\d{5}") && dtlRegion.startsWith(region);
    }

    /** null → "" , 앞뒤 공백 제거. */
    public static String trimToEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    /**
     * 앞에서부터 max글자까지만. DB 칸보다 긴 값이 하나 왔다고 저장 전체가 실패하지 않게 하거나,
     * 주소에 넣는 글자 길이를 막을 때 쓴다. 두 칸짜리 문자(이모지 등)는 반으로 자르지 않는다.
     */
    public static String clip(String s, int max) {
        if (s == null || s.length() <= max) {
            return s;
        }
        return s.substring(0, Character.isHighSurrogate(s.charAt(max - 1)) ? max - 1 : max);
    }

    /**
     * 주소창의 page 값. 숫자가 아니거나 1보다 작으면 1, max보다 크면 max.
     * 잘못된 값으로 오류 화면을 띄우기보다 가까운 정상 값으로 바꾼다.
     */
    public static int parsePage(String raw, int max) {
        String s = trimToEmpty(raw);
        if (!s.matches("\\d{1,9}")) {
            return 1;
        }
        int page = Integer.parseInt(s);
        return Math.max(1, Math.min(page, max));
    }

    /**
     * 정보나루가 준 이미지·홈페이지 주소를 화면에 넣어도 되는지. http(s)로 시작할 때만 그대로 돌려주고
     * 아니면 null (javascript: 같은 주소가 섞여 와도 링크·이미지로 쓰지 않는다).
     */
    public static String safeHttpUrl(String url) {
        String s = trimToEmpty(url);
        String lower = s.toLowerCase(java.util.Locale.ROOT);
        return (lower.startsWith("http://") || lower.startsWith("https://")) ? s : null;
    }
}
