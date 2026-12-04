package com.tour.dto;

public class Member {
    private int id;
    private String username;
    private String password;
    private String name;
    private String role = "USER";   // USER | ADMIN

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    // JSP에서 ${sessionScope.loginMember.admin} 으로 사용
    public boolean isAdmin() { return "ADMIN".equals(role); }
}
