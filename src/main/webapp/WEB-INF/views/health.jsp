<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="상태 점검"/>
<c:set var="activeNav" value="health"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<h1 class="h3 mb-1">상태 점검 (0단계)</h1>
<p class="text-body-secondary mb-4">JSTL, 환경변수, DB 연결을 확인합니다. 비밀값은 표시하지 않고 설정 여부만 보여 줍니다.</p>

<div class="row g-3">
  <div class="col-lg-6">
    <div class="card h-100">
      <div class="card-body">
        <h2 class="h5">JSTL</h2>
        <c:set var="probe" value="<b>굵게 보이면 안 됨</b>"/>
        <p class="mb-1">c:out 출력: <code id="jstl-probe"><c:out value="${probe}"/></code></p>
        <p class="small text-body-secondary mb-0">태그가 글자 그대로 보이면 JSTL이 동작하고 HTML 이스케이프도 되는 것입니다.</p>
      </div>
    </div>
  </div>

  <div class="col-lg-6">
    <div class="card h-100">
      <div class="card-body">
        <h2 class="h5">환경변수</h2>
        <table class="table table-sm mb-2">
          <tbody>
          <c:forEach items="${env}" var="e">
            <tr>
              <td><code><c:out value="${e.key}"/></code></td>
              <td class="text-end">
                <c:choose>
                  <c:when test="${e.value}"><span class="badge text-bg-success">설정됨</span></c:when>
                  <c:otherwise><span class="badge text-bg-danger">없음</span></c:otherwise>
                </c:choose>
              </td>
            </tr>
          </c:forEach>
          </tbody>
        </table>
        <p class="small text-body-secondary mb-0">
          정보나루 주소: <code><c:out value="${baseUrl}"/></code>
          <c:if test="${baseUrlCustom}">(D4L_BASE_URL로 바꿈)</c:if>
        </p>
      </div>
    </div>
  </div>

  <div class="col-lg-6">
    <div class="card h-100">
      <div class="card-body">
        <h2 class="h5">DB</h2>
        <c:choose>
          <c:when test="${dbOk}">
            <p class="mb-1"><span class="badge text-bg-success">연결됨</span> MySQL <c:out value="${dbVersion}"/></p>
            <c:choose>
              <c:when test="${empty missingTables}">
                <p class="mb-0">필요한 테이블 8개가 모두 있습니다.</p>
              </c:when>
              <c:otherwise>
                <p class="mb-0 text-danger">없는 테이블:
                  <c:forEach items="${missingTables}" var="t" varStatus="s"><code><c:out value="${t}"/></code><c:if test="${not s.last}">, </c:if></c:forEach>
                  — <code>sql/01_schema.sql</code>을 실행하세요.</p>
              </c:otherwise>
            </c:choose>
            <c:if test="${needsVisitorMigration}">
              <p class="mb-0 mt-1 text-danger">관심 목록 테이블이 옛 모양(사용자 1명)입니다 — root로 <code>sql/03_multi_visitor.sql</code>을 실행하세요.</p>
            </c:if>
            <c:if test="${not empty apiUsedToday}">
              <p class="mb-0 mt-1">오늘 정보나루 호출: ${apiUsedToday} / ${apiCap}회 <span class="text-body-secondary small">(하루 상한 D4L_DAILY_CAP)</span></p>
            </c:if>
            <c:if test="${not empty regionProvinces}">
              <p class="mb-0 mt-1 ${regionProvinces == 17 and regionDistricts == 264 ? '' : 'text-danger'}">
                지역 코드표: 광역 ${regionProvinces}개 · 세부지역 ${regionDistricts}개
                <c:if test="${regionProvinces != 17 or regionDistricts != 264}">
                  (기대값 17 · 264 — <code>sql/02_region_seed.sql</code>을 실행하세요)
                </c:if>
              </p>
            </c:if>
          </c:when>
          <c:otherwise>
            <p class="mb-0"><span class="badge text-bg-danger">연결 안 됨</span> <c:out value="${dbMessage}"/></p>
          </c:otherwise>
        </c:choose>
      </div>
    </div>
  </div>

  <div class="col-lg-6">
    <div class="card h-100">
      <div class="card-body">
        <h2 class="h5">실행 환경</h2>
        <p class="mb-1">Java <c:out value="${javaVersion}"/></p>
        <p class="mb-0"><c:out value="${serverInfo}"/></p>
      </div>
    </div>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
