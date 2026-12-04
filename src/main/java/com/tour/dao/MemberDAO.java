package com.tour.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.tour.dto.Member;
import com.tour.util.DBUtil;
import com.tour.util.PasswordUtil;

public class MemberDAO {

    public boolean existsUsername(String username) throws SQLException {
        String sql = "SELECT 1 FROM member WHERE username = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    // 회원가입 (비밀번호는 SHA-256 해시로 저장)
    public void insert(Member m) throws SQLException {
        String sql = "INSERT INTO member (username, password, name) VALUES (?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, m.getUsername());
            pstmt.setString(2, PasswordUtil.hashPassword(m.getPassword()));
            pstmt.setString(3, m.getName());
            pstmt.executeUpdate();
        }
    }

    // 로그인: 아이디/비밀번호가 맞으면 회원 정보, 아니면 null
    public Member login(String username, String password) throws SQLException {
        String sql = "SELECT id, username, name, role FROM member WHERE username = ? AND password = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, PasswordUtil.hashPassword(password));
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) return null;
                Member m = new Member();
                m.setId(rs.getInt("id"));
                m.setUsername(rs.getString("username"));
                m.setName(rs.getString("name"));
                m.setRole(rs.getString("role"));
                return m;
            }
        }
    }
}
