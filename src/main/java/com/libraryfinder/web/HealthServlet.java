package com.libraryfinder.web;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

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
 * 운영자용 서비스 상태 화면: 필수 설정, DB 연결, 테이블, 지역 코드, 오늘 정보나루 호출 수.
 * 메뉴에는 없지만 공개 주소에서도 열리므로 서버·Java·DB 버전, 비밀값, 내부 주소는 내보내지 않는다.
 * 설정은 빠졌을 때만 그 이름을 알린다. 하나라도 문제가 있으면 503으로 응답한다.
 */
@WebServlet("/health")
public class HealthServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    static final List<String> TABLES =
            List.of("book", "wish_item", "library", "holding_fetch", "holding", "loan_check", "region", "api_usage");
    static final int PROVINCES = 17;
    static final int DISTRICTS = 264;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        List<String> missingEnv = AppConfig.missingRequired();
        req.setAttribute("missingEnv", missingEnv);
        req.setAttribute("requiredCount", AppConfig.REQUIRED.size());
        req.setAttribute("baseUrlCustom", AppConfig.isSet(AppConfig.BASE_URL));
        req.setAttribute("apiCap", AppConfig.dailyCap());
        req.setAttribute("tableCount", TABLES.size());
        req.setAttribute("expectedProvinces", PROVINCES);
        req.setAttribute("expectedDistricts", DISTRICTS);

        boolean ok = missingEnv.isEmpty();
        try (Connection c = Db.open()) {
            req.setAttribute("dbOk", true);
            List<String> found = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE()");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    found.add(rs.getString(1).toLowerCase());
                }
            }
            List<String> missingTables = TABLES.stream().filter(t -> !found.contains(t)).toList();
            req.setAttribute("missingTables", missingTables);
            ok &= missingTables.isEmpty();

            if (found.contains("region")) {
                // 지역 코드표: 광역 17 + 세부지역 264 (sql/02_region_seed.sql)
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT COALESCE(SUM(parent_code IS NULL), 0), COALESCE(SUM(parent_code IS NOT NULL), 0) FROM region");
                     ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    int provinces = rs.getInt(1);
                    int districts = rs.getInt(2);
                    req.setAttribute("regionProvinces", provinces);
                    req.setAttribute("regionDistricts", districts);
                    ok &= provinces == PROVINCES && districts == DISTRICTS;
                }
            }
            // 공개 배포용 변경(03_multi_visitor.sql)이 적용됐는지: wish_item에 owner_id 칸이 있어야 한다
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
                            + "AND TABLE_NAME = 'wish_item' AND COLUMN_NAME = 'owner_id'");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                boolean needsMigration = found.contains("wish_item") && rs.getInt(1) == 0;
                req.setAttribute("needsVisitorMigration", needsMigration);
                ok &= !needsMigration;
            }
            if (found.contains("api_usage")) {
                req.setAttribute("apiUsedToday", new ApiUsageDao().used(Times.now().toLocalDate()));
            }
        } catch (MissingConfigException e) {
            ok = false;
            req.setAttribute("dbOk", false);
            req.setAttribute("dbMessage", e.getMessage());
        } catch (SQLException e) {
            ok = false;
            req.setAttribute("dbOk", false);
            req.setAttribute("dbMessage", Errors.db("DB에 연결하지", e));
        }

        req.setAttribute("allOk", ok);
        if (!ok) {
            resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        }
        req.getRequestDispatcher("/WEB-INF/views/health.jsp").forward(req, resp);
    }
}
