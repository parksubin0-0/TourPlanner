package com.tour.util;

import java.io.IOException;

import com.tour.dto.Member;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

// 컨트롤러(서블릿)에서 공통으로 쓰는 기능
public class WebUtil {
    private static final String VIEW_PREFIX = "/WEB-INF/views/";

    // JSP 화면으로 포워드 (예: forward(req, resp, "attraction/list") -> /WEB-INF/views/attraction/list.jsp)
    public static void forward(HttpServletRequest req, HttpServletResponse resp, String view)
            throws ServletException, IOException {
        req.getRequestDispatcher(VIEW_PREFIX + view + ".jsp").forward(req, resp);
    }

    public static Member loginMember(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (Member) session.getAttribute("loginMember");
    }

    public static int intParam(HttpServletRequest req, String name, int defaultValue) {
        String v = req.getParameter(name);
        if (v == null || v.isBlank()) return defaultValue;
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null ? "" : v.trim();
    }

    // 리다이렉트 후 한 번만 보여줄 알림 메시지 (type: success, danger, warning, info)
    public static void flash(HttpServletRequest req, String type, String message) {
        req.getSession().setAttribute("flashType", type);
        req.getSession().setAttribute("flashMsg", message);
    }
}
