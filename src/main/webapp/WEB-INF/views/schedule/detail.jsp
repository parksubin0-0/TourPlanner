<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="${s.title}" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<a href="${ctx}/schedule/list" class="btn btn-sm btn-link px-0 mb-2"><i class="bi bi-arrow-left"></i> 일정 목록</a>

<div class="card shadow-sm mb-4">
  <div class="card-body">
    <div class="d-flex justify-content-between align-items-start gap-2">
      <h3 class="fw-bold mb-1"><c:out value="${s.title}"/></h3>
      <button type="button" class="btn btn-sm btn-outline-secondary text-nowrap" data-bs-toggle="modal" data-bs-target="#editScheduleModal">
        <i class="bi bi-pencil"></i> 일정 수정
      </button>
    </div>
    <p class="text-muted mb-2">
      <i class="bi bi-geo-alt"></i> ${s.areaName} ·
      <i class="bi bi-calendar"></i> ${s.startDate} ~ ${s.endDate} (${s.days - 1}박 ${s.days}일) ·
      방문지 ${s.itemCount}곳 · <span class="badge text-bg-light border">${s.status}</span>
      <c:if test="${totalKm != '0.0'}"> · <i class="bi bi-signpost-split"></i> 총 이동 ${totalKm}km (직선거리)</c:if>
    </p>
    <c:if test="${not empty s.memo}">
      <p class="mb-0 overview small memo-note"><c:out value="${s.memo}"/></p>
    </c:if>
  </div>
</div>

