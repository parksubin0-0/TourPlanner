<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="회원가입" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="row justify-content-center">
  <div class="col-md-6 col-lg-5">
    <div class="card shadow-sm">
      <div class="card-body p-4">
        <h4 class="fw-bold text-center mb-4">회원가입</h4>
        <c:if test="${not empty error}"><div class="alert alert-danger small"><c:out value="${error}"/></div></c:if>
        <form action="${ctx}/member/join" method="post">
          <div class="mb-3">
            <label class="form-label">아이디</label>
            <input type="text" name="username" class="form-control" value="${fn:escapeXml(username)}"
                   pattern="[a-zA-Z0-9]{4,20}" maxlength="20" title="영문(대소문자 구분 없음)과 숫자만 4~20자" required>
            <div class="form-text"><i class="bi bi-info-circle"></i> 영문(대소문자 구분 없음)과 숫자만 사용할 수 있어요. 4~20자</div>
          </div>
          <div class="mb-3">
            <label class="form-label">비밀번호</label>
            <input type="password" name="password" id="pw" class="form-control"
                   pattern="(?=.*[a-zA-Z])(?=.*[0-9])[a-zA-Z0-9]{4,20}" maxlength="20" title="영문과 숫자를 모두 포함해 4~20자" required>
            <div class="form-text"><i class="bi bi-info-circle"></i> 영문과 숫자를 모두 넣어 주세요. 4~20자 (특수문자 불가)</div>
          </div>
          <div class="mb-3">
            <label class="form-label">비밀번호 확인</label>
            <input type="password" name="password2" id="pw2" class="form-control" maxlength="20" required>
            <div class="form-text">위와 같은 비밀번호를 한 번 더 입력하세요.</div>
          </div>
          <div class="mb-4">
            <label class="form-label">이름</label>
            <input type="text" name="name" class="form-control" value="${fn:escapeXml(name)}" maxlength="50" required>
          </div>
          <button class="btn btn-primary w-100 py-2">가입하기</button>
        </form>
        <p class="text-center small mt-3 mb-0">이미 계정이 있으신가요? <a href="${ctx}/member/login">로그인</a></p>
        <script>
          // 비밀번호 확인이 다르면 제출 전에 브라우저가 알려 줌
          (function () {
            const pw = document.getElementById('pw'), pw2 = document.getElementById('pw2');
            function check() { pw2.setCustomValidity(pw2.value && pw.value !== pw2.value ? '비밀번호가 일치하지 않습니다.' : ''); }
            pw.addEventListener('input', check); pw2.addEventListener('input', check);
          })();
        </script>
      </div>
    </div>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
