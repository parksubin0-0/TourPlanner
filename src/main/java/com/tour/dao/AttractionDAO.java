package com.tour.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.tour.dto.Attraction;
import com.tour.dto.CountStat;
import com.tour.util.CodeUtil;
import com.tour.util.DBUtil;

public class AttractionDAO {

    // 모든 조회에 공통으로 쓰는 SELECT (즐겨찾기 수 포함)
    // 성능 개선: 행마다 COUNT 서브쿼리(상관 서브쿼리)를 실행하던 방식 대신,
    //           favorite 테이블을 관광지별로 한 번만 집계(GROUP BY)한 결과를 LEFT JOIN
    private static final String SELECT_BASE =
            "SELECT a.*, COALESCE(fc.fav_count, 0) AS fav_count FROM attraction a "
          + "LEFT JOIN (SELECT content_id, COUNT(*) AS fav_count FROM favorite GROUP BY content_id) fc "
          + "ON fc.content_id = a.content_id ";

    // 거리 계산(ST_Distance_Sphere)에 쓸 수 있는 좌표 범위
    private static final String VALID_COORD = "AND a.mapy BETWEEN -90 AND 90 AND a.mapx BETWEEN -180 AND 180 ";

    // ---------------------------------------------------------------
    // API로 수집한 데이터 저장 (이미 있으면 UPDATE, 없으면 INSERT)
    // ---------------------------------------------------------------
    public int upsertAll(List<Attraction> list) throws SQLException {
        String sql = "INSERT INTO attraction (content_id, content_type_id, title, addr1, addr2, area_code, sigungu_code, "
                   + "cat1, cat2, cat3, first_image, first_image2, mapx, mapy, tel, modified_time, "
                   + "event_start_date, event_end_date) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                   + "ON DUPLICATE KEY UPDATE content_type_id = VALUES(content_type_id), title = VALUES(title), "
                   + "addr1 = VALUES(addr1), addr2 = VALUES(addr2), area_code = VALUES(area_code), "
                   + "sigungu_code = VALUES(sigungu_code), cat1 = VALUES(cat1), cat2 = VALUES(cat2), cat3 = VALUES(cat3), "
                   + "first_image = VALUES(first_image), first_image2 = VALUES(first_image2), "
                   + "mapx = VALUES(mapx), mapy = VALUES(mapy), tel = VALUES(tel), modified_time = VALUES(modified_time), "
                   // 축제 기간은 축제 API로 받을 때만 값이 있으므로, 값이 없을 때는 기존 값을 유지
                   + "event_start_date = COALESCE(VALUES(event_start_date), event_start_date), "
                   + "event_end_date = COALESCE(VALUES(event_end_date), event_end_date)";
        int count = 0;
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            conn.setAutoCommit(false);
            for (Attraction a : list) {
                if (a.getContentId() == null || a.getContentId().isEmpty()) continue;
                // 이 서비스가 다루는 유형(관광지 · 음식점 · 축제)만 저장 - 수집/자동검색/축제 모든 경로에 공통 적용
                if (!CodeUtil.TYPES.containsKey(a.getContentTypeId())) continue;
                pstmt.setString(1, a.getContentId());
                pstmt.setInt(2, a.getContentTypeId());
                pstmt.setString(3, a.getTitle());
                pstmt.setString(4, a.getAddr1());
                pstmt.setString(5, a.getAddr2());
                pstmt.setInt(6, a.getAreaCode());
                pstmt.setInt(7, a.getSigunguCode());
                pstmt.setString(8, a.getCat1());
                pstmt.setString(9, a.getCat2());
                pstmt.setString(10, a.getCat3());
                pstmt.setString(11, a.getFirstImage());
                pstmt.setString(12, a.getFirstImage2());
                pstmt.setDouble(13, a.getMapx());
                pstmt.setDouble(14, a.getMapy());
                pstmt.setString(15, a.getTel());
                pstmt.setString(16, a.getModifiedTime());
                setDateOrNull(pstmt, 17, a.getEventStartDate());
                setDateOrNull(pstmt, 18, a.getEventEndDate());
                pstmt.addBatch();
                count++;
            }
            pstmt.executeBatch();
            conn.commit();
        }
        return count;
    }

    // 상세 API(detailCommon2 + detailIntro2) 결과 저장
    // detail_fetched_at 을 기록해 두면, 원래 소개글이 비어 있는 관광지도 다음부터는 API를 다시 부르지 않음
    public void updateDetail(String contentId, String overview, String homepage, String introJson) throws SQLException {
        String sql = "UPDATE attraction SET overview = ?, homepage = ?, intro_json = ?, detail_fetched_at = NOW() "
                   + "WHERE content_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, overview);
            pstmt.setString(2, homepage);
            pstmt.setString(3, introJson);
            pstmt.setString(4, contentId);
            pstmt.executeUpdate();
        }
    }

    // ---------------------------------------------------------------
    // 검색 / 필터 / 정렬 / 페이징
    // ---------------------------------------------------------------
    public List<Attraction> search(String keyword, int areaCode, int sigunguCode, int typeId, String cat,
                                   String sort, int offset, int limit) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = SELECT_BASE + buildWhere(keyword, areaCode, sigunguCode, typeId, cat, params)
                   + " ORDER BY " + orderBy(sort, keyword, params) + " LIMIT ? OFFSET ?";
        params.add(limit);
        params.add(offset);
        return queryList(sql, params);
    }

    public int count(String keyword, int areaCode, int sigunguCode, int typeId, String cat) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM attraction a " + buildWhere(keyword, areaCode, sigunguCode, typeId, cat, params);
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            DBUtil.bind(pstmt, params);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    // 조건이 있는 것만 WHERE 절에 추가 (SQL Injection 방지를 위해 값은 모두 ? 로 바인딩)
    private String buildWhere(String keyword, int areaCode, int sigunguCode, int typeId, String cat, List<Object> params) {
        StringBuilder where = new StringBuilder("WHERE 1=1 ");
        if (keyword != null && !keyword.isBlank()) {
            where.append("AND (a.title LIKE ? OR a.addr1 LIKE ?) ");
            params.add("%" + keyword.trim() + "%");
            params.add("%" + keyword.trim() + "%");
        }
        if (areaCode > 0) {
            where.append("AND a.area_code = ? ");
            params.add(areaCode);
            if (sigunguCode > 0) {             // 시군구는 지역(시도)이 정해졌을 때만 의미가 있음
                where.append("AND a.sigungu_code = ? ");
                params.add(sigunguCode);
            }
        }
        if (typeId > 0) {
            where.append("AND a.content_type_id = ? ");
            params.add(typeId);
        }
        if (cat != null && CodeUtil.CATS.containsKey(cat)) {   // 코드표에 있는 값만 허용
            where.append(cat.length() == 3 ? "AND a.cat1 = ? " : "AND a.cat2 = ? ");
            params.add(cat);
        }
        return where.toString();
    }

    // 정렬 기준은 화이트리스트 방식으로만 허용
    private String orderBy(String sort, String keyword, List<Object> params) {
        if (sort == null) sort = "";
        // 사진이 없는 곳도 지우지 않고(주요 관광지일 수 있으므로) 목록에서 사진 있는 곳 뒤로 보냄
        String photoFirst = "(a.first_image <> '') DESC";
        // 정확도순: ① 이름이 검색어와 똑같은 곳 ② 이름이 검색어로 시작하는 곳 ③ 사진 있는 곳 ④ 관광지 → 축제 → 음식점 ⑤ 최근 수정순
        //  (이름이 정확히 같은 곳은 사진이 없어도 맨 앞 → 예: 사진 없는 "광화문"도 가장 먼저)
        if ("relevance".equals(sort) && keyword != null && !keyword.isBlank()) {
            params.add(keyword.trim());
            params.add(keyword.trim() + "%");
            return "(a.title = ?) DESC, (a.title LIKE ?) DESC, " + photoFirst
                 + ", FIELD(a.content_type_id, 12, 15, 39), a.modified_time DESC";
        }
        return switch (sort) {
            case "title"   -> "a.title ASC";                                        // 이름순은 이름 순서 그대로
            case "popular" -> "fav_count DESC, " + photoFirst + ", a.title ASC";
            default        -> photoFirst + ", a.modified_time DESC";               // recent: 사진 있는 곳 먼저 + 최근 수정순
        };
    }

    public Attraction findById(String contentId) throws SQLException {
        List<Object> params = new ArrayList<>();
        params.add(contentId);
        List<Attraction> list = queryList(SELECT_BASE + "WHERE a.content_id = ?", params);
        return list.isEmpty() ? null : list.get(0);
    }

    // ---------------------------------------------------------------
    // 추천 / 인기
    // ---------------------------------------------------------------
    // 즐겨찾기가 많은 순 → 사진 있는 순 → 최근 수정 순
    private static final String RECOMMEND_ORDER =
            " ORDER BY fav_count DESC, (a.first_image <> '') DESC, a.modified_time DESC LIMIT ?";

    public List<Attraction> popular(int limit) throws SQLException {
        List<Object> params = new ArrayList<>();
        params.add(limit);
        return queryList(SELECT_BASE + RECOMMEND_ORDER, params);
    }

    // 같은 지역 + 같은 유형의 다른 관광지
    public List<Attraction> similar(Attraction base, int limit) throws SQLException {
        List<Object> params = new ArrayList<>();
        params.add(base.getAreaCode());
        params.add(base.getContentTypeId());
        params.add(base.getContentId());
        params.add(limit);
        return queryList(SELECT_BASE + "WHERE a.area_code = ? AND a.content_type_id = ? AND a.content_id <> ?"
                + RECOMMEND_ORDER, params);
    }

    // 여행 일정의 지역에서 아직 일정에 넣지 않은 관광지 추천 (축제는 별도 영역에서 추천하므로 제외)
    // centerLat/centerLng 가 있으면(일정에 방문지가 있으면) 방문지들의 중심에서 가까운 순으로 추천
    public List<Attraction> recommendForSchedule(int scheduleId, int areaCode, Double centerLat, Double centerLng,
                                                 int limit) throws SQLException {
        List<Object> params = new ArrayList<>();
        boolean byDistance = centerLat != null && centerLng != null;
        StringBuilder sql = new StringBuilder("SELECT * FROM (SELECT a.*, COALESCE(fc.fav_count, 0) AS fav_count");
        if (byDistance) {
            sql.append(", ST_Distance_Sphere(POINT(a.mapx, a.mapy), POINT(?, ?)) / 1000 AS dist_km");
            params.add(centerLng);
            params.add(centerLat);
        }
        sql.append(" FROM attraction a LEFT JOIN (SELECT content_id, COUNT(*) AS fav_count FROM favorite GROUP BY content_id) fc ")
           .append("ON fc.content_id = a.content_id ")
           .append("WHERE a.content_type_id <> 15 ")
           .append("AND a.content_id NOT IN (SELECT content_id FROM schedule_item WHERE schedule_id = ?) ");
        params.add(scheduleId);
        if (areaCode > 0) {
            sql.append("AND a.area_code = ? ");
            params.add(areaCode);
        }
        // 좌표가 없거나 범위를 벗어난 행은 제외 (범위 밖 값이 있으면 ST_Distance_Sphere 가 SQLException 을 냄)
        if (byDistance) sql.append("AND a.mapx <> 0 AND a.mapy <> 0 ").append(VALID_COORD);
        sql.append(") a");
        sql.append(byDistance ? " ORDER BY dist_km ASC LIMIT ?" : RECOMMEND_ORDER);
        params.add(limit);
        return queryList(sql.toString(), params);
    }

    // ---------------------------------------------------------------
    // 주변 추천: 기준 좌표에서 반경 radiusKm 이내를 가까운 순으로
    //   1) 위도/경도 범위(사각형)로 먼저 걸러 인덱스(idx_location)를 타게 하고
    //   2) ST_Distance_Sphere 로 실제 거리(m)를 계산해 원 안에 있는 것만 남김
    // food = true 이면 음식점(39)만, false 이면 음식점/축제를 뺀 나머지
    // ---------------------------------------------------------------
    public List<Attraction> nearby(double lat, double lng, double radiusKm, String excludeId, boolean food, int limit)
            throws SQLException {
        double dLat = radiusKm / 111.0;
        double dLng = radiusKm / (111.0 * Math.cos(Math.toRadians(lat)));
        String sql = "SELECT * FROM (SELECT a.*, COALESCE(fc.fav_count, 0) AS fav_count, "
                   + "ST_Distance_Sphere(POINT(a.mapx, a.mapy), POINT(?, ?)) / 1000 AS dist_km "
                   + "FROM attraction a LEFT JOIN (SELECT content_id, COUNT(*) AS fav_count FROM favorite GROUP BY content_id) fc "
                   + "ON fc.content_id = a.content_id "
                   + "WHERE a.mapy BETWEEN ? AND ? AND a.mapx BETWEEN ? AND ? AND a.content_id <> ? " + VALID_COORD
                   + (food ? "AND a.content_type_id = 39" : "AND a.content_type_id NOT IN (15, 39)")
                   + ") a WHERE dist_km <= ? ORDER BY dist_km ASC LIMIT ?";
        List<Object> params = new ArrayList<>();
        params.add(lng);
        params.add(lat);
        params.add(lat - dLat);
        params.add(lat + dLat);
        params.add(lng - dLng);
        params.add(lng + dLng);
        params.add(excludeId);
        params.add(radiusKm);
        params.add(limit);
        return queryList(sql, params);
    }

    // ---------------------------------------------------------------
    // 축제: 일정 기간(start ~ end)과 하루라도 겹치는 축제/행사
    // ---------------------------------------------------------------
    public List<Attraction> festivalsBetween(int areaCode, LocalDate start, LocalDate end, int limit) throws SQLException {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder(SELECT_BASE)
                .append("WHERE a.content_type_id = 15 AND a.event_start_date <= ? AND a.event_end_date >= ? ");
        params.add(Date.valueOf(end));
        params.add(Date.valueOf(start));
        if (areaCode > 0) {
            sql.append("AND a.area_code = ? ");
            params.add(areaCode);
        }
        sql.append("ORDER BY a.event_start_date ASC, (a.first_image <> '') DESC LIMIT ?");
        params.add(limit);
        return queryList(sql.toString(), params);
    }

    // ---------------------------------------------------------------
    // 관리자 데이터 관리: 조건으로 찾고(사진 없는 것만 보기 포함), 골라서 삭제
    // ---------------------------------------------------------------
    private String adminWhere(String keyword, int areaCode, int typeId, boolean noImageOnly, List<Object> params) {
        String where = buildWhere(keyword, areaCode, 0, typeId, null, params);
        return noImageOnly ? where + "AND (a.first_image IS NULL OR a.first_image = '') " : where;
    }

    public int countForAdmin(String keyword, int areaCode, int typeId, boolean noImageOnly) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM attraction a " + adminWhere(keyword, areaCode, typeId, noImageOnly, params);
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            DBUtil.bind(pstmt, params);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    // 목록 + 즐겨찾기 수 + 일정에 들어간 횟수(삭제하면 함께 지워지므로 화면에 경고용으로 표시)
    public List<Attraction> searchForAdmin(String keyword, int areaCode, int typeId, boolean noImageOnly,
                                           int offset, int limit) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT a.*, COALESCE(fc.fav_count, 0) AS fav_count, COALESCE(sc.used_count, 0) AS used_count "
                   + "FROM attraction a "
                   + "LEFT JOIN (SELECT content_id, COUNT(*) AS fav_count FROM favorite GROUP BY content_id) fc ON fc.content_id = a.content_id "
                   + "LEFT JOIN (SELECT content_id, COUNT(*) AS used_count FROM schedule_item GROUP BY content_id) sc ON sc.content_id = a.content_id "
                   + adminWhere(keyword, areaCode, typeId, noImageOnly, params)
                   + "ORDER BY a.title ASC LIMIT ? OFFSET ?";
        params.add(limit);
        params.add(offset);
        List<Attraction> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            DBUtil.bind(pstmt, params);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Attraction a = mapRow(rs);
                    a.setUsedCount(rs.getInt("used_count"));
                    list.add(a);
                }
            }
        }
        return list;
    }

    // 선택한 관광지 삭제 (즐겨찾기 · 일정 방문지는 FK ON DELETE CASCADE 로 함께 삭제됨)
    public int deleteByIds(List<String> ids) throws SQLException {
        if (ids.isEmpty()) return 0;
        String sql = "DELETE FROM attraction WHERE content_id IN (" + String.join(",", java.util.Collections.nCopies(ids.size(), "?")) + ")";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < ids.size(); i++) pstmt.setString(i + 1, ids.get(i));
            return pstmt.executeUpdate();
        }
    }

    // ---------------------------------------------------------------
    // 통계
    // ---------------------------------------------------------------
    public int totalCount() throws SQLException {
        return count(null, 0, 0, 0, null);
    }

    public List<CountStat> countByArea() throws SQLException {
        List<CountStat> list = new ArrayList<>();
        String sql = "SELECT area_code, COUNT(*) cnt FROM attraction GROUP BY area_code ORDER BY cnt DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                list.add(new CountStat(CodeUtil.areaName(rs.getInt("area_code")), rs.getInt("cnt")));
            }
        }
        return list;
    }

    public List<CountStat> countByType() throws SQLException {
        List<CountStat> list = new ArrayList<>();
        String sql = "SELECT content_type_id, COUNT(*) cnt FROM attraction GROUP BY content_type_id ORDER BY cnt DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                list.add(new CountStat(CodeUtil.typeName(rs.getInt("content_type_id")), rs.getInt("cnt")));
            }
        }
        return list;
    }

    // 지역별 사진 보유율(%) - 데이터 품질 분석용
    public List<CountStat> imageRateByArea() throws SQLException {
        List<CountStat> list = new ArrayList<>();
        String sql = "SELECT area_code, ROUND(SUM(first_image <> '') * 100 / COUNT(*)) rate "
                   + "FROM attraction GROUP BY area_code ORDER BY rate DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                CountStat s = new CountStat(CodeUtil.areaName(rs.getInt("area_code")), rs.getInt("rate"));
                s.setPercent(rs.getInt("rate"));
                list.add(s);
            }
        }
        return list;
    }

    // ---------------------------------------------------------------
    // 공통: SELECT 결과 → 객체 목록
    // ---------------------------------------------------------------
    private List<Attraction> queryList(String sql, List<Object> params) throws SQLException {
        List<Attraction> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            DBUtil.bind(pstmt, params);
            try (ResultSet rs = pstmt.executeQuery()) {
                boolean hasDistance = hasColumn(rs, "dist_km");
                while (rs.next()) {
                    Attraction a = mapRow(rs);
                    if (hasDistance) a.setDistanceKm(rs.getDouble("dist_km"));
                    list.add(a);
                }
            }
        }
        return list;
    }

    private static boolean hasColumn(ResultSet rs, String label) throws SQLException {
        var meta = rs.getMetaData();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
            if (label.equalsIgnoreCase(meta.getColumnLabel(i))) return true;
        }
        return false;
    }

    private static void setDateOrNull(PreparedStatement p, int idx, LocalDate d) throws SQLException {
        if (d == null) p.setNull(idx, Types.DATE);
        else p.setDate(idx, Date.valueOf(d));
    }

    static Attraction mapRow(ResultSet rs) throws SQLException {
        Attraction a = new Attraction();
        a.setContentId(rs.getString("content_id"));
        a.setContentTypeId(rs.getInt("content_type_id"));
        a.setTitle(rs.getString("title"));
        a.setAddr1(rs.getString("addr1"));
        a.setAddr2(rs.getString("addr2"));
        a.setAreaCode(rs.getInt("area_code"));
        a.setSigunguCode(rs.getInt("sigungu_code"));
        a.setCat1(rs.getString("cat1"));
        a.setCat2(rs.getString("cat2"));
        a.setCat3(rs.getString("cat3"));
        a.setFirstImage(rs.getString("first_image"));
        a.setFirstImage2(rs.getString("first_image2"));
        a.setMapx(rs.getDouble("mapx"));
        a.setMapy(rs.getDouble("mapy"));
        a.setTel(rs.getString("tel"));
        a.setOverview(rs.getString("overview"));
        a.setHomepage(rs.getString("homepage"));
        a.setIntroJson(rs.getString("intro_json"));
        a.setDetailFetched(rs.getTimestamp("detail_fetched_at") != null);
        Date es = rs.getDate("event_start_date");
        Date ee = rs.getDate("event_end_date");
        a.setEventStartDate(es == null ? null : es.toLocalDate());
        a.setEventEndDate(ee == null ? null : ee.toLocalDate());
        a.setModifiedTime(rs.getString("modified_time"));
        a.setFavCount(rs.getInt("fav_count"));
        return a;
    }
}
