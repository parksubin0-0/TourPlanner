<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="데이터 수집" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<h3 class="fw-bold mb-1"><i class="bi bi-cloud-download"></i> TourAPI 데이터 수집</h3>
<p class="text-muted">한국관광공사 TourAPI를 호출해 받은 JSON 데이터를 파싱하여 데이터베이스에 저장합니다. 이미 있는 관광지는 최신 정보로 갱신됩니다.</p>

<c:if test="${not keyConfigured}">
  <div class="alert alert-warning">
    <strong>API 서비스키가 설정되지 않았습니다.</strong>
    <code>src/main/resources/config.properties</code> 의 <code>tour.api.key</code> 에 공공데이터포털에서 발급받은 키를 입력한 뒤 서버를 재시작하세요.
  </div>
</c:if>
<c:if test="${not empty dbError}">
  <div class="alert alert-danger">DB 오류: <c:out value="${dbError}"/></div>
</c:if>

<div class="row g-4">
  <div class="col-lg-7">
    <div class="card shadow-sm">
      <div class="card-body">
        <form action="${ctx}/admin/collect" method="post" id="collectForm">
          <div class="mb-3">
            <label class="form-label fw-semibold">수집 방식</label><br>
            <div class="form-check form-check-inline">
              <input class="form-check-input" type="radio" name="mode" id="modeArea" value="area" checked>
              <label class="form-check-label" for="modeArea">지역기반 (areaBasedList2)</label>
            </div>
            <div class="form-check form-check-inline">
              <input class="form-check-input" type="radio" name="mode" id="modeKeyword" value="keyword">
              <label class="form-check-label" for="modeKeyword">키워드 검색 (searchKeyword2)</label>
            </div>
          </div>
          <div class="mb-3 d-none" id="keywordBox">
            <label class="form-label">키워드</label>
            <input type="text" name="keyword" class="form-control" placeholder="예: 해수욕장, 한옥마을">
          </div>
          <div class="row g-2 mb-3">
            <div class="col">
              <label class="form-label">지역</label>
              <select name="area" class="form-select">
                <option value="0">전국</option>
                <c:forEach var="e" items="${areaMap}"><option value="${e.key}">${e.value}</option></c:forEach>
              </select>
            </div>
            <div class="col">
              <label class="form-label">관광 유형</label>
              <select name="type" class="form-select">
                <c:forEach var="e" items="${typeMap}">
                  <option value="${e.key}" ${e.key == 12 ? 'selected' : ''}>${e.value}</option>
                </c:forEach>
              </select>
            </div>
            <div class="col">
              <label class="form-label">페이지 수 (×50건)</label>
              <select name="pages" class="form-select">
                <option>1</option><option selected>2</option><option>3</option><option>5</option><option>10</option>
              </select>
            </div>
          </div>
          <div class="mb-3">
            <label class="form-label">수집 정렬 (arrange)</label>
            <select name="arrange" class="form-select">
              <c:forEach var="e" items="${arrangeMap}">
                <option value="${e.key}">${e.value}</option>
              </c:forEach>
            </select>
            <div class="form-text">한 번에 최대 500건만 가져오므로, 어떤 순서로 가져올지 고를 수 있어요. "사진 있는 곳만"을 고르면 대표 사진이 있는 관광지만 수집합니다.</div>
          </div>
          <button class="btn btn-primary" id="collectBtn" ${keyConfigured ? '' : 'disabled'}>
            <i class="bi bi-cloud-download"></i> 수집 시작
          </button>
        </form>
      </div>
    </div>
  </div>

  <div class="col-lg-5">
    <div class="card shadow-sm">
      <div class="card-header fw-bold d-flex justify-content-between align-items-center">
        <span>현재 저장 현황 <span class="badge text-bg-primary">${totalCount}곳</span></span>
        <a href="${ctx}/admin/attractions" class="btn btn-sm btn-outline-secondary"><i class="bi bi-database-gear"></i> 데이터 관리</a>
      </div>
      <ul class="list-group list-group-flush">
        <c:forEach var="st" items="${areaStats}">
          <li class="list-group-item d-flex justify-content-between small">
            <span>${st.label}</span><span>${st.count}곳</span>
          </li>
        </c:forEach>
        <c:if test="${empty areaStats}">
          <li class="list-group-item small text-muted">저장된 데이터가 없습니다.</li>
        </c:if>
      </ul>
    </div>
  </div>
</div>

<script>
  // 수집 방식에 따라 키워드 입력칸 표시
  document.querySelectorAll('input[name=mode]').forEach(r => r.addEventListener('change', () => {
    document.getElementById('keywordBox').classList.toggle('d-none', !document.getElementById('modeKeyword').checked);
  }));
  // 수집 중 중복 클릭 방지
  document.getElementById('collectForm').addEventListener('submit', () => {
    const b = document.getElementById('collectBtn');
    b.disabled = true;
    b.innerHTML = '<span class="spinner-border spinner-border-sm"></span> 수집 중...';
  });
</script>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
