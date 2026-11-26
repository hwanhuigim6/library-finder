package com.libraryfinder.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * region 테이블 전체 (광역 17 + 세부지역 264, sql/02_region_seed.sql). 화면의 지역 선택과 서버 검증이 같은 표를 쓴다.
 *
 * @param provinces 광역 (코드 순)
 * @param districts 광역코드 → 그 광역의 세부지역 (코드 순)
 */
public record RegionCatalog(List<Region> provinces, Map<String, List<Region>> districts) {

    /** @param parentCode 광역이면 null, 세부지역이면 소속 광역코드 */
    public record Region(String code, String name, String parentCode) {
    }

    public RegionCatalog {
        provinces = List.copyOf(provinces);
        Map<String, List<Region>> copy = new LinkedHashMap<>();
        districts.forEach((k, v) -> copy.put(k, List.copyOf(v)));
        districts = Collections.unmodifiableMap(copy);
    }

    /** 코드 순으로 정렬된 행 목록(광역·세부 섞여 있어도 됨)에서 만든다. */
    public static RegionCatalog of(List<Region> rows) {
        List<Region> provinces = new ArrayList<>();
        Map<String, List<Region>> districts = new LinkedHashMap<>();
        for (Region r : rows) {
            if (r.parentCode() == null) {
                provinces.add(r);
                districts.putIfAbsent(r.code(), new ArrayList<>());
            }
        }
        for (Region r : rows) {
            if (r.parentCode() != null && districts.containsKey(r.parentCode())) {
                districts.get(r.parentCode()).add(r);
            }
        }
        return new RegionCatalog(provinces, districts);
    }

    public boolean isEmpty() {
        return provinces.isEmpty();
    }

    public boolean isProvince(String code) {
        return code != null && districts.containsKey(code);
    }

    /** dtl이 광역 region에 속한 세부지역이면 true. 다른 광역의 세부지역(예: 11 + 31010)이면 false. */
    public boolean isDistrictOf(String region, String dtl) {
        return find(districts.getOrDefault(region, List.of()), dtl) != null;
    }

    /** JSP의 광역별 optgroup용. 없는 광역이면 빈 목록. */
    public List<Region> districtsOf(String region) {
        return districts.getOrDefault(region, List.of());
    }

    public int districtCount() {
        return districts.values().stream().mapToInt(List::size).sum();
    }

    /** 광역 이름 ("서울"). 모르는 코드면 코드를 그대로 돌려준다. */
    public String provinceName(String region) {
        Region p = find(provinces, region);
        return p == null ? region : p.name();
    }

    /** "서울 강남구", "서울 전체". 검증된 값에만 쓴다 (모르는 코드면 코드를 그대로 쓴다). */
    public String label(String region, String dtl) {
        String head = provinceName(region);
        if (dtl == null || dtl.isEmpty()) {
            return head + " 전체";
        }
        Region d = find(districtsOf(region), dtl);
        return head + " " + (d == null ? dtl : d.name());
    }

    private static Region find(List<Region> list, String code) {
        if (code == null) {
            return null;
        }
        for (Region r : list) {
            if (r.code().equals(code)) {
                return r;
            }
        }
        return null;
    }
}
