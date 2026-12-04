<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="데이터 관리" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-1">
  <h3 class="fw-bold mb-0"><i class="bi bi-database-gear"></i> 데이터 관리</h3>
  <a href="${ctx}/admin/collect" class="btn btn-sm btn-outline-secondary"><i class="bi bi-cloud-download"></i> 데이터 수집으로</a>
</div>
<p class="text-muted">수집한 관광지를 찾아서 필요 없는 것만 골라 삭제할 수 있어요. 사진이 없어도 주요 관광지일 수 있으니 확인하고 지우세요.</p>

<%-- 검색 조건 --%>
<form action="${ctx}/admin/attractions" method="get" class="card card-body shadow-sm mb-3">
  <div class="row g-2 align-items-end">
    <div class="col-md-4">
      <label class="form-label small">이름 또는 주소</label>
      <input type="text" name="keyword" value="${fn:escapeXml(keyword)}" class="form-control">
    </div>
    <div class="col-6 col-md-2">
      <label class="form-label small">지역</label>
      <select name="area" class="form-select">
        <option value="0">전체</option>
        <c:forEach var="e" items="${areaMap}">
          <option value="${e.key}" ${area == e.key ? 'selected' : ''}>${e.value}</option>
        </c:forEach>
      </select>
    </div>
    <div class="col-6 col-md-2">
      <label class="form-label small">유형</label>
      <select name="type" class="form-select">
        <option value="0">전체</option>
        <c:forEach var="e" items="${typeMap}">
          <option value="${e.key}" ${type == e.key ? 'selected' : ''}>${e.value}</option>
        </c:forEach>
      </select>
    </div>
    <div class="col-6 col-md-2">
      <div class="form-check mb-2">
        <input class="form-check-input" type="checkbox" name="noImage" value="1" id="noImage" ${noImage ? 'checked' : ''}>
        <label class="form-check-label" for="noImage">사진 없는 것만</label>
      </div>
    </div>
    <div class="col-6 col-md-2 d-grid">
      <button class="btn btn-primary"><i class="bi bi-search"></i> 찾기</button>
    </div>
  </div>
</form>

<%-- 목록 + 선택 삭제 --%>
<form action="${ctx}/admin/attractions/delete" method="post" id="deleteForm">
  <%-- 삭제 후 같은 조건 · 페이지로 돌아오기 위한 값 --%>
  <input type="hidden" name="keyword" value="${fn:escapeXml(keyword)}">
  <input type="hidden" name="area" value="${area}">
  <input type="hidden" name="type" value="${type}">
  <c:if test="${noImage}"><input type="hidden" name="noImage" value="1"></c:if>
  <input type="hidden" name="page" value="${page}">

  <div class="d-flex justify-content-between align-items-center mb-2 flex-wrap gap-2">
    <span class="text-muted">검색 결과 <strong class="text-primary">${total}</strong>곳 (${page} / ${totalPages} 페이지) · 선택 <strong id="pickedCount">0</strong>곳</span>
    <button type="submit" class="btn btn-danger btn-sm" id="deleteBtn" disabled><i class="bi bi-trash"></i> 선택한 관광지 삭제</button>
  </div>

  <div class="card shadow-sm table-responsive">
    <table class="table table-hover align-middle mb-0">
      <thead>
        <tr>
          <th style="width:40px"><input type="checkbox" class="form-check-input" id="checkAll" title="이 페이지 전체 선택"></th>
          <th style="width:80px">사진</th>
          <th>관광지</th>
          <th class="text-nowrap">지역 · 유형</th>
          <th class="text-nowrap text-center">즐겨찾기</th>
          <th class="text-nowrap text-center">일정</th>
        </tr>
      </thead>
      <tbody>
        <c:if test="${empty list}">
          <tr><td colspan="6" class="text-center text-muted py-4">조건에 맞는 관광지가 없습니다.</td></tr>
        </c:if>
        <c:forEach var="a" items="${list}">
          <tr>
            <td><input type="checkbox" class="form-check-input pick" name="ids" value="${a.contentId}"
                       data-used="${a.favCount + a.usedCount}"></td>
            <td>
              <c:choose>
                <c:when test="${not empty a.firstImage}"><img src="${fn:escapeXml(a.firstImage)}" class="thumb" alt="" loading="lazy"></c:when>
                <c:otherwise><span class="thumb no-image"><i class="bi bi-image"></i></span></c:otherwise>
              </c:choose>
            </td>
            <td>
              <a href="${ctx}/attraction/detail?id=${a.contentId}" target="_blank" class="fw-semibold text-decoration-none"><c:out value="${a.title}"/></a>
              <div class="small text-muted"><c:out value="${a.addr1}"/></div>
            </td>
            <td class="small text-nowrap">${a.areaName} · ${a.typeName}</td>
            <td class="text-center small">${a.favCount > 0 ? a.favCount : '-'}</td>
            <td class="text-center small">
              <c:choose>
                <c:when test="${a.usedCount > 0}"><span class="badge text-bg-warning">${a.usedCount}곳에서 사용</span></c:when>
                <c:otherwise>-</c:otherwise>
              </c:choose>
            </td>
          </tr>
        </c:forEach>
      </tbody>
    </table>
  </div>
</form>

<%-- 페이지 이동 --%>
<c:if test="${totalPages > 1}">
  <nav class="mt-3">
    <ul class="pagination justify-content-center flex-wrap">
      <li class="page-item ${page == 1 ? 'disabled' : ''}"><a class="page-link" href="?${queryBase}&page=${page - 1}">&laquo;</a></li>
      <c:forEach var="p" begin="${page - 4 < 1 ? 1 : page - 4}" end="${page + 4 > totalPages ? totalPages : page + 4}">
        <li class="page-item ${p == page ? 'active' : ''}"><a class="page-link" href="?${queryBase}&page=${p}">${p}</a></li>
      </c:forEach>
      <li class="page-item ${page == totalPages ? 'disabled' : ''}"><a class="page-link" href="?${queryBase}&page=${page + 1}">&raquo;</a></li>
    </ul>
  </nav>
</c:if>

<script>
  (function () {
    const picks = document.querySelectorAll('.pick');
    const checkAll = document.getElementById('checkAll');
    const btn = document.getElementById('deleteBtn');
    const countEl = document.getElementById('pickedCount');

    function update() {
      const n = document.querySelectorAll('.pick:checked').length;
      countEl.textContent = n;
      btn.disabled = n === 0;
      checkAll.checked = n > 0 && n === picks.length;
    }
    picks.forEach(p => p.addEventListener('change', update));
    checkAll.addEventListener('change', () => { picks.forEach(p => p.checked = checkAll.checked); update(); });

    // 삭제 전 확인: 즐겨찾기나 일정에 쓰이는 곳이 있으면 함께 지워진다는 걸 알려 줌
    document.getElementById('deleteForm').addEventListener('submit', e => {
      const checked = [...document.querySelectorAll('.pick:checked')];
      const used = checked.filter(p => +p.dataset.used > 0).length;
      let msg = '선택한 ' + checked.length + '곳을 삭제할까요?\n삭제하면 되돌릴 수 없습니다.';
      if (used > 0) msg += '\n\n※ 그중 ' + used + '곳은 즐겨찾기나 여행 일정에 들어 있어서, 그 기록도 함께 지워집니다.';
      if (!confirm(msg)) e.preventDefault();
    });
  })();
</script>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
