package com.libraryfinder.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

import com.libraryfinder.api.DailyCapBudget;

/** api_usage 테이블 (하루 1행: 정보나루 호출 수). */
public class ApiUsageDao implements DailyCapBudget.Counter {

    @Override
    public boolean tryUse(LocalDate day, int cap) throws SQLException {
        try (Connection c = Db.open()) {
            // 오늘 행이 없으면 0으로 만든다 (기본 키 중복은 무시 — 이 테이블에는 외래 키가 없다)
            try (PreparedStatement ps = c.prepareStatement("INSERT IGNORE INTO api_usage (day, calls) VALUES (?, 0)")) {
                ps.setObject(1, day);
                ps.executeUpdate();
            }
            // 상한보다 작을 때만 1 늘린다. 한 문장이라 동시에 여러 요청이 와도 상한을 넘지 않는다.
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE api_usage SET calls = calls + 1 WHERE day = ? AND calls < ?")) {
                ps.setObject(1, day);
                ps.setInt(2, cap);
                return ps.executeUpdate() == 1;
            }
        }
    }

    /** 그날 호출 수 (상태 점검 화면용). 행이 없으면 0. */
    public int used(LocalDate day) throws SQLException {
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement("SELECT calls FROM api_usage WHERE day = ?")) {
            ps.setObject(1, day);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
