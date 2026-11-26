package com.libraryfinder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.libraryfinder.util.Validators;

/**
 * sql/02_region_seed.sql이 매뉴얼 부록(v20260620, 62–70쪽)과 맞는지 — DB 없이 파일만 읽어 검사한다.
 * 매뉴얼 세부지역 266행 = 넣은 264개 + "(코드삭제)" 2개(23030, 37310).
 */
class RegionSeedTest {

    static final Path SEED = Path.of("sql", "02_region_seed.sql");
    private static final Pattern ROW = Pattern.compile("\\('(\\d{2,5})', '([^']*)', (?:NULL|'(\\d{2})')\\)");

    /** seed 파일의 행 (다른 테스트도 실제 지역표로 검사할 때 쓴다). */
    static List<RegionCatalog.Region> rows() throws IOException {
        String sql = Files.readString(SEED, StandardCharsets.UTF_8);
        List<RegionCatalog.Region> out = new ArrayList<>();
        Matcher m = ROW.matcher(sql);
        while (m.find()) {
            out.add(new RegionCatalog.Region(m.group(1), m.group(2), m.group(3)));
        }
        return out;
    }

    static RegionCatalog catalog() throws IOException {
        return RegionCatalog.of(rows());
    }

    @Test
    void 광역_17개는_매뉴얼_지역코드표와_같다() throws IOException {
        Map<String, String> provinces = new LinkedHashMap<>();
        rows().stream().filter(r -> r.parentCode() == null).forEach(r -> provinces.put(r.code(), r.name()));
        assertEquals(Validators.REGIONS, provinces);
    }

    @Test
    void 세부지역_264개_코드는_겹치지_않고_앞_두자리가_소속_광역이다() throws IOException {
        List<RegionCatalog.Region> districts = rows().stream().filter(r -> r.parentCode() != null).toList();
        assertEquals(264, districts.size());
        Set<String> codes = new HashSet<>();
        for (RegionCatalog.Region d : districts) {
            assertTrue(d.code().matches("\\d{5}"), d.code());
            assertTrue(d.code().startsWith(d.parentCode()), d.code() + " → " + d.parentCode());
            assertTrue(Validators.REGIONS.containsKey(d.parentCode()), d.code());
            assertFalse(d.name().isBlank(), d.code());
            assertTrue(codes.add(d.code()), "중복 " + d.code());
        }
    }

    @Test
    void 광역별_세부지역_수() throws IOException {
        RegionCatalog cat = catalog();
        Map<String, Integer> expected = new LinkedHashMap<>();
        // 매뉴얼 표를 광역별로 센 값 (인천·경북은 코드삭제 1개씩 뺀 수)
        expected.put("11", 25); expected.put("21", 16); expected.put("22", 9);  expected.put("23", 10);
        expected.put("24", 5);  expected.put("25", 5);  expected.put("26", 5);  expected.put("29", 1);
        expected.put("31", 51); expected.put("32", 18); expected.put("33", 15); expected.put("34", 17);
        expected.put("35", 16); expected.put("36", 22); expected.put("37", 24); expected.put("38", 23);
        expected.put("39", 2);
        expected.forEach((code, n) -> assertEquals(n, cat.districtsOf(code).size(), "광역 " + code));
        assertEquals(264, cat.districtCount());
    }

    @Test
    void 매뉴얼에서_직접_대조한_코드() throws IOException {
        Map<String, String> byCode = new LinkedHashMap<>();
        rows().forEach(r -> byCode.put(r.code(), r.name()));
        // 페이지 경계(63/64, 64/65 …)에 걸린 행 위주로 PDF와 대조
        Map<String, String> spot = Map.ofEntries(
                Map.entry("11010", "종로구"), Map.entry("11230", "강남구"), Map.entry("11250", "강동구"),
                Map.entry("21010", "중구"), Map.entry("21510", "기장군"), Map.entry("22520", "군위군"),
                Map.entry("23090", "미추홀구"), Map.entry("23520", "옹진군"), Map.entry("24010", "동구"),
                Map.entry("29010", "세종시"), Map.entry("31023", "성남시 분당구"), Map.entry("31091", "안산시 상록구"),
                Map.entry("31104", "고양시 일산서구"), Map.entry("32510", "홍천군"), Map.entry("33044", "청주시 청원구"),
                Map.entry("34530", "부여군"), Map.entry("36620", "무안군"), Map.entry("37630", "울릉군"),
                Map.entry("38090", "거제시"), Map.entry("38115", "창원시 진해구"), Map.entry("39020", "서귀포시"));
        spot.forEach((code, name) -> assertEquals(name, byCode.get(code), code));
        assertFalse(byCode.containsKey("23030"), "인천 남구 (코드삭제)");
        assertFalse(byCode.containsKey("37310"), "경북 군위군 (코드삭제)");
    }
}
