package com.tour.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import com.google.gson.Gson;
import com.tour.api.TourApiException;
import com.tour.api.TourApiService;
import com.tour.dao.AttractionDAO;
import com.tour.dao.FavoriteDAO;
import com.tour.dao.ScheduleDAO;
import com.tour.dto.Attraction;
import com.tour.dto.Member;
import com.tour.util.ApiQuota;
import com.tour.util.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 관광지 상세: DB 정보 + (처음 볼 때 한 번만) 상세 API 호출 후 DB에 캐시 + 주변 관광지/음식점 추천
@WebServlet("/attraction/detail")
public class AttractionDetailController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final double NEARBY_KM = 5.0;   // 주변 추천 반경

    private final AttractionDAO attractionDAO = new AttractionDAO();
    private final FavoriteDAO favoriteDAO = new FavoriteDAO();
    private final ScheduleDAO scheduleDAO = new ScheduleDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String id = WebUtil.param(req, "id");
        try {
            Attraction a = attractionDAO.findById(id);
            if (a == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "관광지 정보를 찾을 수 없습니다.");
                return;
            }

            // 상세 API를 아직 한 번도 부르지 않았을 때만 호출 (detail_fetched_at 으로 판단)
            //  - 예전에는 "소개글이 비어 있으면" 호출해서, 원래 소개글이 없는 관광지는 볼 때마다 API를 다시 불렀음
            //  - detailCommon2(소개글, 홈페이지) + detailIntro2(이용시간, 휴무일, 주차 등)를 함께 받아 저장
            // (소개글 + 소개정보 = API 2번 → 서버 전체 호출 상한 안에서만. 넘으면 이번엔 건너뛰고 다음 방문 때 다시 시도)
            if (!a.isDetailFetched() && TourApiService.isKeyConfigured() && ApiQuota.tryAcquire(2)) {
                try {
                    TourApiService api = new TourApiService();
                    Attraction detail = api.detailCommon(id);
                    List<String[]> intro = api.detailIntro(id, a.getContentTypeId());
                    String overview = detail == null ? "" : detail.getOverview();
                    String homepage = detail == null ? "" : detail.getHomepage();
                    String introJson = new Gson().toJson(intro);
                    attractionDAO.updateDetail(id, overview, homepage, introJson);
                    a.setOverview(overview);
                    a.setHomepage(homepage);
                    a.setIntroJson(introJson);
                    a.setDetailFetched(true);
                } catch (TourApiException e) {
                    req.setAttribute("apiError", e.getMessage());   // 실패하면 기록하지 않으므로 다음 방문 때 다시 시도
                }
            }

            req.setAttribute("a", a);
            req.setAttribute("similarList", attractionDAO.similar(a, 4));
            if (a.isHasLocation()) {   // 좌표 기준 반경 안의 주변 관광지 / 음식점 (가까운 순)
                req.setAttribute("nearbyKm", (int) NEARBY_KM);
                req.setAttribute("nearSpots", attractionDAO.nearby(a.getMapy(), a.getMapx(), NEARBY_KM, id, false, 6));
                req.setAttribute("nearFoods", attractionDAO.nearby(a.getMapy(), a.getMapx(), NEARBY_KM, id, true, 6));
            }

            Member m = WebUtil.loginMember(req);
            if (m != null) {
                req.setAttribute("isFavorite", favoriteDAO.isFavorite(m.getId(), id));
                req.setAttribute("mySchedules", scheduleDAO.listByMember(m.getId()));
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
        WebUtil.forward(req, resp, "attraction/detail");
    }
}
