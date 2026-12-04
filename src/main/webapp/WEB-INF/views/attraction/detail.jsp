<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="${a.title}" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<nav aria-label="breadcrumb">
  <ol class="breadcrumb">
    <li class="breadcrumb-item"><a href="${ctx}/attraction/list">관광지 검색</a></li>
    <li class="breadcrumb-item"><a href="${ctx}/attraction/list?area=${a.areaCode}">${a.areaName}</a></li>
    <li class="breadcrumb-item active"><c:out value="${a.title}"/></li>
  </ol>
</nav>

<div class="row g-4">
  <%-- 왼쪽: 사진 + 개요 --%>
  <div class="col-lg-7">
    <c:choose>
      <c:when test="${not empty a.firstImage}">
        <img src="${fn:escapeXml(a.firstImage)}" class="detail-image shadow-sm" alt="${fn:escapeXml(a.title)}">
      </c:when>
      <c:otherwise>
        <div class="no-image detail-placeholder"><i class="bi bi-image"></i></div>
      </c:otherwise>
    </c:choose>

    <h4 class="section-title mt-4">소개</h4>
    <c:if test="${not empty apiError}">
      <div class="alert alert-warning small">상세 정보를 불러오지 못했습니다: <c:out value="${apiError}"/></div>
    </c:if>
    <p class="overview"><c:out value="${empty a.overview ? '등록된 소개글이 없습니다.' : a.overview}"/></p>

    <%-- 소개정보(detailIntro2): 유형별 이용시간 · 쉬는 날 · 주차 · 요금 등 --%>
    <c:if test="${not empty a.introRows}">
      <h4 class="section-title mt-4">이용 안내</h4>
      <table class="table table-sm intro-table">
        <c:forEach var="row" items="${a.introRows}">
          <tr><th class="text-nowrap"><c:out value="${row[0]}"/></th><td class="overview"><c:out value="${row[1]}"/></td></tr>
        </c:forEach>
      </table>
    </c:if>
  </div>

  <%-- 오른쪽: 기본 정보 + 즐겨찾기 + 일정 추가 --%>
  <div class="col-lg-5">
    <div class="card shadow-sm mb-3">
      <div class="card-body">
        <span class="badge text-bg-primary">${a.areaName}</span>
        <span class="badge text-bg-secondary">${a.typeName}</span>
        <h3 class="fw-bold mt-2"><c:out value="${a.title}"/></h3>

        <table class="table table-sm mt-3 mb-3">
          <tr><th class="text-nowrap" style="width:90px">주소</th><td><c:out value="${a.fullAddress}"/></td></tr>
          <c:if test="${not empty a.eventPeriod}">
            <tr><th>행사 기간</th><td>${a.eventPeriod}</td></tr>
          </c:if>
          <c:if test="${not empty a.catName}">
            <tr><th>분류</th><td>${a.catName}</td></tr>
          </c:if>
          <c:if test="${not empty a.tel}">
            <tr><th>전화</th><td><c:out value="${a.tel}"/></td></tr>
          </c:if>
          <c:if test="${fn:startsWith(a.homepage, 'http')}">
            <tr><th>홈페이지</th><td><a href="${fn:escapeXml(a.homepage)}" target="_blank" rel="noopener">바로가기 <i class="bi bi-box-arrow-up-right"></i></a></td></tr>
          </c:if>
          <tr><th>정보 수정일</th><td>${a.modifiedDate}</td></tr>
          <tr><th>즐겨찾기</th><td><i class="bi bi-heart-fill text-danger"></i> ${a.favCount}명</td></tr>
        </table>

        <div class="d-flex gap-2">
          <form action="${ctx}/favorite/toggle" method="post">
            <input type="hidden" name="contentId" value="${a.contentId}">
            <c:choose>
              <c:when test="${isFavorite}">
                <button class="btn btn-danger"><i class="bi bi-heart-fill"></i> 즐겨찾기 해제</button>
              </c:when>
              <c:otherwise>
                <button class="btn btn-outline-danger"><i class="bi bi-heart"></i> 즐겨찾기</button>
              </c:otherwise>
            </c:choose>
          </form>
          <c:if test="${a.hasLocation}">
            <a class="btn btn-outline-success" target="_blank" rel="noopener"
               href="https://map.kakao.com/link/map/${fn:escapeXml(a.title)},${a.mapy},${a.mapx}">
              <i class="bi bi-map"></i> 지도에서 보기</a>
          </c:if>
        </div>
      </div>
    </div>

    <div class="card shadow-sm">
      <div class="card-header fw-bold"><i class="bi bi-calendar-plus"></i> 내 여행 일정에 추가</div>
      <div class="card-body">
        <c:choose>
          <c:when test="${empty sessionScope.loginMember}">
            <c:url var="loginUrl" value="/member/login">
              <c:param name="redirect" value="${ctx}/attraction/detail?id=${a.contentId}"/>
            </c:url>
            <p class="mb-0 small"><a href="${loginUrl}">로그인</a> 후 이용할 수 있습니다.</p>
          </c:when>
          <c:when test="${empty mySchedules}">
            <p class="mb-0 small">아직 만든 일정이 없습니다. <a href="${ctx}/schedule/list">새 일정 만들기</a></p>
          </c:when>
          <c:otherwise>
            <form action="${ctx}/schedule/item/add" method="post">
              <input type="hidden" name="contentId" value="${a.contentId}">
              <input type="hidden" name="returnTo" value="attraction">
              <div class="mb-2">
                <select name="scheduleId" id="scheduleSel" class="form-select" required>
                  <c:forEach var="s" items="${mySchedules}">
                    <option value="${s.id}" data-start="${s.startDate}" data-end="${s.endDate}">
                      <c:out value="${s.title}"/> (${s.startDate} ~ ${s.endDate})
                    </option>
                  </c:forEach>
                </select>
              </div>
              <div class="mb-2">
                <input type="date" name="visitDate" id="visitDate" class="form-control" required>
              </div>
              <div class="mb-2">
                <input type="text" name="memo" class="form-control" maxlength="255" placeholder="메모 (예: 오전 10시 입장)">
              </div>
              <button class="btn btn-primary w-100">일정에 추가</button>
            </form>
            <script>
              // 선택한 일정의 기간 안에서만 날짜를 고를 수 있게 제한
              (function () {
                const sel = document.getElementById('scheduleSel');
                const date = document.getElementById('visitDate');
                function sync() {
                  const opt = sel.options[sel.selectedIndex];
                  date.min = opt.dataset.start;
                  date.max = opt.dataset.end;
                  if (!date.value || date.value < date.min || date.value > date.max) date.value = date.min;
                }
                sel.addEventListener('change', sync);
                sync();
              })();
            </script>
          </c:otherwise>
        </c:choose>
      </div>
    </div>
  </div>
