package com.tour.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.tour.dao.MemberDAO;
import com.tour.dto.Member;
import com.tour.util.WebUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

// 회원가입 / 로그인 / 로그아웃
@WebServlet({"/member/join", "/member/login", "/member/logout"})
public class MemberController extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final MemberDAO memberDAO = new MemberDAO();

    // 아이디: 영문(대소문자 모두 가능) + 숫자만, 4~20자
    private static final String ID_RULE = "[a-zA-Z0-9]{4,20}";
    // 비밀번호: 영문 + 숫자만, 둘 다 1개 이상 포함, 4~20자
    private static final String PW_RULE = "(?=.*[a-zA-Z])(?=.*[0-9])[a-zA-Z0-9]{4,20}";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (req.getServletPath()) {
            case "/member/join" -> {
                // 로그인 화면에서 넘어온 경우, 입력했던 아이디를 미리 채워 줌
                req.setAttribute("username", WebUtil.param(req, "username"));
                WebUtil.forward(req, resp, "member/join");
            }
            case "/member/login" -> {
                req.setAttribute("redirect", WebUtil.param(req, "redirect"));
                WebUtil.forward(req, resp, "member/login");
            }
            case "/member/logout" -> {
                HttpSession session = req.getSession(false);
                if (session != null) session.invalidate();
                resp.sendRedirect(req.getContextPath() + "/home");
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            if ("/member/join".equals(req.getServletPath())) join(req, resp);
            else if ("/member/login".equals(req.getServletPath())) login(req, resp);
            else resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private void join(HttpServletRequest req, HttpServletResponse resp) throws SQLException, ServletException, IOException {
        String username = WebUtil.param(req, "username");
        String password = req.getParameter("password");
        String password2 = req.getParameter("password2");
        String name = WebUtil.param(req, "name");

        String error = null;
        if (!username.matches(ID_RULE)) error = "아이디는 영문(대소문자 구분 없음)과 숫자만 사용해 4~20자로 입력하세요.";
        else if (password == null || !password.matches(PW_RULE)) error = "비밀번호는 영문과 숫자를 모두 포함해 4~20자로 입력하세요. (특수문자 불가)";
        else if (!password.equals(password2)) error = "비밀번호 확인이 일치하지 않습니다.";
        else if (name.isEmpty()) error = "이름을 입력하세요.";
        else if (memberDAO.existsUsername(username)) error = "이미 사용 중인 아이디입니다.";

        if (error != null) {
            req.setAttribute("error", error);
            req.setAttribute("username", username);
            req.setAttribute("name", name);
            WebUtil.forward(req, resp, "member/join");
            return;
        }

        Member m = new Member();
        m.setUsername(username);
        m.setPassword(password);
        m.setName(name);
        memberDAO.insert(m);
        WebUtil.flash(req, "success", "회원가입이 완료되었습니다. 로그인해 주세요.");
        resp.sendRedirect(req.getContextPath() + "/member/login");
    }

    private void login(HttpServletRequest req, HttpServletResponse resp) throws SQLException, ServletException, IOException {
        String username = WebUtil.param(req, "username");
        String password = req.getParameter("password");
        String redirect = WebUtil.param(req, "redirect");

        // 가입되지 않은 아이디면 회원가입을 먼저 하도록 안내
        if (!memberDAO.existsUsername(username)) {
            req.setAttribute("notMember", true);
            req.setAttribute("error", "가입되지 않은 아이디입니다. 회원가입을 먼저 해 주세요.");
            req.setAttribute("username", username);
            req.setAttribute("redirect", redirect);
            WebUtil.forward(req, resp, "member/login");
            return;
        }

        Member m = memberDAO.login(username, password == null ? "" : password);
        if (m == null) {
            req.setAttribute("error", "비밀번호가 올바르지 않습니다.");
            req.setAttribute("username", username);
            req.setAttribute("redirect", redirect);
            WebUtil.forward(req, resp, "member/login");
            return;
        }

        // 세션 고정 공격 방지: 기존 세션이 있으면 ID를 바꾸고, 없으면 새로 만든다
        if (req.getSession(false) != null) req.changeSessionId();
        req.getSession().setAttribute("loginMember", m);

        // 우리 사이트 내부 주소로만 돌아가도록 검사 (외부 사이트로의 리다이렉트 방지)
        String ctx = req.getContextPath();
        if (!redirect.startsWith(ctx + "/") || redirect.startsWith("//")) {
            redirect = ctx + "/home";
        }
        resp.sendRedirect(redirect);
    }
}
