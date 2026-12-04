package com.libraryfinder.config;

import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * 앱 시작: 요청·응답 문자 인코딩을 UTF-8로 정하고, 빠진 환경변수의 "이름"만 경고한다 (값은 절대 출력하지 않음).
 * 앱 종료: 이 앱이 등록한 JDBC 드라이버를 해제한다 (재배포 때 메모리 누수 경고 방지).
 */
@WebListener
public class StartupListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(StartupListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        // 한글 폼 입력과 출력이 깨지지 않게 한다. web.xml에 적으면 Eclipse가 읽지 못해 오류 창을 띄운다.
        ServletContext app = event.getServletContext();
        app.setRequestCharacterEncoding("UTF-8");
        app.setResponseCharacterEncoding("UTF-8");

        List<String> missing = AppConfig.missingRequired();
        if (missing.isEmpty()) {
            LOG.info("필수 환경변수 확인 완료: " + AppConfig.REQUIRED);
        } else {
            LOG.warning("설정되지 않은 환경변수: " + missing + " — 관련 기능은 오류 메시지를 보여 줍니다.");
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        ClassLoader appLoader = Thread.currentThread().getContextClassLoader();
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            if (driver.getClass().getClassLoader() == appLoader) {
                try {
                    DriverManager.deregisterDriver(driver);
                } catch (SQLException e) {
                    LOG.log(Level.WARNING, "JDBC 드라이버 해제 실패", e);
                }
            }
        }
        AbandonedConnectionCleanupThread.checkedShutdown();
    }
}
