package com.libraryfinder.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.libraryfinder.api.dto.BookExistResult;

/**
 * loan_check 테이블 (PK lib_code + isbn13 → 최신 1건만 유지).
 * 성공은 값을 바꾸고, 실패는 시도 시각과 사유만 남긴다 (예전 성공 값은 그대로 — holding_fetch와 같은 규칙).
 */
public class LoanCheckDao {

    private static final int ERROR_MAX = 500;

    /** 이 도서관의 조회 기록 (ISBN → 행). 없는 책은 Map에 없다. */
    public Map<String, LoanCheck> find(String libCode, List<String> isbns) throws SQLException {
        Map<String, LoanCheck> out = new LinkedHashMap<>();
        if (isbns.isEmpty()) {
            return out;
        }
        String sql = """
                SELECT lib_code, isbn13, has_book, loan_available, basis_date, checked_at, last_attempt_at, last_error
                FROM loan_check
                WHERE lib_code = ? AND isbn13 IN (%s)
                """.formatted(String.join(", ", Collections.nCopies(isbns.size(), "?")));
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, libCode);
            for (int i = 0; i < isbns.size(); i++) {
                ps.setString(i + 2, isbns.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LoanCheck row = new LoanCheck(
                            rs.getString("lib_code"),
                            rs.getString("isbn13"),
                            rs.getString("has_book"),
                            rs.getString("loan_available"),
                            rs.getObject("basis_date", LocalDate.class),
                            rs.getObject("checked_at", LocalDateTime.class),
                            rs.getObject("last_attempt_at", LocalDateTime.class),
                            rs.getString("last_error"));
                    out.put(row.isbn13(), row);
                }
            }
        }
        return out;
    }

    public void saveSuccess(String libCode, String isbn13, BookExistResult result, LocalDate basisDate,
                            LocalDateTime now) throws SQLException {
        // ON DUPLICATE KEY UPDATE에서 MySQL 8의 행 별칭(VALUES … AS new, new.col) 대신 VALUES(col)을 쓴다.
        // 배포 DB인 TiDB가 행 별칭 문법을 지원하지 않기 때문 (2026-11-27 TiDB 8.5.8에서 확인). MySQL 8.0에서도 그대로 동작한다.
        String sql = """
                INSERT INTO loan_check (lib_code, isbn13, has_book, loan_available, basis_date, checked_at,
                                        last_attempt_at, last_error)
                VALUES (?, ?, ?, ?, ?, ?, ?, NULL)
                ON DUPLICATE KEY UPDATE
                  has_book = VALUES(has_book), loan_available = VALUES(loan_available), basis_date = VALUES(basis_date),
                  checked_at = VALUES(checked_at), last_attempt_at = VALUES(last_attempt_at), last_error = NULL
                """;
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, libCode);
            ps.setString(2, isbn13);
            ps.setString(3, result.hasBook() ? "Y" : "N");
            ps.setString(4, result.loanAvailable() ? "Y" : "N");
            ps.setObject(5, basisDate);
            ps.setObject(6, now);
            ps.setObject(7, now);
            ps.executeUpdate();
        }
    }

    /** 실패: 시도 시각·사유만. 처음이면 값이 모두 NULL인 행(= 조회 실패)을 만든다. */
    public void recordFailure(String libCode, String isbn13, String error, LocalDateTime now) throws SQLException {
        String sql = """
                INSERT INTO loan_check (lib_code, isbn13, has_book, loan_available, basis_date, checked_at,
                                        last_attempt_at, last_error)
                VALUES (?, ?, NULL, NULL, NULL, NULL, ?, ?)
                ON DUPLICATE KEY UPDATE
                  last_attempt_at = VALUES(last_attempt_at), last_error = VALUES(last_error)
                """;
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, libCode);
            ps.setString(2, isbn13);
            ps.setObject(3, now);
            ps.setString(4, error == null ? "알 수 없는 오류"
                    : error.length() <= ERROR_MAX ? error : error.substring(0, ERROR_MAX));
            ps.executeUpdate();
        }
    }
}
