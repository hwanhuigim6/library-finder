package com.libraryfinder.web;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.libraryfinder.config.AppConfig;
import com.libraryfinder.config.MissingConfigException;
import com.libraryfinder.dao.ApiUsageDao;
import com.libraryfinder.dao.Db;
import com.libraryfinder.util.Times;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 0단계 확인 화면: JSTL 동작, 환경변수(이름과 설정 여부만), DB 연결과 테이블 존재.
 * 비밀값 자체는 절대 화면에 내보내지 않는다.
 */
@WebServlet("/health")
public class HealthServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    static final List<String> TABLES =
            List.of("book", "wish_item", "library", "holding_fetch", "holding", "loan_check", "region", "api_usage");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, Boolean> env = new LinkedHashMap<>();
        for (String name : AppConfig.REQUIRED) {
            env.put(name, AppConfig.isSet(name));
        }
        req.setAttribute("env", env);
        req.setAttribute("baseUrl", AppConfig.baseUrl());
        req.setAttribute("baseUrlCustom", AppConfig.isSet(AppConfig.BASE_URL));
        req.setAttribute("apiCap", AppConfig.dailyCap());

        try (Connection c = Db.open()) {
            req.setAttribute("dbOk", true);
            req.setAttribute("dbVersion", c.getMetaData().getDatabaseProductVersion());
            List<String> found = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE()");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    found.add(rs.getString(1).toLowerCase());
                }
            }
            req.setAttribute("missingTables", TABLES.stream().filter(t -> !found.contains(t)).toList());
            if (found.contains("region")) {
                // 3단계 seed 확인: 광역 17 + 세부지역 264 (sql/02_region_seed.sql)
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT COALESCE(SUM(parent_code IS NULL), 0), COALESCE(SUM(parent_code IS NOT NULL), 0) FROM region");
                     ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    req.setAttribute("regionProvinces", rs.getInt(1));
                    req.setAttribute("regionDistricts", rs.getInt(2));
                }
            }
            // 공개 배포용 변경(03_multi_visitor.sql)이 적용됐는지: wish_item에 owner_id 칸이 있어야 한다
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
                            + "AND TABLE_NAME = 'wish_item' AND COLUMN_NAME = 'owner_id'");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                req.setAttribute("needsVisitorMigration", found.contains("wish_item") && rs.getInt(1) == 0);
            }
            if (found.contains("api_usage")) {
                req.setAttribute("apiUsedToday", new ApiUsageDao().used(Times.now().toLocalDate()));
            }
        } catch (MissingConfigException e) {
            req.setAttribute("dbOk", false);
            req.setAttribute("dbMessage", e.getMessage());
        } catch (SQLException e) {
            req.setAttribute("dbOk", false);
            req.setAttribute("dbMessage", Errors.db("DB에 연결하지", e));
        }

        req.setAttribute("javaVersion", System.getProperty("java.version"));
        req.setAttribute("serverInfo", getServletContext().getServerInfo());
        req.getRequestDispatcher("/WEB-INF/views/health.jsp").forward(req, resp);
    }
}
