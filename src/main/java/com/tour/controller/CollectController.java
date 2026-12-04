package com.tour.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.tour.api.ApiPage;
import com.tour.api.TourApiException;
import com.tour.api.TourApiService;
import com.tour.dao.AttractionDAO;
import com.tour.util.CodeUtil;
import com.tour.util.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 데이터 수집: TourAPI 호출 → JSON 파싱 → attraction 테이블에 저장
@WebServlet("/admin/collect")
public class CollectController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final int ROWS_PER_PAGE = 50;
    private static final int MAX_PAGES = 10;

    private final AttractionDAO attractionDAO = new AttractionDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            req.setAttribute("totalCount", attractionDAO.totalCount());
            req.setAttribute("areaStats", attractionDAO.countByArea());
        } catch (SQLException e) {
            req.setAttribute("dbError", e.getMessage());
        }
        req.setAttribute("keyConfigured", TourApiService.isKeyConfigured());
        WebUtil.forward(req, resp, "admin/collect");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String mode = WebUtil.param(req, "mode");           // area | keyword
        String keyword = WebUtil.param(req, "keyword");
        int area = WebUtil.intParam(req, "area", 0);
        int type = WebUtil.intParam(req, "type", 0);
        int pages = Math.min(MAX_PAGES, Math.max(1, WebUtil.intParam(req, "pages", 1)));
        String arrange = WebUtil.param(req, "arrange");   // 수집 정렬 (A/C/D/O/Q/R, 그 외는 C로 처리)
        if (!CodeUtil.ARRANGES.containsKey(arrange)) arrange = "C";

        if (!CodeUtil.TYPES.containsKey(type)) {   // 이 서비스가 다루는 유형(관광지·음식점·축제)만 수집
            WebUtil.flash(req, "warning", "관광 유형을 선택하세요. (관광지, 음식점, 축제/공연/행사)");
            resp.sendRedirect(req.getContextPath() + "/admin/collect");
            return;
        }
        if ("keyword".equals(mode) && keyword.isEmpty()) {
            WebUtil.flash(req, "warning", "키워드를 입력하세요.");
            resp.sendRedirect(req.getContextPath() + "/admin/collect");
            return;
        }

        TourApiService api = new TourApiService();
        int saved = 0;
        int apiTotal = 0;
        try {
            for (int p = 1; p <= pages; p++) {
                ApiPage result = "keyword".equals(mode)
                        ? api.searchKeyword(keyword, area, type, arrange, p, ROWS_PER_PAGE)
                        : api.areaBasedList(area, type, arrange, p, ROWS_PER_PAGE);
                apiTotal = result.getTotalCount();
                saved += attractionDAO.upsertAll(result.getItems());
                if (p * ROWS_PER_PAGE >= apiTotal) break;  // 마지막 페이지
            }
            String target = ("keyword".equals(mode) ? "키워드 '" + keyword + "'" : "")
                    + (area > 0 ? " " + CodeUtil.areaName(area) : " 전국")
                    + " " + CodeUtil.typeName(type)
                    + " · " + CodeUtil.ARRANGES.get(arrange);
            WebUtil.flash(req, "success", "[" + target.trim() + "] API 전체 " + apiTotal + "건 중 " + saved + "건을 저장(갱신)했습니다.");
        } catch (TourApiException e) {
            WebUtil.flash(req, "danger", "수집 실패: " + e.getMessage() + (saved > 0 ? " (그 전까지 " + saved + "건 저장됨)" : ""));
        } catch (SQLException e) {
            e.printStackTrace();
            WebUtil.flash(req, "danger", "DB 저장 실패: " + e.getMessage());
        }
        resp.sendRedirect(req.getContextPath() + "/admin/collect");
    }
}
