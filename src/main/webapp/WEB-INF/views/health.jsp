<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="서비스 상태"/>
<c:set var="noindex" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%-- 운영자용 상태 화면 (메뉴에는 없다). 공개 주소에서도 열리므로 버전·비밀값·내부 주소는 보여 주지 않는다 (HealthServlet). --%>

<div class="lf-page-head">
  <div>
    <h1 class="lf-title">서비스 상태</h1>
    <p class="lf-sub">설정, 데이터베이스, 기본 데이터가 준비됐는지 확인합니다.</p>
  </div>
</div>

<div class="row justify-content-center">
  <div class="col-lg-8">
    <div class="lf-card lf-status-banner ${allOk ? 'is-ok' : 'is-bad'}" role="status" id="health-overall">
      <i class="bi ${allOk ? 'bi-check-circle-fill' : 'bi-exclamation-triangle-fill'}" aria-hidden="true"></i>
      <div>
        <div class="fw-bold">${allOk ? '정상 운영 중입니다' : '점검이 필요합니다'}</div>
        <div class="small text-body-secondary">${allOk ? '검색, 관심 목록, 도서관 찾기를 모두 쓸 수 있습니다.' : '아래에서 표시된 항목을 확인하세요.'}</div>
      </div>
    </div>

    <ul class="lf-card lf-checks">
      <li>
        <span class="lf-check-name">필수 설정</span>
        <c:choose>
          <c:when test="${empty missingEnv}"><span class="lf-badge lf-badge-success">${requiredCount}개 모두 있음</span></c:when>
          <c:otherwise>
            <span class="lf-badge lf-badge-danger">빠짐</span>
            <span class="lf-check-detail">서버 환경변수에 없는 설정:
              <c:forEach items="${missingEnv}" var="n" varStatus="s"><code><c:out value="${n}"/></code><c:if test="${not s.last}">, </c:if></c:forEach>
            </span>
          </c:otherwise>
        </c:choose>
      </li>

      <li>
        <span class="lf-check-name">데이터베이스</span>
        <c:choose>
          <c:when test="${dbOk}"><span class="lf-badge lf-badge-success">연결됨</span></c:when>
          <c:otherwise>
            <span class="lf-badge lf-badge-danger">연결 안 됨</span>
            <span class="lf-check-detail"><c:out value="${dbMessage}"/></span>
          </c:otherwise>
        </c:choose>
      </li>

      <c:if test="${dbOk}">
        <li>
          <span class="lf-check-name">테이블</span>
          <c:choose>
            <c:when test="${empty missingTables}"><span class="lf-badge lf-badge-success">${tableCount}개 모두 있음</span></c:when>
            <c:otherwise>
              <span class="lf-badge lf-badge-danger">빠짐</span>
              <span class="lf-check-detail">없는 테이블:
                <c:forEach items="${missingTables}" var="t" varStatus="s"><code><c:out value="${t}"/></code><c:if test="${not s.last}">, </c:if></c:forEach>
                — <code>sql/01_schema.sql</code>을 실행하세요.</span>
            </c:otherwise>
          </c:choose>
        </li>

        <c:if test="${needsVisitorMigration}">
          <li>
            <span class="lf-check-name">방문자별 관심 목록</span>
            <span class="lf-badge lf-badge-danger">옛 구조</span>
            <span class="lf-check-detail">관심 목록 테이블이 사용자 1명용입니다. root로 <code>sql/03_multi_visitor.sql</code>을 실행하세요.</span>
          </li>
        </c:if>

        <c:if test="${not empty regionProvinces}">
          <c:set var="regionOk" value="${regionProvinces == expectedProvinces and regionDistricts == expectedDistricts}"/>
          <li>
            <span class="lf-check-name">지역 코드</span>
            <span class="lf-badge ${regionOk ? 'lf-badge-success' : 'lf-badge-danger'}">광역 ${regionProvinces} · 세부지역 ${regionDistricts}</span>
            <c:if test="${not regionOk}">
              <span class="lf-check-detail">광역 ${expectedProvinces} · 세부지역 ${expectedDistricts}이어야 합니다. <code>sql/02_region_seed.sql</code>을 실행하세요.</span>
            </c:if>
          </li>
        </c:if>

        <c:if test="${not empty apiUsedToday}">
          <li>
            <span class="lf-check-name">오늘 정보나루 호출</span>
            <span class="lf-badge ${apiUsedToday < apiCap ? 'lf-badge-secondary' : 'lf-badge-warning'} lf-num">${apiUsedToday} / ${apiCap}회</span>
            <c:if test="${apiUsedToday >= apiCap}">
              <span class="lf-check-detail">오늘 상한에 닿아 새 검색·수집·대출 조회는 내일 0시(한국 시간)부터 다시 됩니다. 이미 모은 결과는 계속 볼 수 있습니다.</span>
            </c:if>
          </li>
        </c:if>
      </c:if>
    </ul>

    <c:if test="${baseUrlCustom}">
      <p class="small text-body-secondary mt-3 mb-0">정보나루 주소를 <code>D4L_BASE_URL</code>로 바꿔 쓰는 중입니다 (시험용).</p>
    </c:if>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
