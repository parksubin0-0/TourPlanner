package com.tour.controller;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.tour.dao.AttractionDAO;
import com.tour.util.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 관리자 데이터 관리: 수집한 관광지를 조건으로 찾아(사진 없는 것만 보기 등) 골라서 삭제
// /admin/* 이므로 LoginFilter 가 관리자만 통과시킴
@WebServlet({"/admin/attractions", "/admin/attractions/delete"})
public class AdminAttractionController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final int PAGE_SIZE = 20;
    private static final int MAX_DELETE = 100;   // 한 번에 지울 수 있는 최대 개수

    private final AttractionDAO attractionDAO = new AttractionDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String keyword = WebUtil.param(req, "keyword");
        int area = WebUtil.intParam(req, "area", 0);
        int type = WebUtil.intParam(req, "type", 0);
        boolean noImage = "1".equals(req.getParameter("noImage"));
        int page = Math.max(1, WebUtil.intParam(req, "page", 1));

        try {
            int total = attractionDAO.countForAdmin(keyword, area, type, noImage);
            int totalPages = Math.max(1, (int) Math.ceil(total / (double) PAGE_SIZE));
            page = Math.min(page, totalPages);
            req.setAttribute("list", attractionDAO.searchForAdmin(keyword, area, type, noImage, (page - 1) * PAGE_SIZE, PAGE_SIZE));
            req.setAttribute("total", total);
            req.setAttribute("page", page);
            req.setAttribute("totalPages", totalPages);
        } catch (SQLException e) {
            throw new ServletException(e);
        }
        req.setAttribute("keyword", keyword);
        req.setAttribute("area", area);
        req.setAttribute("type", type);
        req.setAttribute("noImage", noImage);
        req.setAttribute("queryBase", filterQuery(keyword, area, type, noImage));
        WebUtil.forward(req, resp, "admin/attractions");
    }

    // 선택 삭제
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String[] picked = req.getParameterValues("ids");
        Set<String> ids = new LinkedHashSet<>();
        if (picked != null) {
            for (String id : picked) {
                if (id != null && id.matches("\\d{1,20}")) ids.add(id);   // contentid 는 숫자만
            }
        }

        if (ids.isEmpty()) {
            WebUtil.flash(req, "warning", "삭제할 관광지를 선택하세요.");
        } else if (ids.size() > MAX_DELETE) {
            WebUtil.flash(req, "warning", "한 번에 최대 " + MAX_DELETE + "개까지 삭제할 수 있습니다.");
        } else {
            try {
                int deleted = attractionDAO.deleteByIds(new ArrayList<>(ids));
                WebUtil.flash(req, "success", deleted + "곳을 삭제했습니다.");
            } catch (SQLException e) {
                throw new ServletException(e);
            }
        }

        // 보고 있던 검색 조건 · 페이지로 돌아감 (주소는 서버에서 다시 만들어 외부 이동 방지)
        String q = filterQuery(WebUtil.param(req, "keyword"), WebUtil.intParam(req, "area", 0),
                WebUtil.intParam(req, "type", 0), "1".equals(req.getParameter("noImage")));
        resp.sendRedirect(req.getContextPath() + "/admin/attractions?" + q + "&page=" + WebUtil.intParam(req, "page", 1));
    }

    private static String filterQuery(String keyword, int area, int type, boolean noImage) {
        return "keyword=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8)
             + "&area=" + area + "&type=" + type + (noImage ? "&noImage=1" : "");
    }
}
