package com.tour.filter;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.tour.dto.Member;
import com.tour.util.WebUtil;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 로그인이 필요한 기능(즐겨찾기, 일정)은 로그인 페이지로 보내고,
// 관리자 기능(/admin/*: 데이터 수집)은 ADMIN 권한이 있는 회원만 통과시킴
@WebFilter({"/favorite/*", "/schedule/*", "/admin/*"})
public class LoginFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        Member login = WebUtil.loginMember(req);
        if (login != null) {
            if (req.getServletPath().startsWith("/admin") && !login.isAdmin()) {
                WebUtil.flash(req, "danger", "관리자만 이용할 수 있는 메뉴입니다.");
                resp.sendRedirect(req.getContextPath() + "/home");
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        // GET 요청이면 로그인 후 원래 페이지로 돌아오도록 주소를 넘김
        String back = req.getContextPath() + "/home";
        if ("GET".equals(req.getMethod())) {
            back = req.getRequestURI() + (req.getQueryString() != null ? "?" + req.getQueryString() : "");
        }
        WebUtil.flash(req, "warning", "로그인이 필요한 기능입니다.");
        resp.sendRedirect(req.getContextPath() + "/member/login?redirect="
                + URLEncoder.encode(back, StandardCharsets.UTF_8));
    }
}
