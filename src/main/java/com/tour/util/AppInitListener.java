package com.tour.util;

import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

// 애플리케이션 시작/종료 시 처리
@WebListener
public class AppInitListener implements ServletContextListener {

    // 시작: 모든 JSP에서 쓰는 코드표를 application 영역에 등록
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        ctx.setAttribute("areaMap", CodeUtil.AREAS);
        ctx.setAttribute("typeMap", CodeUtil.TYPES);
        ctx.setAttribute("catMap", CodeUtil.CATS);
        ctx.setAttribute("arrangeMap", CodeUtil.ARRANGES);
    }

    // 종료(서버 중지 · 코드 수정 후 자동 재시작): MySQL 드라이버가 만든 정리 스레드를 멈추고 드라이버 등록을 해제
    // → 재시작할 때 "이 웹 애플리케이션 인스턴스는 이미 중지되었습니다" 메시지와 메모리 누수 경고가 생기지 않게 함
    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        AbandonedConnectionCleanupThread.checkedShutdown();

        ClassLoader appLoader = Thread.currentThread().getContextClassLoader();
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver d = drivers.nextElement();
            if (d.getClass().getClassLoader() == appLoader) {   // 이 앱이 등록한 드라이버만 해제
                try {
                    DriverManager.deregisterDriver(d);
                } catch (SQLException e) {
                    sce.getServletContext().log("JDBC 드라이버 해제 실패: " + d, e);
                }
            }
        }
    }
}
