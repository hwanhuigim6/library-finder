package com.libraryfinder.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.libraryfinder.api.dto.LibraryInfo;

/**
 * holding_fetch(수집 기록) + holding(소장) 테이블.
 * 성공은 한 트랜잭션으로 "통째로 교체", 실패는 기록만 남기고 기존 소장 데이터는 건드리지 않는다 (PLAN.md 6장 R5).
 */
public class HoldingDao {

    private static final int ERROR_MAX = 500;   // holding_fetch.last_error 길이

    private final LibraryDao libraryDao = new LibraryDao();

    public FetchRecord findFetch(String isbn13, String region, String dtlRegion) throws SQLException {
        try (Connection c = Db.open()) {
            return findFetch(c, isbn13, region, dtlRegion);
        }
    }

    FetchRecord findFetch(Connection c, String isbn13, String region, String dtlRegion) throws SQLException {
        String sql = """
                SELECT fetch_id, isbn13, region, dtl_region, succeeded_at, num_found, last_attempt_at, last_error
                FROM holding_fetch
                WHERE isbn13 = ? AND region = ? AND dtl_region = ?
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, isbn13);
            ps.setString(2, region);
            ps.setString(3, dtlRegion);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                int numFound = rs.getInt("num_found");
                Integer numFoundOrNull = rs.wasNull() ? null : numFound;
                return new FetchRecord(
                        rs.getLong("fetch_id"),
                        rs.getString("isbn13"),
                        rs.getString("region"),
                        rs.getString("dtl_region"),
                        rs.getObject("succeeded_at", LocalDateTime.class),
                        numFoundOrNull,
                        rs.getObject("last_attempt_at", LocalDateTime.class),
                        rs.getString("last_error"));
            }
        }
    }

    /**
     * 성공한 수집 결과를 한 트랜잭션으로 반영한다.
     * library 갱신 → 수집 기록 성공 처리 → 그 수집의 소장 행 전부 삭제 → 새로 저장.
     * 중간에 하나라도 실패하면 rollback 되어 예전 데이터가 그대로 남는다.
     *
     * @return 저장한 소장(holding) 행 수
     */
    public int saveSuccess(String isbn13, String region, String dtlRegion, int numFound,
                           List<LibraryInfo> libs, LocalDateTime now) throws SQLException {
        try (Connection c = Db.open()) {
            c.setAutoCommit(false);
            try {
                libraryDao.upsertAll(c, libs, now);

                // ON DUPLICATE KEY UPDATE에서 MySQL 8의 행 별칭(VALUES … AS new, new.col) 대신 VALUES(col)을 쓴다.
                // 배포 DB인 TiDB가 행 별칭 문법을 지원하지 않기 때문 (2026-11-27 TiDB 8.5.8에서 확인). MySQL 8.0에서도 그대로 동작한다.
                String upsertFetch = """
                        INSERT INTO holding_fetch (isbn13, region, dtl_region, succeeded_at, num_found,
                                                   last_attempt_at, last_error)
                        VALUES (?, ?, ?, ?, ?, ?, NULL)
                        ON DUPLICATE KEY UPDATE
                          succeeded_at = VALUES(succeeded_at), num_found = VALUES(num_found),
                          last_attempt_at = VALUES(last_attempt_at), last_error = NULL
                        """;
                try (PreparedStatement ps = c.prepareStatement(upsertFetch)) {
                    ps.setString(1, isbn13);
                    ps.setString(2, region);
                    ps.setString(3, dtlRegion);
                    ps.setObject(4, now);
                    ps.setInt(5, numFound);
                    ps.setObject(6, now);
                    ps.executeUpdate();
                }
                long fetchId = findFetch(c, isbn13, region, dtlRegion).fetchId();

                try (PreparedStatement ps = c.prepareStatement("DELETE FROM holding WHERE fetch_id = ?")) {
                    ps.setLong(1, fetchId);
                    ps.executeUpdate();
                }

                if (!libs.isEmpty()) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO holding (fetch_id, lib_code) VALUES (?, ?)")) {
                        for (LibraryInfo lib : libs) {
                            ps.setLong(1, fetchId);
                            ps.setString(2, lib.libCode());
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }
                int saved = countHoldings(c, fetchId);   // 실제로 DB에 들어간 행 수
                c.commit();
                return saved;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /**
     * 실패 기록. 시도 시각과 사유만 바꾼다. succeeded_at·num_found·holding은 그대로 둔다.
     * 기록이 없던 범위면 succeeded_at = NULL(= 확인 불가)로 새로 만든다.
     */
    public void recordFailure(String isbn13, String region, String dtlRegion, String error, LocalDateTime now)
            throws SQLException {
        String sql = """
                INSERT INTO holding_fetch (isbn13, region, dtl_region, succeeded_at, num_found,
                                           last_attempt_at, last_error)
                VALUES (?, ?, ?, NULL, NULL, ?, ?)
                ON DUPLICATE KEY UPDATE
                  last_attempt_at = VALUES(last_attempt_at), last_error = VALUES(last_error)
                """;
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, isbn13);
            ps.setString(2, region);
            ps.setString(3, dtlRegion);
            ps.setObject(4, now);
            ps.setString(5, truncate(error));
            ps.executeUpdate();
        }
    }

    /** 마지막 성공 수집의 소장 도서관 목록 (DB만 읽는다). */
    public List<LibraryInfo> listHoldings(String isbn13, String region, String dtlRegion) throws SQLException {
        String sql = """
                SELECT l.lib_code, l.lib_name, l.address, l.tel, l.homepage, l.closed, l.operating_time,
                       l.latitude, l.longitude
                FROM holding_fetch f
                JOIN holding h ON h.fetch_id = f.fetch_id
                JOIN library l ON l.lib_code = h.lib_code
                WHERE f.isbn13 = ? AND f.region = ? AND f.dtl_region = ?
                ORDER BY l.lib_name
                """;
        List<LibraryInfo> out = new ArrayList<>();
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, isbn13);
            ps.setString(2, region);
            ps.setString(3, dtlRegion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new LibraryInfo(
                            rs.getString("lib_code"),
                            rs.getString("lib_name"),
                            rs.getString("address"),
                            rs.getString("tel"),
                            rs.getString("homepage"),
                            rs.getString("closed"),
                            rs.getString("operating_time"),
                            rs.getString("latitude"),
                            rs.getString("longitude")));
                }
            }
        }
        return out;
    }

    /** 이 범위의 소장 행 수. 검증용: 마지막 성공 수집의 num_found와 같아야 한다. */
    public int countHoldings(String isbn13, String region, String dtlRegion) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM holding_fetch f JOIN holding h ON h.fetch_id = f.fetch_id
                WHERE f.isbn13 = ? AND f.region = ? AND f.dtl_region = ?
                """;
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, isbn13);
            ps.setString(2, region);
            ps.setString(3, dtlRegion);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static int countHoldings(Connection c, long fetchId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM holding WHERE fetch_id = ?")) {
            ps.setLong(1, fetchId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static String truncate(String s) {
        if (s == null) {
            return "알 수 없는 오류";
        }
        return s.length() <= ERROR_MAX ? s : s.substring(0, ERROR_MAX);
    }
}
