package com.tour.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.tour.api.TourApiException;
import com.tour.api.TourApiService;
import com.tour.dao.AttractionDAO;
import com.tour.dao.ScheduleDAO;
import com.tour.dto.DayPlan;
import com.tour.dto.Member;
import com.tour.dto.Schedule;
import com.tour.dto.ScheduleItem;
import com.tour.util.ApiQuota;
import com.tour.util.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 여행 일정 관리 (요청 주소에 따라 기능 분기)
@WebServlet({"/schedule/list", "/schedule/detail", "/schedule/add", "/schedule/update", "/schedule/delete",
             "/schedule/item/add", "/schedule/item/update", "/schedule/item/delete", "/schedule/item/move"})
public class ScheduleController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final int MAX_DAYS = 30;

    // 축제 API 결과 캐시: 같은 지역·기간은 6시간 안에 다시 호출하지 않음 (key → 마지막 호출 시각)
    private static final long FESTIVAL_CACHE_MS = 6 * 60 * 60 * 1000L;
    private static final Map<String, Long> festivalFetchedAt = new ConcurrentHashMap<>();

    private final ScheduleDAO scheduleDAO = new ScheduleDAO();
    private final AttractionDAO attractionDAO = new AttractionDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Member m = WebUtil.loginMember(req);
        try {
            switch (req.getServletPath()) {
                case "/schedule/list" -> {
                    req.setAttribute("list", scheduleDAO.listByMember(m.getId()));
                    req.setAttribute("today", LocalDate.now());
                    WebUtil.forward(req, resp, "schedule/list");
                }
                case "/schedule/detail" -> showDetail(req, resp, m);
                default -> resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Member m = WebUtil.loginMember(req);
        try {
            switch (req.getServletPath()) {
                case "/schedule/add"         -> addSchedule(req, resp, m);
                case "/schedule/update"      -> updateSchedule(req, resp, m);
                case "/schedule/delete"      -> {
                    scheduleDAO.delete(WebUtil.intParam(req, "id", 0), m.getId());
                    WebUtil.flash(req, "success", "일정을 삭제했습니다.");
                    resp.sendRedirect(req.getContextPath() + "/schedule/list");
                }
                case "/schedule/item/add"    -> addItem(req, resp, m);
                case "/schedule/item/update" -> updateItem(req, resp, m);
                case "/schedule/item/delete" -> {
                    scheduleDAO.deleteItem(WebUtil.intParam(req, "itemId", 0), m.getId());
                    // 지운 방문지가 있던 날(N일차) 위치로 돌아감 (화면에서 day-N 을 넘겨줌)
                    redirectDetail(req, resp, WebUtil.intParam(req, "scheduleId", 0), WebUtil.param(req, "anchor"));
                }
                case "/schedule/item/move"   -> {
                    int itemId = WebUtil.intParam(req, "itemId", 0);
                    scheduleDAO.moveItem(itemId, m.getId(), "up".equals(req.getParameter("dir")));
                    // 옮긴 방문지 위치로 돌아가서 스크롤이 맨 위로 올라가지 않게
                    redirectDetail(req, resp, WebUtil.intParam(req, "scheduleId", 0), "item-" + itemId);
                }
                default -> resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    // 일정 상세: 날짜별(N일차) 방문지 + 이동 거리 + 지도 데이터 + 주변 추천 + 기간 내 축제
    private void showDetail(HttpServletRequest req, HttpServletResponse resp, Member m)
            throws SQLException, ServletException, IOException {
        Schedule s = scheduleDAO.findById(WebUtil.intParam(req, "id", 0), m.getId());
        if (s == null) {
            WebUtil.flash(req, "warning", "일정을 찾을 수 없습니다.");
            resp.sendRedirect(req.getContextPath() + "/schedule/list");
            return;
        }

        List<DayPlan> days = new ArrayList<>();
        int dayNo = 1;
        for (LocalDate d = s.getStartDate(); !d.isAfter(s.getEndDate()); d = d.plusDays(1)) {
            days.add(new DayPlan(dayNo++, d));
        }
        for (ScheduleItem it : scheduleDAO.listItems(s.getId())) {
            int idx = (int) (it.getVisitDate().toEpochDay() - s.getStartDate().toEpochDay());
            if (idx >= 0 && idx < days.size()) days.get(idx).getItems().add(it);
        }

        // 날짜별 이동 거리 계산 + 방문지들의 중심 좌표(추천을 가까운 순으로 하기 위함)
        double sumLat = 0, sumLng = 0, totalKm = 0;
        int located = 0;
        for (DayPlan day : days) {
            day.calculateRoute();
            totalKm += day.getTotalKm();
            for (ScheduleItem it : day.getItems()) {
                if (it.isHasLocation()) {
                    sumLat += it.getMapy();
                    sumLng += it.getMapx();
                    located++;
                }
            }
        }
        Double centerLat = located > 0 ? sumLat / located : null;
        Double centerLng = located > 0 ? sumLng / located : null;

        req.setAttribute("s", s);
        req.setAttribute("days", days);
        req.setAttribute("totalKm", String.format("%.1f", totalKm));
        req.setAttribute("recommendList", attractionDAO.recommendForSchedule(s.getId(), s.getAreaCode(), centerLat, centerLng, 6));
        req.setAttribute("recommendByDistance", centerLat != null);
        req.setAttribute("festivalList", loadFestivals(req, s));
        WebUtil.forward(req, resp, "schedule/detail");
    }

    // 일정 기간·지역에 열리는 축제: searchFestival2 API → DB 저장 → DB에서 기간이 겹치는 것만 조회
    private List<?> loadFestivals(HttpServletRequest req, Schedule s) throws SQLException {
        String key = s.getAreaCode() + ":" + s.getStartDate() + ":" + s.getEndDate();
        Long last = festivalFetchedAt.get(key);
        if (TourApiService.isKeyConfigured() && (last == null || System.currentTimeMillis() - last > FESTIVAL_CACHE_MS)
                && ApiQuota.tryAcquire()) {   // 서버 전체 API 호출 상한 안에서만 (넘으면 이미 저장된 축제만 보여 줌)
            try {
                attractionDAO.upsertAll(new TourApiService().searchFestival(s.getAreaCode(), s.getStartDate(), s.getEndDate(), 50));
                festivalFetchedAt.put(key, System.currentTimeMillis());
            } catch (TourApiException e) {
                req.setAttribute("festivalError", e.getMessage());
            }
        }
        return attractionDAO.festivalsBetween(s.getAreaCode(), s.getStartDate(), s.getEndDate(), 6);
    }

    private void addSchedule(HttpServletRequest req, HttpServletResponse resp, Member m) throws SQLException, IOException {
        Schedule s = readScheduleForm(req, resp, m, req.getContextPath() + "/schedule/list");
        if (s == null) return;
        scheduleDAO.insert(s);
        WebUtil.flash(req, "success", "'" + s.getTitle() + "' 일정을 만들었습니다.");
        resp.sendRedirect(req.getContextPath() + "/schedule/list");
    }

    // 일정 수정: 제목, 지역, 기간, 메모
    private void updateSchedule(HttpServletRequest req, HttpServletResponse resp, Member m) throws SQLException, IOException {
        int id = WebUtil.intParam(req, "id", 0);
        Schedule old = scheduleDAO.findById(id, m.getId());
        if (old == null) {
            WebUtil.flash(req, "warning", "일정을 찾을 수 없습니다.");
            resp.sendRedirect(req.getContextPath() + "/schedule/list");
            return;
        }
        String back = req.getContextPath() + "/schedule/detail?id=" + id;
        Schedule s = readScheduleForm(req, resp, m, back);
        if (s == null) return;
        s.setId(id);

        // 방문지는 "N일차"를 유지한 채 시작일 변경만큼 함께 이동 → 새 기간이 짧아져 넘치는 방문지가 있으면 막음
        long shift = ChronoUnit.DAYS.between(old.getStartDate(), s.getStartDate());
        int lastIdx = scheduleDAO.lastItemDayIndex(id);
        if (lastIdx >= s.getDays()) {
            WebUtil.flash(req, "danger", "기간을 " + s.getDays() + "일로 줄이면 " + (lastIdx + 1)
                    + "일차 방문지가 기간 밖으로 나갑니다. 해당 방문지를 먼저 다른 날로 옮기거나 삭제하세요.");
            resp.sendRedirect(back);
            return;
        }
        scheduleDAO.update(s, shift);
        WebUtil.flash(req, "success", "일정을 수정했습니다." + (shift != 0 ? " (방문지도 날짜에 맞춰 함께 옮겼습니다)" : ""));
        resp.sendRedirect(back);
    }

    // 일정 등록/수정 폼 공통 검사. 문제가 있으면 메시지를 남기고 errorUrl 로 보낸 뒤 null 반환
    private Schedule readScheduleForm(HttpServletRequest req, HttpServletResponse resp, Member m, String errorUrl)
            throws IOException {
        String title = WebUtil.param(req, "title");
        LocalDate start, end;
        try {
            start = LocalDate.parse(WebUtil.param(req, "startDate"));
            end = LocalDate.parse(WebUtil.param(req, "endDate"));
        } catch (DateTimeParseException e) {
            WebUtil.flash(req, "danger", "날짜를 올바르게 입력하세요.");
            resp.sendRedirect(errorUrl);
            return null;
        }

        String error = null;
        if (title.isEmpty()) error = "일정 제목을 입력하세요.";
        else if (end.isBefore(start)) error = "종료일이 시작일보다 빠를 수 없습니다.";
        else if (end.toEpochDay() - start.toEpochDay() + 1 > MAX_DAYS) error = "일정은 최대 " + MAX_DAYS + "일까지 만들 수 있습니다.";
        if (error != null) {
            WebUtil.flash(req, "danger", error);
            resp.sendRedirect(errorUrl);
            return null;
        }

        Schedule s = new Schedule();
        s.setMemberId(m.getId());
        s.setTitle(title);
        s.setAreaCode(WebUtil.intParam(req, "area", 0));
        s.setStartDate(start);
        s.setEndDate(end);
        s.setMemo(WebUtil.param(req, "memo"));
        return s;
    }

    // 일정에 방문지 추가 (관광지 상세 화면 또는 일정 상세의 추천 목록에서 호출)
    private void addItem(HttpServletRequest req, HttpServletResponse resp, Member m) throws SQLException, IOException {
        int scheduleId = WebUtil.intParam(req, "scheduleId", 0);
        String contentId = WebUtil.param(req, "contentId");
        String returnTo = WebUtil.param(req, "returnTo");

        Schedule s = scheduleDAO.findById(scheduleId, m.getId());
        if (s == null || attractionDAO.findById(contentId) == null) {
            WebUtil.flash(req, "danger", "일정 또는 관광지를 찾을 수 없습니다.");
            resp.sendRedirect(req.getContextPath() + "/schedule/list");
            return;
        }

        LocalDate visit = parseDate(WebUtil.param(req, "visitDate"));
        if (visit == null || !s.contains(visit)) {
            WebUtil.flash(req, "danger", "방문일은 일정 기간(" + s.getStartDate() + " ~ " + s.getEndDate() + ") 안이어야 합니다.");
        } else if (scheduleDAO.existsItem(scheduleId, contentId, visit)) {
            // 같은 일정 · 같은 날 · 같은 관광지는 중복으로 넣지 않음
            WebUtil.flash(req, "warning", dayLabel(s, visit) + "에 이미 들어 있는 방문지입니다.");
        } else {
            ScheduleItem item = new ScheduleItem();
            item.setScheduleId(scheduleId);
            item.setContentId(contentId);
            item.setVisitDate(visit);
            item.setMemo(WebUtil.param(req, "memo"));
            try {
                scheduleDAO.addItem(item);
                // 다른 날에 이미 있으면 "재방문"으로 추가되었음을 알려 줌
                List<LocalDate> others = scheduleDAO.otherVisitDates(scheduleId, contentId, visit);
                String msg = "'" + s.getTitle() + "' 일정 " + dayLabel(s, visit) + "에 추가했습니다.";
                if (!others.isEmpty()) msg += " (" + dayLabel(s, others.get(0)) + "에도 있는 곳이라 재방문으로 추가했어요)";
                WebUtil.flash(req, "success", msg);
            } catch (SQLIntegrityConstraintViolationException e) {   // 동시에 두 번 눌린 경우 등 (DB UNIQUE 제약)
                WebUtil.flash(req, "warning", dayLabel(s, visit) + "에 이미 들어 있는 방문지입니다.");
            }
        }

        if ("attraction".equals(returnTo)) {
            resp.sendRedirect(req.getContextPath() + "/attraction/detail?id=" + contentId);
        } else {
            // 추가한 날(N일차) 위치로 이동
            redirectDetail(req, resp, scheduleId, visit != null && s.contains(visit) ? dayAnchor(s, visit) : "");
        }
    }

    // 방문지 수정: 방문 날짜 변경(예: 1일차 → 2일차) + 메모 변경
    private void updateItem(HttpServletRequest req, HttpServletResponse resp, Member m) throws SQLException, IOException {
        ScheduleItem it = scheduleDAO.findItem(WebUtil.intParam(req, "itemId", 0), m.getId());
        if (it == null) {
            WebUtil.flash(req, "warning", "방문지를 찾을 수 없습니다.");
            resp.sendRedirect(req.getContextPath() + "/schedule/list");
            return;
        }
        Schedule s = scheduleDAO.findById(it.getScheduleId(), m.getId());
        LocalDate newDate = parseDate(WebUtil.param(req, "visitDate"));
        String memo = WebUtil.param(req, "memo");
        if (memo.length() > 255) memo = memo.substring(0, 255);

        if (newDate == null || !s.contains(newDate)) {
            WebUtil.flash(req, "danger", "방문일은 일정 기간(" + s.getStartDate() + " ~ " + s.getEndDate() + ") 안이어야 합니다.");
        } else if (!newDate.equals(it.getVisitDate()) && scheduleDAO.existsItem(s.getId(), it.getContentId(), newDate)) {
            WebUtil.flash(req, "warning", dayLabel(s, newDate) + "에 이미 같은 방문지가 있어서 옮길 수 없습니다.");
        } else {
            scheduleDAO.updateItem(it, newDate, memo);
            WebUtil.flash(req, "success", newDate.equals(it.getVisitDate())
                    ? "방문지 메모를 수정했습니다."
                    : dayLabel(s, it.getVisitDate()) + " → " + dayLabel(s, newDate) + "(으)로 옮겼습니다.");
        }
        redirectDetail(req, resp, s.getId(), "item-" + it.getId());   // 수정한 방문지 위치로 (다른 날로 옮겼으면 옮겨 간 자리)
    }

    private static LocalDate parseDate(String v) {
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // 2026-12-05 → "2일차"
    private static String dayLabel(Schedule s, LocalDate d) {
        return (ChronoUnit.DAYS.between(s.getStartDate(), d) + 1) + "일차";
    }

    // 2026-12-05 → "day-2" (일정 상세 화면의 N일차 카드 id)
    private static String dayAnchor(Schedule s, LocalDate d) {
        return "day-" + (ChronoUnit.DAYS.between(s.getStartDate(), d) + 1);
    }

    // 일정 상세로 돌아가되, anchor(#item-12, #day-2)가 있으면 그 위치로 스크롤
    // anchor 는 정해진 모양(day-숫자 / item-숫자)만 허용
    private void redirectDetail(HttpServletRequest req, HttpServletResponse resp, int scheduleId, String anchor) throws IOException {
        String hash = anchor != null && anchor.matches("(day|item)-\\d{1,9}") ? "#" + anchor : "";
        resp.sendRedirect(req.getContextPath() + "/schedule/detail?id=" + scheduleId + hash);
    }
}
