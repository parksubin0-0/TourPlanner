<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="내 여행 일정" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="row g-4">
  <%-- 새 일정 만들기 --%>
  <div class="col-lg-4">
    <div class="card shadow-sm">
      <div class="card-header fw-bold"><i class="bi bi-plus-circle"></i> 새 여행 일정</div>
      <div class="card-body">
        <form action="${ctx}/schedule/add" method="post">
          <div class="mb-2">
            <label class="form-label small">제목</label>
            <input type="text" name="title" class="form-control" maxlength="100" required placeholder="예: 부산 2박 3일 가족여행">
          </div>
          <div class="mb-2">
            <label class="form-label small">여행 지역</label>
            <select name="area" class="form-select">
              <option value="0">지역 미지정</option>
              <c:forEach var="e" items="${areaMap}">
                <option value="${e.key}">${e.value}</option>
              </c:forEach>
            </select>
          </div>
          <div class="row g-2 mb-2">
            <div class="col">
              <label class="form-label small">시작일</label>
              <input type="date" name="startDate" id="startDate" class="form-control" value="${today}" required>
            </div>
            <div class="col">
              <label class="form-label small">종료일</label>
              <input type="date" name="endDate" id="endDate" class="form-control" value="${today}" required>
            </div>
          </div>
          <div class="mb-3">
            <label class="form-label small">메모</label>
            <textarea name="memo" class="form-control" rows="2" placeholder="준비물, 숙소 정보 등"></textarea>
          </div>
          <button class="btn btn-primary w-100">일정 만들기</button>
        </form>
        <script>
          // 종료일은 시작일 이후만 선택 가능
          const sd = document.getElementById('startDate'), ed = document.getElementById('endDate');
          sd.addEventListener('change', () => { ed.min = sd.value; if (ed.value < sd.value) ed.value = sd.value; });
          ed.min = sd.value;
        </script>
      </div>
    </div>
  </div>

  <%-- 내 일정 목록 --%>
  <div class="col-lg-8">
    <h4 class="fw-bold mb-3"><i class="bi bi-calendar-week"></i> 내 여행 일정 <small class="text-muted fs-6">${fn:length(list)}개</small></h4>
    <c:if test="${empty list}">
      <div class="text-center text-muted py-5 border rounded bg-white">
        <i class="bi bi-calendar-x fs-1"></i>
        <p class="mt-2 mb-0">아직 등록된 일정이 없습니다. 왼쪽에서 첫 여행 일정을 만들어 보세요!</p>
      </div>
    </c:if>
    <div class="list-group shadow-sm">
      <c:forEach var="s" items="${list}">
        <div class="list-group-item list-group-item-action d-flex justify-content-between align-items-center">
          <a href="${ctx}/schedule/detail?id=${s.id}" class="text-decoration-none text-dark flex-grow-1">
            <div class="d-flex align-items-center gap-2 mb-1">
              <c:choose>
                <c:when test="${s.status == '예정'}"><span class="badge text-bg-info">예정</span></c:when>
                <c:when test="${s.status == '여행중'}"><span class="badge text-bg-success">여행중</span></c:when>
                <c:otherwise><span class="badge text-bg-secondary">완료</span></c:otherwise>
              </c:choose>
              <strong><c:out value="${s.title}"/></strong>
            </div>
            <small class="text-muted">
              <i class="bi bi-geo-alt"></i> ${s.areaName} ·
              <i class="bi bi-calendar"></i> ${s.startDate} ~ ${s.endDate}
              (${s.days - 1}박 ${s.days}일) ·
              <i class="bi bi-pin-map"></i> 방문지 ${s.itemCount}곳
            </small>
          </a>
          <form action="${ctx}/schedule/delete" method="post" onsubmit="return confirm('이 일정을 삭제할까요?\n일정에 짜 둔 날짜별 방문 계획도 함께 지워집니다.');">
            <input type="hidden" name="id" value="${s.id}">
            <button class="btn btn-sm btn-outline-danger"><i class="bi bi-trash"></i></button>
          </form>
        </div>
      </c:forEach>
    </div>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
