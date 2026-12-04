<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="즐겨찾기" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
  <h3 class="fw-bold mb-0"><i class="bi bi-heart-fill text-danger"></i> 즐겨찾기 <small class="text-muted fs-6">${fn:length(list)}곳</small></h3>
  <form method="get" class="d-flex gap-2">
    <select name="area" class="form-select form-select-sm" onchange="this.form.submit()">
      <option value="0">전체 지역</option>
      <c:forEach var="e" items="${areaMap}">
        <option value="${e.key}" ${area == e.key ? 'selected' : ''}>${e.value}</option>
      </c:forEach>
    </select>
  </form>
</div>

<c:choose>
  <c:when test="${empty list}">
    <div class="text-center text-muted py-5">
      <i class="bi bi-heart fs-1"></i>
      <p class="mt-2">
        <c:choose>
          <c:when test="${area > 0}">${areaMap[area]} 지역에 즐겨찾기한 관광지가 없습니다. <a href="${ctx}/favorite/list">전체 보기</a></c:when>
          <c:otherwise>즐겨찾기한 관광지가 없습니다. <a href="${ctx}/attraction/list">관광지 둘러보기</a></c:otherwise>
        </c:choose>
      </p>
    </div>
  </c:when>
  <c:otherwise>
    <div class="row row-cols-1 row-cols-sm-2 row-cols-lg-4 g-3">
      <c:forEach var="item" items="${list}" varStatus="fst">
        <div class="col scroll-target" id="fav-${item.contentId}">
          <%@ include file="/WEB-INF/views/common/card.jspf" %>
          <form action="${ctx}/favorite/toggle" method="post" class="mt-1">
            <input type="hidden" name="contentId" value="${item.contentId}">
            <input type="hidden" name="returnTo" value="list">
            <input type="hidden" name="area" value="${area}"><%-- 해제 후에도 지역 필터 유지 --%>
            <%-- 해제하면 이 카드가 없어지므로, 바로 다음(마지막이면 앞) 카드 위치로 돌아옴 --%>
            <c:set var="nearFav" value="${fst.last ? (fst.first ? null : list[fst.index - 1]) : list[fst.index + 1]}"/>
            <c:if test="${not empty nearFav}"><input type="hidden" name="anchor" value="fav-${nearFav.contentId}"></c:if>
            <button class="btn btn-sm btn-outline-danger w-100"><i class="bi bi-heartbreak"></i> 즐겨찾기 해제</button>
          </form>
        </div>
      </c:forEach>
    </div>
  </c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
