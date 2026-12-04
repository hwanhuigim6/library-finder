package com.libraryfinder.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import com.libraryfinder.api.dto.LibraryInfo;
import com.libraryfinder.util.Validators;

/**
 * library 테이블 (PK lib_code). 수집 트랜잭션 안에서 호출되므로 Connection을 받는다.
 * 도서관 한 곳의 긴 값 때문에 수집 전체가 rollback되지 않게, 칸(sql/01_schema.sql)보다 긴 값은 칸 길이만큼만 저장한다.
 */
public class LibraryDao {

    public void upsertAll(Connection c, List<LibraryInfo> libs, LocalDateTime now) throws SQLException {
        if (libs.isEmpty()) {
            return;
        }
        // ON DUPLICATE KEY UPDATE에서 MySQL 8의 행 별칭(VALUES … AS new, new.col) 대신 VALUES(col)을 쓴다.
        // 배포 DB인 TiDB가 행 별칭 문법을 지원하지 않기 때문 (2026-11-27 TiDB 8.5.8에서 확인). MySQL 8.0에서도 그대로 동작한다.
        String sql = """
                INSERT INTO library (lib_code, lib_name, address, tel, homepage, closed, operating_time,
                                     latitude, longitude, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                  lib_name = VALUES(lib_name), address = VALUES(address), tel = VALUES(tel), homepage = VALUES(homepage),
                  closed = VALUES(closed), operating_time = VALUES(operating_time),
                  latitude = VALUES(latitude), longitude = VALUES(longitude), updated_at = VALUES(updated_at)
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (LibraryInfo lib : libs) {
                ps.setString(1, lib.libCode());
                ps.setString(2, lib.libName().isEmpty() ? "(이름 없음)" : Validators.clip(lib.libName(), 300));
                ps.setString(3, Validators.clip(lib.address(), 500));
                ps.setString(4, Validators.clip(lib.tel(), 100));
                ps.setString(5, Validators.clip(lib.homepage(), 1000));
                ps.setString(6, lib.closed());
                ps.setString(7, lib.operatingTime());
                ps.setString(8, Validators.clip(lib.latitude(), 30));
                ps.setString(9, Validators.clip(lib.longitude(), 30));
                ps.setObject(10, now);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
