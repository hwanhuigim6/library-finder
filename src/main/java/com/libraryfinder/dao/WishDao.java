package com.libraryfinder.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.libraryfinder.api.dto.BookInfo;

/**
 * wish_item 테이블 (관심 목록, PK owner_id + isbn13). 방문자(브라우저)마다 목록이 따로 있고,
 * 같은 방문자가 같은 판본을 두 번 담아도 PK 때문에 한 행만 들어간다.
 * owner_id는 web.Visitor가 쿠키로 정한 무작위 ID이고, 모든 쿼리는 이 값으로 범위를 좁힌다.
 */
public class WishDao {

    /** MySQL "Duplicate entry" 오류 번호. */
    private static final int ER_DUP_ENTRY = 1062;

    /**
     * 관심 목록에 넣는다. book 행이 먼저 있어야 한다 (외래 키).
     *
     * @return 새로 넣었으면 true, 이미 있었으면 false
     */
    public boolean add(String ownerId, String isbn13, LocalDateTime now) throws SQLException {
        // INSERT IGNORE는 외래 키 위반까지 경고로 바꿔 삼키므로 쓰지 않는다.
        // 중복(1062)만 "이미 있음"으로 보고, 다른 제약 위반은 그대로 오류로 올린다.
        String sql = "INSERT INTO wish_item (owner_id, isbn13, added_at) VALUES (?, ?, ?)";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ownerId);
            ps.setString(2, isbn13);
            ps.setObject(3, now);
            ps.executeUpdate();
            return true;
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == ER_DUP_ENTRY) {
                return false;
            }
            throw e;
        }
    }

    /**
     * 관심 목록에서 뺀다. wish_item 행만 지우고 book·holding_fetch·holding은 남긴다
     * (다시 담거나 예전 수집 결과를 볼 때 그대로 쓰도록, PLAN.md R4).
     *
     * @return 지웠으면 true, 원래 없었으면 false
     */
    public boolean remove(String ownerId, String isbn13) throws SQLException {
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement("DELETE FROM wish_item WHERE owner_id = ? AND isbn13 = ?")) {
            ps.setString(1, ownerId);
            ps.setString(2, isbn13);
            return ps.executeUpdate() > 0;
        }
    }

    /** 관심 목록 화면용: 책 정보와 담은 시각. */
    public List<WishItem> list(String ownerId, WishItem.Sort sort) throws SQLException {
        String sql = """
                SELECT b.isbn13, b.title, b.authors, b.publisher, b.pub_year, b.vol, b.image_url, w.added_at
                FROM wish_item w
                JOIN book b ON b.isbn13 = w.isbn13
                WHERE w.owner_id = ?
                ORDER BY\s""" + sort.orderBy;   // enum에 적힌 고정 문자열만 붙인다
        List<WishItem> out = new ArrayList<>();
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BookInfo book = new BookInfo(
                            rs.getString("isbn13"),
                            rs.getString("title"),
                            rs.getString("authors"),
                            rs.getString("publisher"),
                            rs.getString("pub_year"),
                            rs.getString("vol"),
                            rs.getString("image_url"));
                    out.add(new WishItem(book, rs.getObject("added_at", LocalDateTime.class)));
                }
            }
        }
        return out;
    }

    /** 이 방문자가 담은 ISBN 전부 (검색 결과의 [담김] 표시, 비교 조건 검증용. 개인 목록이라 작다). */
    public Set<String> allIsbns(String ownerId) throws SQLException {
        Set<String> out = new HashSet<>();
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement("SELECT isbn13 FROM wish_item WHERE owner_id = ?")) {
            ps.setString(1, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(rs.getString(1));
                }
            }
        }
        return out;
    }
}
