package com.tour.controller;

import java.io.IOException;

import com.tour.dao.AttractionDAO;
import com.tour.util.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 메인 화면: 수집 현황 + 인기 관광지
@WebServlet("/home")
public class HomeController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final AttractionDAO attractionDAO = new AttractionDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            req.setAttribute("totalCount", attractionDAO.totalCount());
            req.setAttribute("areaStats", attractionDAO.countByArea());
            req.setAttribute("popularList", attractionDAO.popular(8));
        } catch (Exception e) {
            e.printStackTrace();
            req.setAttribute("dbError", "데이터베이스에 연결할 수 없습니다. (" + e.getMessage() + ")");
        }
        WebUtil.forward(req, resp, "home");
    }
}
