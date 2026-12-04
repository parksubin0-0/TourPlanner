package com.tour.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.tour.dto.Schedule;
import com.tour.dto.ScheduleItem;
import com.tour.util.DBUtil;

public class ScheduleDAO {

    // ======================= 일정 =======================
    public void insert(Schedule s) throws SQLException {
        String sql = "INSERT INTO schedule (member_id, title, area_code, start_date, end_date, memo) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, s.getMemberId());
            pstmt.setString(2, s.getTitle());
            pstmt.setInt(3, s.getAreaCode());
            pstmt.setDate(4, Date.valueOf(s.getStartDate()));
            pstmt.setDate(5, Date.valueOf(s.getEndDate()));
            pstmt.setString(6, s.getMemo());
            pstmt.executeUpdate();
        }
    }

    // 방문지 수: 행마다 서브쿼리를 돌리지 않고, 한 번 집계한 결과를 JOIN
    private static final String SELECT_SCHEDULE =
            "SELECT s.*, COALESCE(ic.item_count, 0) AS item_count FROM schedule s "
          + "LEFT JOIN (SELECT schedule_id, COUNT(*) AS item_count FROM schedule_item GROUP BY schedule_id) ic "
          + "ON ic.schedule_id = s.id ";

    // 내 일정 목록 (방문지 수 포함, 출발일 순)
    public List<Schedule> listByMember(int memberId) throws SQLException {
        String sql = SELECT_SCHEDULE + "WHERE s.member_id = ? ORDER BY s.start_date DESC";
        List<Schedule> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, memberId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) list.add(mapSchedule(rs));
            }
        }
        return list;
    }

    // 본인 일정만 조회 (다른 사람 일정이면 null)
    public Schedule findById(int id, int memberId) throws SQLException {
        String sql = SELECT_SCHEDULE + "WHERE s.id = ? AND s.member_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.setInt(2, memberId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? mapSchedule(rs) : null;
            }
        }
    }

    public void delete(int id, int memberId) throws SQLException {
        String sql = "DELETE FROM schedule WHERE id = ? AND member_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.setInt(2, memberId);
            pstmt.executeUpdate();
        }
    }

    // 일정 수정 (제목/지역/기간/메모)
    // 시작일이 바뀌면 방문지도 같은 일수만큼 함께 옮겨서 "N일차" 구성을 그대로 유지
    public void update(Schedule s, long shiftDays) throws SQLException {
        String updSchedule = "UPDATE schedule SET title = ?, area_code = ?, start_date = ?, end_date = ?, memo = ? "
                           + "WHERE id = ? AND member_id = ?";
        // 같은 날 중복 금지(UNIQUE) 제약에 걸리지 않도록 이동 방향의 끝쪽부터 옮김
        String shiftItems = "UPDATE schedule_item SET visit_date = DATE_ADD(visit_date, INTERVAL ? DAY) "
                          + "WHERE schedule_id = ? ORDER BY visit_date " + (shiftDays > 0 ? "DESC" : "ASC");
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement p = conn.prepareStatement(updSchedule)) {
                    p.setString(1, s.getTitle());
                    p.setInt(2, s.getAreaCode());
                    p.setDate(3, Date.valueOf(s.getStartDate()));
                    p.setDate(4, Date.valueOf(s.getEndDate()));
                    p.setString(5, s.getMemo());
                    p.setInt(6, s.getId());
                    p.setInt(7, s.getMemberId());
                    p.executeUpdate();
                }
                if (shiftDays != 0) {
                    try (PreparedStatement p = conn.prepareStatement(shiftItems)) {
                        p.setLong(1, shiftDays);
                        p.setInt(2, s.getId());
                        p.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // 방문지가 들어 있는 가장 마지막 날이 출발일로부터 며칠째인지 (0 = 1일차, 방문지 없으면 -1)
    public int lastItemDayIndex(int scheduleId) throws SQLException {
        String sql = "SELECT MAX(DATEDIFF(i.visit_date, s.start_date)) FROM schedule_item i "
                   + "JOIN schedule s ON i.schedule_id = s.id WHERE s.id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, scheduleId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    int v = rs.getInt(1);
                    return rs.wasNull() ? -1 : v;
                }
                return -1;
            }
        }
    }

    private Schedule mapSchedule(ResultSet rs) throws SQLException {
        Schedule s = new Schedule();
        s.setId(rs.getInt("id"));
        s.setMemberId(rs.getInt("member_id"));
        s.setTitle(rs.getString("title"));
        s.setAreaCode(rs.getInt("area_code"));
        s.setStartDate(rs.getDate("start_date").toLocalDate());
        s.setEndDate(rs.getDate("end_date").toLocalDate());
        s.setMemo(rs.getString("memo"));
        s.setItemCount(rs.getInt("item_count"));
        return s;
    }

    // ======================= 일정 방문지 =======================
    // 같은 날짜의 마지막 순서 다음 번호로 추가
    public void addItem(ScheduleItem item) throws SQLException {
        String sql = "INSERT INTO schedule_item (schedule_id, content_id, visit_date, visit_order, memo) "
                   + "SELECT ?, ?, ?, COALESCE(MAX(visit_order), 0) + 1, ? "
                   + "FROM schedule_item WHERE schedule_id = ? AND visit_date = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, item.getScheduleId());
            pstmt.setString(2, item.getContentId());
            pstmt.setDate(3, Date.valueOf(item.getVisitDate()));
            pstmt.setString(4, item.getMemo());
            pstmt.setInt(5, item.getScheduleId());
            pstmt.setDate(6, Date.valueOf(item.getVisitDate()));
            pstmt.executeUpdate();
        }
    }

    // 같은 일정 · 같은 날에 이미 들어 있는 관광지인지
    public boolean existsItem(int scheduleId, String contentId, LocalDate date) throws SQLException {
        String sql = "SELECT 1 FROM schedule_item WHERE schedule_id = ? AND content_id = ? AND visit_date = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, scheduleId);
            pstmt.setString(2, contentId);
            pstmt.setDate(3, Date.valueOf(date));
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    // 같은 일정의 다른 날에도 들어 있는지 (재방문 안내용)
    public List<LocalDate> otherVisitDates(int scheduleId, String contentId, LocalDate except) throws SQLException {
        String sql = "SELECT visit_date FROM schedule_item WHERE schedule_id = ? AND content_id = ? AND visit_date <> ? "
                   + "ORDER BY visit_date";
        List<LocalDate> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, scheduleId);
            pstmt.setString(2, contentId);
            pstmt.setDate(3, Date.valueOf(except));
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) list.add(rs.getDate(1).toLocalDate());
            }
        }
        return list;
    }

    // 본인 일정에 속한 방문지 1건 조회 (다른 사람 것이면 null)
    public ScheduleItem findItem(int itemId, int memberId) throws SQLException {
        String sql = "SELECT i.* FROM schedule_item i JOIN schedule s ON i.schedule_id = s.id "
                   + "WHERE i.id = ? AND s.member_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, itemId);
            pstmt.setInt(2, memberId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) return null;
                ScheduleItem it = new ScheduleItem();
                it.setId(rs.getInt("id"));
                it.setScheduleId(rs.getInt("schedule_id"));
                it.setContentId(rs.getString("content_id"));
                it.setVisitDate(rs.getDate("visit_date").toLocalDate());
                it.setVisitOrder(rs.getInt("visit_order"));
                it.setMemo(rs.getString("memo"));
                return it;
            }
        }
    }

    // 방문지 수정: 메모 변경 + 방문 날짜 변경(다른 날로 옮기면 그날의 맨 마지막 순서로 들어감)
    public void updateItem(ScheduleItem it, LocalDate newDate, String memo) throws SQLException {
        boolean moveDay = !newDate.equals(it.getVisitDate());
        String sql = moveDay
                ? "UPDATE schedule_item SET memo = ?, visit_date = ?, visit_order = "
                  + "(SELECT next_order FROM (SELECT COALESCE(MAX(visit_order), 0) + 1 AS next_order "
                  + "FROM schedule_item WHERE schedule_id = ? AND visit_date = ?) t) WHERE id = ?"
                : "UPDATE schedule_item SET memo = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, memo);
            if (moveDay) {
                pstmt.setDate(2, Date.valueOf(newDate));
                pstmt.setInt(3, it.getScheduleId());
                pstmt.setDate(4, Date.valueOf(newDate));
                pstmt.setInt(5, it.getId());
            } else {
                pstmt.setInt(2, it.getId());
            }
            pstmt.executeUpdate();
        }
    }

    // 본인 일정에 속한 방문지만 삭제 가능
    public void deleteItem(int itemId, int memberId) throws SQLException {
        String sql = "DELETE i FROM schedule_item i JOIN schedule s ON i.schedule_id = s.id "
                   + "WHERE i.id = ? AND s.member_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, itemId);
            pstmt.setInt(2, memberId);
            pstmt.executeUpdate();
        }
    }

    // 방문 순서 위/아래 이동: 같은 날짜에서 바로 옆 항목과 visit_order 를 맞바꿈
    public void moveItem(int itemId, int memberId, boolean up) throws SQLException {
        String findSql = "SELECT i.schedule_id, i.visit_date, i.visit_order FROM schedule_item i "
                       + "JOIN schedule s ON i.schedule_id = s.id WHERE i.id = ? AND s.member_id = ?";
        String neighborSql = "SELECT id, visit_order FROM schedule_item WHERE schedule_id = ? AND visit_date = ? AND "
                       + (up ? "visit_order < ? ORDER BY visit_order DESC" : "visit_order > ? ORDER BY visit_order ASC")
                       + " LIMIT 1";
        String updateSql = "UPDATE schedule_item SET visit_order = ? WHERE id = ?";

        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int scheduleId, order;
                Date date;
                try (PreparedStatement p = conn.prepareStatement(findSql)) {
                    p.setInt(1, itemId);
                    p.setInt(2, memberId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) return;
                        scheduleId = rs.getInt(1);
                        date = rs.getDate(2);
                        order = rs.getInt(3);
                    }
                }
                int neighborId, neighborOrder;
                try (PreparedStatement p = conn.prepareStatement(neighborSql)) {
                    p.setInt(1, scheduleId);
                    p.setDate(2, date);
                    p.setInt(3, order);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) return;  // 이미 맨 위/맨 아래
                        neighborId = rs.getInt(1);
                        neighborOrder = rs.getInt(2);
                    }
                }
                try (PreparedStatement p = conn.prepareStatement(updateSql)) {
                    p.setInt(1, neighborOrder); p.setInt(2, itemId);     p.addBatch();
                    p.setInt(1, order);         p.setInt(2, neighborId); p.addBatch();
                    p.executeBatch();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public List<ScheduleItem> listItems(int scheduleId) throws SQLException {
        String sql = "SELECT i.*, a.title, a.addr1, a.first_image, a.content_type_id, a.mapx, a.mapy "
                   + "FROM schedule_item i JOIN attraction a ON i.content_id = a.content_id "
                   + "WHERE i.schedule_id = ? ORDER BY i.visit_date, i.visit_order";
        List<ScheduleItem> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, scheduleId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    ScheduleItem it = new ScheduleItem();
                    it.setId(rs.getInt("id"));
                    it.setScheduleId(rs.getInt("schedule_id"));
                    it.setContentId(rs.getString("content_id"));
                    it.setVisitDate(rs.getDate("visit_date").toLocalDate());
                    it.setVisitOrder(rs.getInt("visit_order"));
                    it.setMemo(rs.getString("memo"));
                    it.setTitle(rs.getString("title"));
                    it.setAddr1(rs.getString("addr1"));
                    it.setFirstImage(rs.getString("first_image"));
                    it.setContentTypeId(rs.getInt("content_type_id"));
                    it.setMapx(rs.getDouble("mapx"));
                    it.setMapy(rs.getDouble("mapy"));
                    list.add(it);
                }
            }
        }
        return list;
    }
}
