<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="로그인" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="row justify-content-center">
  <div class="col-md-5 col-lg-4">
    <div class="card shadow-sm">
      <div class="card-body p-4">
        <h4 class="fw-bold text-center mb-4">로그인</h4>
        <c:if test="${not empty error}">
          <c:choose>
            <%-- 가입되지 않은 아이디: 회원가입 먼저 하도록 안내 --%>
            <c:when test="${notMember}">
              <c:url var="joinUrl" value="/member/join"><c:param name="username" value="${username}"/></c:url>
              <div class="alert alert-warning small">
                <i class="bi bi-person-exclamation"></i> <c:out value="${error}"/>
                <a href="${joinUrl}" class="btn btn-sm btn-primary w-100 mt-2">회원가입 하러 가기</a>
              </div>
            </c:when>
            <c:otherwise><div class="alert alert-danger small"><c:out value="${error}"/></div></c:otherwise>
          </c:choose>
        </c:if>
        <form action="${ctx}/member/login" method="post">
          <input type="hidden" name="redirect" value="${fn:escapeXml(redirect)}">
          <div class="form-floating mb-2">
            <input type="text" name="username" id="username" class="form-control" placeholder="아이디" value="${fn:escapeXml(username)}" required autofocus>
            <label for="username">아이디</label>
          </div>
          <div class="form-text mt-0 mb-2"><i class="bi bi-info-circle"></i> 영문(대소문자 구분 없음)과 숫자 4~20자</div>
          <div class="form-floating mb-2">
            <input type="password" name="password" id="password" class="form-control" placeholder="비밀번호" required>
            <label for="password">비밀번호</label>
          </div>
          <div class="form-text mt-0 mb-3"><i class="bi bi-info-circle"></i> 영문과 숫자를 모두 포함한 4~20자</div>
          <button class="btn btn-primary w-100 py-2">로그인</button>
        </form>
        <p class="text-center small mt-3 mb-0">계정이 없으신가요? <a href="${ctx}/member/join">회원가입</a></p>
      </div>
    </div>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
