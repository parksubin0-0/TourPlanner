<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="홈" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="hero p-4 p-md-5 mb-5">
  <p class="text-uppercase small fw-semibold mb-2" style="color:var(--injoo);letter-spacing:.15em">국내 여행 플래너</p>
  <h1 class="mb-3">어디로 떠나볼까요?</h1>
  <p class="lead mb-4">전국 관광지 정보를 찾아보고,<br class="d-md-none"> 나만의 여행 일정을 차곡차곡 엮어 보세요.</p>
  <form action="${ctx}/attraction/list" method="get" class="row g-2">
    <div class="col-md-3">
      <select name="area" class="form-select form-select-lg">
        <option value="0">전체 지역</option>
        <c:forEach var="e" items="${areaMap}">
          <option value="${e.key}">${e.value}</option>
        </c:forEach>
      </select>
    </div>
    <div class="col-md-7">
      <input type="text" name="keyword" class="form-control form-control-lg" placeholder="관광지 이름 또는 주소 (예: 경복궁, 해운대)">
    </div>
    <div class="col-md-2 d-grid">
      <button class="btn btn-primary btn-lg"><i class="bi bi-search"></i> 검색</button>
    </div>
  </form>
</section>

<c:if test="${not empty dbError}">
  <div class="alert alert-danger"><c:out value="${dbError}"/><br>
    <small>db/schema.sql 실행 여부와 config.properties 의 DB 접속 정보를 확인하세요.</small></div>
</c:if>

<c:if test="${empty dbError and totalCount == 0}">
  <div class="alert alert-info">
    <c:choose>
      <c:when test="${sessionScope.loginMember.admin}">
        아직 수집된 관광지 데이터가 없습니다. <a href="${ctx}/admin/collect" class="alert-link">데이터 수집</a> 메뉴에서 TourAPI 데이터를 가져오세요.
      </c:when>
      <c:otherwise>관광지 정보를 준비하고 있습니다. 잠시 후 다시 방문해 주세요.</c:otherwise>
    </c:choose>
  </div>
</c:if>

<c:if test="${totalCount > 0}">
  <h4 class="section-title mb-3">지역별로 둘러보기
    <small class="text-muted fs-6 fw-normal" style="font-family:var(--font-sans)">총 ${totalCount}곳</small></h4>
  <div class="d-flex flex-wrap gap-2 mb-5">
    <c:forEach var="e" items="${areaMap}">
      <a href="${ctx}/attraction/list?area=${e.key}" class="btn btn-outline-primary area-chip">${e.value}</a>
    </c:forEach>
  </div>

  <h4 class="section-title mb-3">인기 관광지</h4>
  <div class="row row-cols-1 row-cols-sm-2 row-cols-lg-4 g-3">
    <c:forEach var="item" items="${popularList}">
      <div class="col"><%@ include file="/WEB-INF/views/common/card.jspf" %></div>
    </c:forEach>
  </div>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