<div class="row g-4">
  <%-- 날짜별 일정 --%>
  <div class="col-lg-8">
    <c:forEach var="d" items="${days}">
      <%-- id: 처리 후 이 위치로 돌아오기 위한 표시(#day-2) --%>
      <div class="card shadow-sm mb-3 day-card scroll-target" id="day-${d.dayNo}">
        <div class="card-header d-flex justify-content-between align-items-center flex-wrap gap-1">
          <span><span class="day-label">${d.dayNo}일차</span>
            <span class="text-muted small ms-1">${d.date} (${d.dayOfWeek})</span></span>
          <c:if test="${not empty d.routeSummary}">
            <span class="small text-muted"><i class="bi bi-car-front"></i> 이동 ${d.routeSummary}</span>
          </c:if>
        </div>
        <ul class="list-group list-group-flush">
          <c:if test="${empty d.items}">
            <li class="list-group-item text-muted small">계획된 방문지가 없습니다.</li>
          </c:if>
          <c:forEach var="it" items="${d.items}" varStatus="st">
            <%-- 앞 방문지에서 이곳까지의 거리 / 예상 시간 --%>
            <c:if test="${not empty it.legText}">
              <li class="list-group-item leg-row small text-muted"><i class="bi bi-arrow-down"></i> ${it.legText}</li>
            </c:if>
            <li class="list-group-item d-flex align-items-center gap-3 scroll-target" id="item-${it.id}">
              <span class="badge rounded-pill text-bg-primary">${st.count}</span>
              <c:choose>
                <c:when test="${not empty it.firstImage}"><img src="${fn:escapeXml(it.firstImage)}" class="thumb" alt=""></c:when>
                <c:otherwise><span class="thumb no-image"><i class="bi bi-image"></i></span></c:otherwise>
              </c:choose>
              <div class="flex-grow-1">
                <a href="${ctx}/attraction/detail?id=${it.contentId}" class="fw-semibold text-decoration-none"><c:out value="${it.title}"/></a>
                <span class="badge text-bg-secondary ms-1">${it.typeName}</span>
                <div class="small text-muted"><c:out value="${it.addr1}"/></div>
                <c:if test="${not empty it.memo}"><div class="small"><i class="bi bi-chat-left-text"></i> <c:out value="${it.memo}"/></div></c:if>
              </div>
              <div class="btn-group btn-group-sm">
                <form action="${ctx}/schedule/item/move" method="post">
                  <input type="hidden" name="itemId" value="${it.id}"><input type="hidden" name="scheduleId" value="${s.id}">
                  <input type="hidden" name="dir" value="up">
                  <button class="btn btn-sm btn-outline-secondary" ${st.first ? 'disabled' : ''} title="위로"><i class="bi bi-arrow-up"></i></button>
                </form>
                <form action="${ctx}/schedule/item/move" method="post">
                  <input type="hidden" name="itemId" value="${it.id}"><input type="hidden" name="scheduleId" value="${s.id}">
                  <input type="hidden" name="dir" value="down">
                  <button class="btn btn-sm btn-outline-secondary" ${st.last ? 'disabled' : ''} title="아래로"><i class="bi bi-arrow-down"></i></button>
                </form>
                <%-- 방문 날짜 · 메모 수정 (모달에 현재 값을 채워서 띄움) --%>
                <button type="button" class="btn btn-sm btn-outline-secondary" title="날짜·메모 수정"
                        data-bs-toggle="modal" data-bs-target="#editItemModal"
                        data-item-id="${it.id}" data-visit-date="${it.visitDate}"
                        data-title="${fn:escapeXml(it.title)}" data-memo="${fn:escapeXml(it.memo)}">
                  <i class="bi bi-pencil"></i>
                </button>
                <form action="${ctx}/schedule/item/delete" method="post" onsubmit="return confirm('이 방문지를 일정에서 뺄까요?');">
                  <input type="hidden" name="itemId" value="${it.id}"><input type="hidden" name="scheduleId" value="${s.id}">
                  <input type="hidden" name="anchor" value="day-${d.dayNo}"><%-- 삭제 후 이 날 위치로 돌아옴 --%>
                  <button class="btn btn-sm btn-outline-danger" title="삭제"><i class="bi bi-x-lg"></i></button>
                </form>
              </div>
            </li>
          </c:forEach>
        </ul>
      </div>
    </c:forEach>
    <p class="small text-muted"><i class="bi bi-info-circle"></i> 이동 거리는 두 장소 사이 직선거리이고, 예상 시간은 도로 보정(×1.3)과 차량 평균 40km/h를 가정한 대략적인 값입니다.</p>
  </div>

  <div class="col-lg-4">
    <%-- 추천 관광지: 방문지가 있으면 방문지들의 중심에서 가까운 순, 없으면 인기순 --%>
    <div class="card shadow-sm mb-4">
      <div class="card-header fw-bold"><i class="bi bi-stars text-warning"></i> ${s.areaCode == 0 ? '추천 관광지' : s.areaName.concat(' 추천 관광지')}
        <div class="small fw-normal text-muted">${recommendByDistance ? '내 방문지들과 가까운 순' : '즐겨찾기 많은 순'}</div>
      </div>
      <ul class="list-group list-group-flush">
        <c:if test="${empty recommendList}">
          <li class="list-group-item small text-muted">아직 추천할 관광지가 없습니다.</li>
        </c:if>
        <c:forEach var="r" items="${recommendList}">
          <li class="list-group-item">
            <div class="d-flex gap-2 align-items-center mb-2">
              <c:choose>
                <c:when test="${not empty r.firstImage}"><img src="${fn:escapeXml(r.firstImage)}" class="thumb" alt=""></c:when>
                <c:otherwise><span class="thumb no-image"><i class="bi bi-image"></i></span></c:otherwise>
              </c:choose>
              <div>
                <a href="${ctx}/attraction/detail?id=${r.contentId}" class="small fw-semibold text-decoration-none"><c:out value="${r.title}"/></a>
                <div class="small text-muted">${r.typeName} · <i class="bi bi-heart-fill text-danger"></i> ${r.favCount}
                  <c:if test="${not empty r.distanceText}"> · <i class="bi bi-signpost-split"></i> ${r.distanceText}</c:if></div>
              </div>
            </div>
            <form action="${ctx}/schedule/item/add" method="post" class="input-group input-group-sm">
              <input type="hidden" name="scheduleId" value="${s.id}">
              <input type="hidden" name="contentId" value="${r.contentId}">
              <select name="visitDate" class="form-select">
                <c:forEach var="d" items="${days}">
                  <option value="${d.date}">${d.dayNo}일차 (${d.date})</option>
                </c:forEach>
              </select>
              <button class="btn btn-outline-primary">추가</button>
            </form>
          </li>
        </c:forEach>
      </ul>
      <div class="card-footer small">
        <a href="${ctx}/attraction/list?area=${s.areaCode}">더 많은 관광지 찾기 &raquo;</a>
      </div>
    </div>

    <%-- 여행 기간에 열리는 축제 · 행사 (searchFestival2) --%>
    <div class="card shadow-sm">
      <div class="card-header fw-bold"><i class="bi bi-balloon-heart text-danger"></i> 여행 기간에 열리는 축제 · 행사
        <div class="small fw-normal text-muted">${s.areaName} · ${s.startDate} ~ ${s.endDate}</div>
      </div>
      <ul class="list-group list-group-flush">
        <c:if test="${not empty festivalError}">
          <li class="list-group-item small text-warning">축제 정보를 불러오지 못했습니다: <c:out value="${festivalError}"/></li>
        </c:if>
        <c:if test="${empty festivalList and empty festivalError}">
          <li class="list-group-item small text-muted">이 기간에 열리는 축제·행사가 없습니다.</li>
        </c:if>
        <c:forEach var="f" items="${festivalList}">
          <li class="list-group-item">
            <div class="d-flex gap-2 align-items-center mb-2">
              <c:choose>
                <c:when test="${not empty f.firstImage}"><img src="${fn:escapeXml(f.firstImage)}" class="thumb" alt=""></c:when>
                <c:otherwise><span class="thumb no-image"><i class="bi bi-balloon"></i></span></c:otherwise>
              </c:choose>
              <div>
                <a href="${ctx}/attraction/detail?id=${f.contentId}" class="small fw-semibold text-decoration-none"><c:out value="${f.title}"/></a>
                <div class="small text-muted"><i class="bi bi-calendar-event"></i> ${f.eventPeriod}</div>
                <div class="small text-muted text-truncate" style="max-width:220px"><c:out value="${f.addr1}"/></div>
              </div>
            </div>
            <form action="${ctx}/schedule/item/add" method="post" class="input-group input-group-sm">
              <input type="hidden" name="scheduleId" value="${s.id}">
              <input type="hidden" name="contentId" value="${f.contentId}">
              <select name="visitDate" class="form-select">
                <%-- 축제 기간과 겹치는 날만 고를 수 있음 --%>
                <c:forEach var="d" items="${days}">
                  <c:if test="${!d.date.isBefore(f.eventStartDate) and !d.date.isAfter(f.eventEndDate)}">
                    <option value="${d.date}">${d.dayNo}일차 (${d.date})</option>
                  </c:if>
                </c:forEach>
              </select>
              <button class="btn btn-outline-primary">추가</button>
            </form>
          </li>
        </c:forEach>
      </ul>
    </div>
  </div>
</div>

<%-- 일정 수정 모달 --%>
<div class="modal fade" id="editScheduleModal" tabindex="-1">
  <div class="modal-dialog">
    <form class="modal-content" action="${ctx}/schedule/update" method="post">
      <div class="modal-header">
        <h5 class="modal-title">일정 수정</h5>
        <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
      </div>
      <div class="modal-body">
        <input type="hidden" name="id" value="${s.id}">
        <div class="mb-2">
          <label class="form-label small">제목</label>
          <input type="text" name="title" class="form-control" maxlength="100" required value="${fn:escapeXml(s.title)}">
        </div>
        <div class="mb-2">
          <label class="form-label small">여행 지역</label>
          <select name="area" class="form-select">
            <option value="0">지역 미지정</option>
            <c:forEach var="e" items="${areaMap}">
              <option value="${e.key}" ${s.areaCode == e.key ? 'selected' : ''}>${e.value}</option>
            </c:forEach>
          </select>
        </div>
        <div class="row g-2 mb-2">
          <div class="col">
            <label class="form-label small">시작일</label>
            <input type="date" name="startDate" id="editStart" class="form-control" value="${s.startDate}" required>
          </div>
          <div class="col">
            <label class="form-label small">종료일</label>
            <input type="date" name="endDate" id="editEnd" class="form-control" value="${s.endDate}" required>
          </div>
        </div>
        <div class="form-text mb-2"><i class="bi bi-info-circle"></i> 시작일을 바꾸면 방문지도 "N일차" 그대로 함께 옮겨집니다.</div>
        <div class="mb-2">
          <label class="form-label small">메모</label>
          <textarea name="memo" class="form-control" rows="3"><c:out value="${s.memo}"/></textarea>
        </div>
      </div>
      <div class="modal-footer">
        <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">취소</button>
        <button class="btn btn-primary">저장</button>
      </div>
    </form>
  </div>
</div>

<%-- 방문지 수정 모달 (날짜 이동 + 메모) --%>
<div class="modal fade" id="editItemModal" tabindex="-1">
  <div class="modal-dialog">
    <form class="modal-content" action="${ctx}/schedule/item/update" method="post">
      <div class="modal-header">
        <h5 class="modal-title">방문지 수정 · <span id="editItemTitle"></span></h5>
        <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
      </div>
      <div class="modal-body">
        <input type="hidden" name="itemId" id="editItemId">
        <div class="mb-2">
          <label class="form-label small">방문 날짜</label>
          <select name="visitDate" id="editItemDate" class="form-select">
            <c:forEach var="d" items="${days}">
              <option value="${d.date}">${d.dayNo}일차 (${d.date} ${d.dayOfWeek})</option>
            </c:forEach>
          </select>
          <div class="form-text">다른 날로 옮기면 그날의 마지막 순서로 들어갑니다.</div>
        </div>
        <div class="mb-2">
          <label class="form-label small">메모</label>
          <input type="text" name="memo" id="editItemMemo" class="form-control" maxlength="255" placeholder="예: 오전 10시 입장">
        </div>
      </div>
      <div class="modal-footer">
        <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">취소</button>
        <button class="btn btn-primary">저장</button>
      </div>
    </form>
  </div>
</div>

<script>
  // 방문지 수정 모달에 누른 방문지의 현재 값 채우기
  document.getElementById('editItemModal').addEventListener('show.bs.modal', e => {
    const b = e.relatedTarget.dataset;
    document.getElementById('editItemId').value = b.itemId;
    document.getElementById('editItemDate').value = b.visitDate;
    document.getElementById('editItemMemo').value = b.memo || '';
    document.getElementById('editItemTitle').textContent = b.title;
  });

  // 일정 수정: 종료일은 시작일 이후만
  const es = document.getElementById('editStart'), ee = document.getElementById('editEnd');
  es.addEventListener('change', () => { ee.min = es.value; if (ee.value < es.value) ee.value = es.value; });
  ee.min = es.value;
</script>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
