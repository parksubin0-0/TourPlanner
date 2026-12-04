package com.tour.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

import com.tour.util.DBUtil;

// 시군구 코드표 (areaCode2 API 결과를 저장해 두고 재사용)
public class SigunguDAO {

    // 지역(시도)의 시군구 목록 {코드: 이름}, 아직 저장된 적 없으면 빈 Map
    public Map<Integer, String> listByArea(int areaCode) throws SQLException {
        String sql = "SELECT sigungu_code, name FROM sigungu WHERE area_code = ? ORDER BY name";
        Map<Integer, String> map = new LinkedHashMap<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, areaCode);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) map.put(rs.getInt(1), rs.getString(2));
            }
        }
        return map;
    }

    public void saveAll(int areaCode, Map<Integer, String> sigungu) throws SQLException {
        String sql = "INSERT INTO sigungu (area_code, sigungu_code, name) VALUES (?, ?, ?) "
                   + "ON DUPLICATE KEY UPDATE name = VALUES(name)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (Map.Entry<Integer, String> e : sigungu.entrySet()) {
                pstmt.setInt(1, areaCode);
                pstmt.setInt(2, e.getKey());
                pstmt.setString(3, e.getValue());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }
}
