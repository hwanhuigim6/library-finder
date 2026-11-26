package com.libraryfinder.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.libraryfinder.api.dto.LibraryInfo;

/**
 * 화면 3 집계 (PLAN.md 7장). DB만 읽는다.
 *
 * "소장" = 그 책의 이 지역 범위 수집이 한 번이라도 성공했고(succeeded_at IS NOT NULL) 그 수집의 holding에 도서관이 있음.
 * 한 번도 성공하지 못한 책은 어느 도서관에서도 세지 않는다 (= 확인 불가, 미소장 아님).
 *
 * IN (?, ?, …)의 ? 개수는 검증을 통과한 ISBN 수(1–10)만큼 만든다. 값은 모두 PreparedStatement로 넣는다.
 */
public class CompareDao {

    /** 책 1권의 이 범위 수집 기록 + 저장된 소장 도서관 수. */
    public record FetchRow(FetchRecord record, int libraryCount) {
    }

    /** 도서관 1곳과 선택한 책 중 소장 권수. */
    public record LibraryCount(LibraryInfo library, int heldCount) {
    }

    /** 집계 SQL (VERIFY.md에서 MySQL에 직접 돌려 화면과 비교할 때도 이 문장을 쓴다). */
    static String aggregateSql(int n) {
        return """
                SELECT l.lib_code, l.lib_name, l.address, l.tel, l.homepage, l.closed, l.operating_time,
                       l.latitude, l.longitude,
                       COUNT(DISTINCT f.isbn13) AS held_count
                FROM holding h
                JOIN holding_fetch f ON f.fetch_id = h.fetch_id
                JOIN library l       ON l.lib_code = h.lib_code
                WHERE f.isbn13 IN (%s)
                  AND f.region = ? AND f.dtl_region = ?
                  AND f.succeeded_at IS NOT NULL
                GROUP BY l.lib_code
                HAVING COUNT(DISTINCT f.isbn13) >= ?
                ORDER BY held_count DESC, l.lib_name ASC, l.lib_code ASC
                """.formatted(placeholders(n));
    }

    /** 선택한 책들의 이 범위 수집 기록 (없는 책은 Map에 없음 = 아직 수집 안 함). */
    public Map<String, FetchRow> fetches(List<String> isbns, String region, String dtl) throws SQLException {
        String sql = """
                SELECT f.fetch_id, f.isbn13, f.region, f.dtl_region, f.succeeded_at, f.num_found,
                       f.last_attempt_at, f.last_error, COUNT(h.lib_code) AS lib_count
                FROM holding_fetch f
                LEFT JOIN holding h ON h.fetch_id = f.fetch_id
                WHERE f.isbn13 IN (%s) AND f.region = ? AND f.dtl_region = ?
                GROUP BY f.fetch_id
                """.formatted(placeholders(isbns.size()));
        Map<String, FetchRow> out = new LinkedHashMap<>();
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            int i = bindIsbns(ps, isbns);
            ps.setString(i++, region);
            ps.setString(i, dtl);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int numFound = rs.getInt("num_found");
                    Integer numFoundOrNull = rs.wasNull() ? null : numFound;
                    FetchRecord record = new FetchRecord(
                            rs.getLong("fetch_id"),
                            rs.getString("isbn13"),
                            rs.getString("region"),
                            rs.getString("dtl_region"),
                            rs.getObject("succeeded_at", LocalDateTime.class),
                            numFoundOrNull,
                            rs.getObject("last_attempt_at", LocalDateTime.class),
                            rs.getString("last_error"));
                    out.put(record.isbn13(), new FetchRow(record, rs.getInt("lib_count")));
                }
            }
        }
        return out;
    }

    /** 도서관별 소장 권수 — min권 이상만, 많은 순 → 도서관명 순. */
    public List<LibraryCount> aggregate(List<String> isbns, String region, String dtl, int min) throws SQLException {
        List<LibraryCount> out = new ArrayList<>();
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(aggregateSql(isbns.size()))) {
            int i = bindIsbns(ps, isbns);
            ps.setString(i++, region);
            ps.setString(i++, dtl);
            ps.setInt(i, min);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LibraryInfo lib = new LibraryInfo(
                            rs.getString("lib_code"),
                            rs.getString("lib_name"),
                            nz(rs.getString("address")),
                            nz(rs.getString("tel")),
                            nz(rs.getString("homepage")),
                            nz(rs.getString("closed")),
                            nz(rs.getString("operating_time")),
                            nz(rs.getString("latitude")),
                            nz(rs.getString("longitude")));
                    out.add(new LibraryCount(lib, rs.getInt("held_count")));
                }
            }
        }
        return out;
    }

    /**
     * 도서관 코드 → 그 도서관이 소장한 선택 책 ISBN. 소장 책 제목을 보여 주려고 집계와 같은 조건으로 한 번 더 읽는다
     * (GROUP_CONCAT은 기본 길이 1024자 제한이 있어 쓰지 않는다, PLAN.md 7장).
     */
    public Map<String, Set<String>> heldIsbnsByLibrary(List<String> isbns, String region, String dtl)
            throws SQLException {
        String sql = """
                SELECT h.lib_code, f.isbn13
                FROM holding h
                JOIN holding_fetch f ON f.fetch_id = h.fetch_id
                WHERE f.isbn13 IN (%s) AND f.region = ? AND f.dtl_region = ?
                  AND f.succeeded_at IS NOT NULL
                """.formatted(placeholders(isbns.size()));
        Map<String, Set<String>> out = new LinkedHashMap<>();
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            int i = bindIsbns(ps, isbns);
            ps.setString(i++, region);
            ps.setString(i, dtl);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.computeIfAbsent(rs.getString(1), _ -> new LinkedHashSet<>()).add(rs.getString(2));
                }
            }
        }
        return out;
    }

    /**
     * 선택한 책 중 이 도서관이 소장한 것 (이 지역 범위의 성공한 수집 기준, 선택 순서).
     * 대출 상태는 이 책들만 조회한다 — 소장하지 않은 책까지 부르지 않고, 엉뚱한 도서관 코드로는 아무것도 부르지 않게.
     */
    public List<String> heldIsbns(String libCode, List<String> isbns, String region, String dtl) throws SQLException {
        String sql = """
                SELECT DISTINCT f.isbn13
                FROM holding h
                JOIN holding_fetch f ON f.fetch_id = h.fetch_id
                WHERE h.lib_code = ? AND f.isbn13 IN (%s) AND f.region = ? AND f.dtl_region = ?
                  AND f.succeeded_at IS NOT NULL
                """.formatted(placeholders(isbns.size()));
        Set<String> found = new LinkedHashSet<>();
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, libCode);
            int i = 2;
            for (String isbn : isbns) {
                ps.setString(i++, isbn);
            }
            ps.setString(i++, region);
            ps.setString(i, dtl);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    found.add(rs.getString(1));
                }
            }
        }
        return isbns.stream().filter(found::contains).toList();
    }

    static String placeholders(int n) {
        if (n < 1) {
            throw new IllegalArgumentException("ISBN이 1개 이상 있어야 합니다.");
        }
        return String.join(", ", Collections.nCopies(n, "?"));
    }

    /** @return 다음에 채울 매개변수 번호 */
    private static int bindIsbns(PreparedStatement ps, List<String> isbns) throws SQLException {
        int i = 1;
        for (String isbn : isbns) {
            ps.setString(i++, isbn);
        }
        return i;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