</div>

<%-- 주변 추천: 이 관광지 좌표 기준 반경 N km 안을 가까운 순으로 --%>
<c:if test="${a.hasLocation}">
  <h4 class="section-title mt-5 mb-3">주변 ${nearbyKm}km 안의 관광지 <small class="text-muted fs-6 fw-normal">가까운 순</small></h4>
  <c:choose>
    <c:when test="${empty nearSpots}"><p class="text-muted small">반경 안에 수집된 관광지가 없습니다.</p></c:when>
    <c:otherwise>
      <div class="row row-cols-1 row-cols-sm-2 row-cols-lg-3 row-cols-xl-6 g-3">
        <c:forEach var="item" items="${nearSpots}">
          <div class="col"><%@ include file="/WEB-INF/views/common/card.jspf" %></div>
        </c:forEach>
      </div>
    </c:otherwise>
  </c:choose>

  <h4 class="section-title mt-5 mb-3">주변 ${nearbyKm}km 안의 맛집 <small class="text-muted fs-6 fw-normal">가까운 순</small></h4>
  <c:choose>
    <c:when test="${empty nearFoods}"><p class="text-muted small">반경 안에 수집된 음식점이 없습니다. (데이터 수집에서 유형을 "음식점"으로 수집하면 나타나요)</p></c:when>
    <c:otherwise>
      <div class="row row-cols-1 row-cols-sm-2 row-cols-lg-3 row-cols-xl-6 g-3">
        <c:forEach var="item" items="${nearFoods}">
          <div class="col"><%@ include file="/WEB-INF/views/common/card.jspf" %></div>
        </c:forEach>
      </div>
    </c:otherwise>
  </c:choose>
</c:if>

<c:if test="${not empty similarList}">
  <h4 class="section-title mt-5 mb-3">${a.areaName}의 다른 ${a.typeName}</h4>
  <div class="row row-cols-1 row-cols-sm-2 row-cols-lg-4 g-3">
    <c:forEach var="item" items="${similarList}">
      <div class="col"><%@ include file="/WEB-INF/views/common/card.jspf" %></div>
    </c:forEach>
  </div>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
