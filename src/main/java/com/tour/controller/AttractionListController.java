package com.tour.controller;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.tour.api.ApiPage;
import com.tour.api.TourApiException;
import com.tour.api.TourApiService;
import com.tour.dao.AttractionDAO;
import com.tour.dao.SigunguDAO;
import com.tour.util.ApiQuota;
import com.tour.util.CodeUtil;
import com.tour.util.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 관광지 목록: 검색(키워드) + 필터(지역, 시군구, 유형, 분류) + 정렬 + 페이징
@WebServlet("/attraction/list")
public class AttractionListController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final int PAGE_SIZE = 12;
    private static final int PAGE_BLOCK = 10;
    private static final long API_RETRY_MS = 60 * 60 * 1000L;
    private static final Map<String, Long> apiSearchedAt = new ConcurrentHashMap<>();

    private final AttractionDAO attractionDAO = new AttractionDAO();
    private final SigunguDAO sigunguDAO = new SigunguDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String keyword = WebUtil.param(req, "keyword");
        int area = WebUtil.intParam(req, "area", 0);
        int sigungu = area > 0 ? WebUtil.intParam(req, "sigungu", 0) : 0;
        int type = WebUtil.intParam(req, "type", 0);
        String cat = WebUtil.param(req, "cat");
        String sort = WebUtil.param(req, "sort");
        if (sort.isEmpty()) sort = keyword.isEmpty() ? "recent" : "relevance";   // 검색어가 있으면 기본은 정확도순
        int page = Math.max(1, WebUtil.intParam(req, "page", 1));

        try {
            if (area > 0) req.setAttribute("sigunguMap", loadSigungu(area));

            int total = attractionDAO.count(keyword, area, sigungu, type, cat);

            // DB 검색 결과가 한 페이지(12건)보다 적으면 TourAPI 키워드 검색으로 보충해 DB에 저장한 뒤 다시 조회
            //  (예: DB에 '광화문'이 들어간 음식점만 있고 관광지 '광화문'은 없던 경우)
            if (total < PAGE_SIZE && page == 1 && keyword.length() >= 2) {
                int before = total;
                if (fetchFromApi(req, keyword, area, type) > 0) {
                    total = attractionDAO.count(keyword, area, sigungu, type, cat);
                    if (total > before) req.setAttribute("apiFilled", total - before);   // 새로 늘어난 건수
                }
            }

            int totalPages = Math.max(1, (int) Math.ceil(total / (double) PAGE_SIZE));
            page = Math.min(page, totalPages);

            req.setAttribute("list", attractionDAO.search(keyword, area, sigungu, type, cat, sort, (page - 1) * PAGE_SIZE, PAGE_SIZE));
            req.setAttribute("total", total);
            req.setAttribute("page", page);
            req.setAttribute("totalPages", totalPages);
            int startPage = ((page - 1) / PAGE_BLOCK) * PAGE_BLOCK + 1;
            req.setAttribute("startPage", startPage);
            req.setAttribute("endPage", Math.min(startPage + PAGE_BLOCK - 1, totalPages));
        } catch (SQLException e) {
            throw new ServletException(e);
        }

        // 검색 조건을 화면에 다시 표시 + 페이지 링크에 유지
        req.setAttribute("keyword", keyword);
        req.setAttribute("area", area);
        req.setAttribute("sigungu", sigungu);
        req.setAttribute("type", type);
        req.setAttribute("cat", cat);
        req.setAttribute("sort", sort);
        req.setAttribute("queryBase", "keyword=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8)
                + "&area=" + area + "&sigungu=" + sigungu + "&type=" + type
                + "&cat=" + URLEncoder.encode(cat, StandardCharsets.UTF_8) + "&sort=" + sort);

        WebUtil.forward(req, resp, "attraction/list");
    }

    // searchKeyword2 API로 찾아 저장하고, API에서 받은(저장한) 건수를 돌려줌
    // 같은 조건은 1시간 안에 다시 호출하지 않음 (API에도 없는 검색어로 반복 호출하는 것 방지)
    private int fetchFromApi(HttpServletRequest req, String keyword, int area, int type) throws SQLException {
        if (!TourApiService.isKeyConfigured()) return 0;
        String key = keyword.toLowerCase() + "|" + area + "|" + type;
        Long last = apiSearchedAt.get(key);
        if (last != null && System.currentTimeMillis() - last < API_RETRY_MS) return 0;
        if (!ApiQuota.tryAcquire()) {   // 서버 전체 API 호출 상한 초과 → 저장된 데이터로만 검색
            req.setAttribute("apiError", "지금은 외부 검색 요청이 많아 저장된 데이터로만 보여 드려요. 잠시 후 다시 검색해 보세요.");
            return 0;
        }
        apiSearchedAt.put(key, System.currentTimeMillis());
        try {
            // 유형을 고르지 않았으면 API는 전체 유형을 주지만, 저장할 때(upsertAll) 관광지·음식점·축제만 남김
            int validType = CodeUtil.TYPES.containsKey(type) ? type : 0;
            ApiPage result = new TourApiService().searchKeyword(keyword, area, validType, 1, 50);
            return result.getItems().isEmpty() ? 0 : attractionDAO.upsertAll(result.getItems());
        } catch (TourApiException e) {
            apiSearchedAt.remove(key);   // 실패했으면 다음에 다시 시도할 수 있게
            req.setAttribute("apiError", e.getMessage());
            return 0;
        }
    }

    // 시군구 이름표: DB에 없으면 areaCode2 API로 한 번만 받아 저장
    private Map<Integer, String> loadSigungu(int area) throws SQLException {
        Map<Integer, String> map = sigunguDAO.listByArea(area);
        if (map.isEmpty() && TourApiService.isKeyConfigured() && ApiQuota.tryAcquire()) {
            try {
                map = new TourApiService().sigunguCodes(area);
                sigunguDAO.saveAll(area, map);
                map = sigunguDAO.listByArea(area);   // 이름순 정렬로 다시 읽기
            } catch (TourApiException e) {
                // 시군구 목록을 못 받아도 검색은 계속 가능
            }
        }
        return map;
    }
}
