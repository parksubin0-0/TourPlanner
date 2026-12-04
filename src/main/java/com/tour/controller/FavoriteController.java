package com.tour.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.tour.dao.FavoriteDAO;
import com.tour.dto.Member;
import com.tour.util.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 즐겨찾기 목록(GET /favorite/list), 즐겨찾기 추가/해제(POST /favorite/toggle)
@WebServlet({"/favorite/list", "/favorite/toggle"})
public class FavoriteController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final FavoriteDAO favoriteDAO = new FavoriteDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Member m = WebUtil.loginMember(req);
        int area = WebUtil.intParam(req, "area", 0);
        try {
            req.setAttribute("list", favoriteDAO.listByMember(m.getId(), area));
        } catch (SQLException e) {
            throw new ServletException(e);
        }
        req.setAttribute("area", area);
        WebUtil.forward(req, resp, "favorite/list");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Member m = WebUtil.loginMember(req);
        String contentId = WebUtil.param(req, "contentId");
        try {
            boolean added = favoriteDAO.toggle(m.getId(), contentId);
            WebUtil.flash(req, "success", added ? "즐겨찾기에 추가했습니다." : "즐겨찾기에서 해제했습니다.");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
        // 요청한 화면으로 돌아감
        String returnTo = WebUtil.param(req, "returnTo");
        if ("list".equals(returnTo)) {
            // 즐겨찾기 목록에서 해제한 경우, 보고 있던 지역 필터를 그대로 유지
            int area = WebUtil.intParam(req, "area", 0);
            // 해제한 카드 옆 카드 위치(#fav-숫자)로 돌아가 스크롤이 맨 위로 올라가지 않게 (정해진 모양만 허용)
            String anchor = WebUtil.param(req, "anchor");
            String hash = anchor.matches("fav-\\d{1,20}") ? "#" + anchor : "";
            resp.sendRedirect(req.getContextPath() + "/favorite/list" + (area > 0 ? "?area=" + area : "") + hash);
        } else {
            resp.sendRedirect(req.getContextPath() + "/attraction/detail?id=" + contentId);
        }
    }
}
