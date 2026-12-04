package com.libraryfinder.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.libraryfinder.api.dto.BookInfo;
import com.libraryfinder.util.Validators;

/** book 테이블 (PK isbn13). */
public class BookDao {

    public Optional<BookInfo> find(String isbn13) throws SQLException {
        String sql = "SELECT isbn13, title, authors, publisher, pub_year, vol, image_url FROM book WHERE isbn13 = ?";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, isbn13);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new BookInfo(
                        rs.getString("isbn13"),
                        rs.getString("title"),
                        rs.getString("authors"),
                        rs.getString("publisher"),
                        rs.getString("pub_year"),
                        rs.getString("vol"),
                        rs.getString("image_url")));
            }
        }
    }

    /** 여러 권을 한 번에 (화면 3). 없는 ISBN은 Map에 없다. */
    public Map<String, BookInfo> findAll(List<String> isbns) throws SQLException {
        Map<String, BookInfo> out = new LinkedHashMap<>();
        if (isbns.isEmpty()) {
            return out;
        }
        String sql = "SELECT isbn13, title, authors, publisher, pub_year, vol, image_url FROM book WHERE isbn13 IN ("
                + String.join(", ", Collections.nCopies(isbns.size(), "?")) + ")";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < isbns.size(); i++) {
                ps.setString(i + 1, isbns.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.put(rs.getString("isbn13"), new BookInfo(
                            rs.getString("isbn13"),
                            rs.getString("title"),
                            rs.getString("authors"),
                            rs.getString("publisher"),
                            rs.getString("pub_year"),
                            rs.getString("vol"),
                            rs.getString("image_url")));
                }
            }
        }
        return out;
    }

    /**
     * 있으면 최신 값으로 바꾸고, 없으면 넣는다. PK가 isbn13이라 같은 판본은 한 행뿐이다.
     * 정보나루 문서에 글자 수 제한이 없어, 칸(sql/01_schema.sql)보다 긴 값은 칸 길이만큼만 저장한다.
     */
    public void upsert(BookInfo book, LocalDateTime now) throws SQLException {
        // ON DUPLICATE KEY UPDATE에서 MySQL 8의 행 별칭(VALUES … AS new, new.col) 대신 VALUES(col)을 쓴다.
        // 배포 DB인 TiDB가 행 별칭 문법을 지원하지 않기 때문 (2026-11-27 TiDB 8.5.8에서 확인). MySQL 8.0에서도 그대로 동작한다.
        String sql = """
                INSERT INTO book (isbn13, title, authors, publisher, pub_year, vol, image_url, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                  title = VALUES(title), authors = VALUES(authors), publisher = VALUES(publisher),
                  pub_year = VALUES(pub_year), vol = VALUES(vol), image_url = VALUES(image_url),
                  updated_at = VALUES(updated_at)
                """;
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, book.isbn13());
            ps.setString(2, Validators.clip(book.title(), 1000));
            ps.setString(3, Validators.clip(book.authors(), 1000));
            ps.setString(4, Validators.clip(book.publisher(), 300));
            ps.setString(5, Validators.clip(book.pubYear(), 10));
            ps.setString(6, Validators.clip(book.vol(), 100));
            ps.setString(7, Validators.clip(book.imageUrl(), 1000));
            ps.setObject(8, now);
            ps.executeUpdate();
        }
    }
}
