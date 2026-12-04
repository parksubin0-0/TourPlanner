<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="통계" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<h3 class="fw-bold mb-1"><i class="bi bi-bar-chart-fill"></i> 수집 데이터 통계</h3>
<p class="text-muted">데이터베이스에 저장된 관광지 <strong>${totalCount}</strong>곳을 분석한 결과입니다.</p>

<div class="row g-4">
  <div class="col-lg-6">
    <div class="card shadow-sm h-100">
      <div class="card-header fw-bold">지역별 관광지 수</div>
      <div class="card-body">
        <c:if test="${empty areaStats}"><p class="text-muted small mb-0">데이터가 없습니다.</p></c:if>
        <c:forEach var="st" items="${areaStats}">
          <div class="d-flex align-items-center mb-2">
            <span class="small" style="width:60px">${st.label}</span>
            <div class="progress flex-grow-1 stat-bar">
              <div class="progress-bar" style="width:${st.percent}%">${st.count}</div>
            </div>
          </div>
        </c:forEach>
      </div>
    </div>
  </div>

  <div class="col-lg-6">
    <div class="card shadow-sm h-100">
      <div class="card-header fw-bold">유형별 관광지 수</div>
      <div class="card-body">
        <c:if test="${empty typeStats}"><p class="text-muted small mb-0">데이터가 없습니다.</p></c:if>
        <c:forEach var="st" items="${typeStats}">
          <div class="d-flex align-items-center mb-2">
            <span class="small" style="width:110px">${st.label}</span>
            <div class="progress flex-grow-1 stat-bar">
              <div class="progress-bar bg-success" style="width:${st.percent}%">${st.count}</div>
            </div>
          </div>
        </c:forEach>
      </div>
    </div>
  </div>

  <div class="col-lg-6">
    <div class="card shadow-sm h-100">
      <div class="card-header fw-bold">지역별 사진 보유율 (%)</div>
      <div class="card-body">
        <c:forEach var="st" items="${imageStats}">
          <div class="d-flex align-items-center mb-2">
            <span class="small" style="width:60px">${st.label}</span>
            <div class="progress flex-grow-1 stat-bar">
              <div class="progress-bar bg-warning" style="width:${st.percent}%"></div>
            </div>
            <span class="small text-end ms-2" style="width:44px">${st.count}%</span>
          </div>
        </c:forEach>
      </div>
    </div>
  </div>

  <div class="col-lg-6">
    <div class="card shadow-sm h-100">
      <div class="card-header fw-bold">즐겨찾기 TOP 10</div>
      <table class="table table-hover mb-0">
        <thead><tr><th>#</th><th>관광지</th><th>지역</th><th class="text-end">즐겨찾기</th></tr></thead>
        <tbody>
          <c:forEach var="a" items="${popularList}" varStatus="st">
            <tr>
              <td>${st.count}</td>
              <td><a href="${ctx}/attraction/detail?id=${a.contentId}" class="text-decoration-none"><c:out value="${a.title}"/></a></td>
              <td>${a.areaName}</td>
              <td class="text-end"><i class="bi bi-heart-fill text-danger"></i> ${a.favCount}</td>
            </tr>
          </c:forEach>
        </tbody>
      </table>
    </div>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
