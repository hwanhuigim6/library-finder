package com.libraryfinder.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import com.libraryfinder.config.AppConfig;

/**
 * DB 연결. 요청마다 열고 try-with-resources로 닫는다 (개인용이라 커넥션 풀 없음 [가정]).
 * 주소·계정·비밀번호는 환경변수 DB_URL, DB_USER, DB_PASSWORD에서 읽는다.
 */
public final class Db {

    static {
        // Tomcat에서는 WEB-INF/lib의 드라이버가 자동 등록되지 않는 경우가 있어 직접 불러 둔다.
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Db() {
    }

    /** @throws com.libraryfinder.config.MissingConfigException 환경변수가 없을 때 */
    public static Connection open() throws SQLException {
        return DriverManager.getConnection(
                AppConfig.require(AppConfig.DB_URL),
                AppConfig.require(AppConfig.DB_USER),
                AppConfig.require(AppConfig.DB_PASSWORD));
    }
}
