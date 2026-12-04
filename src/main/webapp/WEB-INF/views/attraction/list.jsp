<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="관광지 검색" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<h3 class="fw-bold mb-3"><i class="bi bi-search"></i> 관광지 검색</h3>

<%-- 검색 / 필터 / 정렬 폼 --%>
<form action="${ctx}/attraction/list" method="get" class="card card-body shadow-sm mb-4">
  <div class="row g-2 align-items-end">
    <div class="col-md-6">
      <label class="form-label small">키워드</label>
      <input type="text" name="keyword" value="${fn:escapeXml(keyword)}" class="form-control" placeholder="이름 또는 주소">
    </div>
    <div class="col-md-3">
      <label class="form-label small">정렬</label>
      <select name="sort" class="form-select">
        <option value="relevance" ${sort == 'relevance' ? 'selected' : ''}>정확도순 (검색어)</option>
        <option value="recent"  ${sort == 'recent'  ? 'selected' : ''}>최근 수정순 (사진 있는 곳 먼저)</option>
        <option value="title"   ${sort == 'title'   ? 'selected' : ''}>이름순</option>
        <option value="popular" ${sort == 'popular' ? 'selected' : ''}>인기순(즐겨찾기)</option>
      </select>
    </div>
    <div class="col-md-3 d-grid">
      <button class="btn btn-primary"><i class="bi bi-search"></i> 검색</button>
    </div>
  </div>
  <div class="row g-2 mt-1">
    <div class="col-6 col-md-3">
      <label class="form-label small">지역</label>
      <%-- 지역을 바꾸면 그 지역의 시군구 목록을 불러오기 위해 바로 검색 --%>
      <select name="area" class="form-select" onchange="this.form.sigungu.value='0'; this.form.submit()">
        <option value="0">전체</option>
        <c:forEach var="e" items="${areaMap}">
          <option value="${e.key}" ${area == e.key ? 'selected' : ''}>${e.value}</option>
        </c:forEach>
      </select>
    </div>
    <div class="col-6 col-md-3">
      <label class="form-label small">시군구</label>
      <select name="sigungu" class="form-select" ${area == 0 ? 'disabled' : ''}>
        <option value="0">${area == 0 ? '지역을 먼저 고르세요' : '전체'}</option>
        <c:forEach var="e" items="${sigunguMap}">
          <option value="${e.key}" ${sigungu == e.key ? 'selected' : ''}>${e.value}</option>
        </c:forEach>
      </select>
    </div>
    <div class="col-6 col-md-3">
      <label class="form-label small">유형</label>
      <select name="type" class="form-select">
        <option value="0">전체</option>
        <c:forEach var="e" items="${typeMap}">
          <option value="${e.key}" ${type == e.key ? 'selected' : ''}>${e.value}</option>
        </c:forEach>
      </select>
    </div>
    <div class="col-6 col-md-3">
      <label class="form-label small">분류 (대분류 · 중분류)</label>
      <select name="cat" class="form-select">
        <option value="">전체</option>
        <c:forEach var="e" items="${catMap}">
          <option value="${e.key}" ${cat == e.key ? 'selected' : ''}>${e.value}</option>
        </c:forEach>
      </select>
    </div>
  </div>
</form>

<%-- DB에 없어서 TourAPI에서 찾아 새로 저장한 경우 안내 --%>
<c:if test="${not empty apiFilled}">
  <div class="alert alert-info small"><i class="bi bi-cloud-download"></i>
    저장된 데이터에 결과가 적어서 한국관광공사 TourAPI에서 '<c:out value="${keyword}"/>'을(를) 더 찾아 ${apiFilled}건을 새로 저장했어요.</div>
</c:if>
<c:if test="${not empty apiError}">
  <div class="alert alert-warning small">TourAPI 검색 중 오류: <c:out value="${apiError}"/></div>
</c:if>

<p class="text-muted">검색 결과 <strong class="text-primary">${total}</strong>건 (${page} / ${totalPages} 페이지)</p>

<c:choose>
  <c:when test="${empty list}">
    <div class="text-center text-muted py-5">
      <i class="bi bi-emoji-frown fs-1"></i>
      <p class="mt-2">조건에 맞는 관광지가 없습니다.<br>
        <c:choose>
          <c:when test="${sessionScope.loginMember.admin}">
            다른 조건으로 검색하거나 <a href="${ctx}/admin/collect">데이터 수집</a>에서 해당 지역 데이터를 먼저 가져오세요.
          </c:when>
          <c:otherwise>검색어나 지역, 유형을 바꿔서 다시 찾아보세요.</c:otherwise>
        </c:choose></p>
    </div>
  </c:when>
  <c:otherwise>
    <div class="row row-cols-1 row-cols-sm-2 row-cols-lg-4 g-3">
      <c:forEach var="item" items="${list}">
        <div class="col"><%@ include file="/WEB-INF/views/common/card.jspf" %></div>
      </c:forEach>
    </div>

    <%-- 페이지 네비게이션 --%>
    <nav class="mt-4">
      <ul class="pagination justify-content-center">
        <li class="page-item ${startPage == 1 ? 'disabled' : ''}">
          <a class="page-link" href="?${queryBase}&page=${startPage - 1}">&laquo;</a>
        </li>
        <c:forEach var="p" begin="${startPage}" end="${endPage}">
          <li class="page-item ${p == page ? 'active' : ''}">
            <a class="page-link" href="?${queryBase}&page=${p}">${p}</a>
          </li>
        </c:forEach>
        <li class="page-item ${endPage == totalPages ? 'disabled' : ''}">
          <a class="page-link" href="?${queryBase}&page=${endPage + 1}">&raquo;</a>
        </li>
      </ul>
    </nav>
  </c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
