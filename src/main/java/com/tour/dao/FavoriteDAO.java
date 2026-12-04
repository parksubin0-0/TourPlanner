package com.tour.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.tour.dto.Attraction;
import com.tour.util.DBUtil;

public class FavoriteDAO {

    // 즐겨찾기 토글: 있으면 삭제, 없으면 추가. 결과적으로 즐겨찾기 상태면 true
    public boolean toggle(int memberId, String contentId) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            try (PreparedStatement del = conn.prepareStatement(
                    "DELETE FROM favorite WHERE member_id = ? AND content_id = ?")) {
                del.setInt(1, memberId);
                del.setString(2, contentId);
                if (del.executeUpdate() > 0) return false;
            }
            try (PreparedStatement ins = conn.prepareStatement(
                    "INSERT INTO favorite (member_id, content_id) VALUES (?, ?)")) {
                ins.setInt(1, memberId);
                ins.setString(2, contentId);
                ins.executeUpdate();
                return true;
            }
        }
    }

    public boolean isFavorite(int memberId, String contentId) throws SQLException {
        String sql = "SELECT 1 FROM favorite WHERE member_id = ? AND content_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, memberId);
            pstmt.setString(2, contentId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    // 내 즐겨찾기 목록 (지역 필터 가능, areaCode = 0 이면 전체)
    public List<Attraction> listByMember(int memberId, int areaCode) throws SQLException {
        // 즐겨찾기 수: 행마다 서브쿼리 대신 한 번 집계한 결과를 JOIN (AttractionDAO와 같은 방식)
        String sql = "SELECT a.*, COALESCE(fc.fav_count, 0) AS fav_count "
                   + "FROM favorite f JOIN attraction a ON f.content_id = a.content_id "
                   + "LEFT JOIN (SELECT content_id, COUNT(*) AS fav_count FROM favorite GROUP BY content_id) fc "
                   + "ON fc.content_id = a.content_id "
                   + "WHERE f.member_id = ? " + (areaCode > 0 ? "AND a.area_code = ? " : "")
                   + "ORDER BY f.created_at DESC";
        List<Attraction> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, memberId);
            if (areaCode > 0) pstmt.setInt(2, areaCode);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) list.add(AttractionDAO.mapRow(rs));
            }
        }
        return list;
    }
}
