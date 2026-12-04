package com.tour.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import com.tour.dao.AttractionDAO;
import com.tour.dto.CountStat;
import com.tour.util.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 수집 데이터 분석: 지역별/유형별 분포, 사진 보유율, 인기 관광지
@WebServlet("/stats")
public class StatsController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final AttractionDAO attractionDAO = new AttractionDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            req.setAttribute("totalCount", attractionDAO.totalCount());
            req.setAttribute("areaStats", withPercent(attractionDAO.countByArea()));
            req.setAttribute("typeStats", withPercent(attractionDAO.countByType()));
            req.setAttribute("imageStats", attractionDAO.imageRateByArea());
            req.setAttribute("popularList", attractionDAO.popular(10));
        } catch (SQLException e) {
            throw new ServletException(e);
        }
        WebUtil.forward(req, resp, "stats");
    }

    // 막대그래프 길이 = 최댓값 대비 비율(%)
    private List<CountStat> withPercent(List<CountStat> list) {
        int max = list.stream().mapToInt(CountStat::getCount).max().orElse(1);
        for (CountStat s : list) {
            s.setPercent((int) Math.round(s.getCount() * 100.0 / max));
        }
        return list;
    }
}
