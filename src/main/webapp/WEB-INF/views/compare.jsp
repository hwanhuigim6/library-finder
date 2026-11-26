<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="비교 결과"/>
<c:set var="activeNav" value="wishlist"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%-- 화면 3 (PLAN.md 4장). DB만 읽어 그린다. 정보나루에서 온 글자(책·도서관 정보)는 c:out / fn:escapeXml로만 출력한다. --%>

<c:if test="${not empty flash}">
  <div class="alert alert-${flash.level}" role="alert"><c:out value="${flash.message}"/></div>
</c:if>
<c:if test="${not empty dbError}">
  <div class="alert alert-danger" role="alert"><c:out value="${dbError}"/></div>
</c:if>

<c:choose>
<c:when test="${not empty errors}">
  <h1 class="h3 mb-3">비교 결과</h1>
  <div class="alert alert-warning" role="alert">
    <strong>비교 조건이 올바르지 않습니다.</strong>
    <ul class="mb-0 mt-1">
      <c:forEach items="${errors}" var="e"><li><c:out value="${e}"/></li></c:forEach>
    </ul>
  </div>
  <a class="btn btn-primary" href="${ctx}/wishlist">관심 목록에서 다시 고르기</a>
</c:when>

<c:when test="${not empty view}">
  <c:set var="s" value="${selection}"/>

  <div class="d-flex flex-wrap justify-content-between align-items-baseline gap-2 mb-3">
    <h1 class="h3 mb-0"><c:out value="${regionLabel}"/>에서 ${view.total}권 비교</h1>
    <a href="${fn:escapeXml(wishlistUrl)}">← 관심 목록 (고른 책·지역 그대로)</a>
  </div>

  <%-- 수집 현황: 책마다 상태 4가지 (PLAN.md 8장) --%>
  <section class="card mb-4" aria-labelledby="fetchTitle">
    <div class="card-body">
      <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
        <h2 class="h5 mb-0" id="fetchTitle">수집 현황</h2>
        <form method="post" action="${ctx}/collect" class="m-0">
          <c:forEach items="${s.isbns}" var="i"><input type="hidden" name="isbn" value="${fn:escapeXml(i)}"></c:forEach>
          <input type="hidden" name="region" value="${fn:escapeXml(s.region)}">
          <input type="hidden" name="dtl" value="${fn:escapeXml(s.dtl)}">
          <input type="hidden" name="min" value="${view.min}">
          <c:choose>
            <c:when test="${view.nothingCollected()}">
              <button type="submit" class="btn btn-primary">지금 수집하기</button>
            </c:when>
            <c:otherwise>
              <button type="submit" name="force" value="all" class="btn btn-sm btn-outline-secondary">모두 다시 수집</button>
            </c:otherwise>
          </c:choose>
        </form>
      </div>

      <%-- 휴대폰 폭에서도 읽히도록 표 대신 줄바꿈되는 목록으로 그린다 --%>
      <ul class="list-unstyled mb-0">
        <c:forEach items="${view.books}" var="b">
          <li class="d-flex flex-wrap align-items-start gap-2 py-2 border-top" id="fetch-${fn:escapeXml(b.book.isbn13)}">
            <div class="flex-grow-1" style="min-width:0;flex-basis:14rem">
              <div>
                <c:out value="${b.book.title}"/>
                <c:if test="${not empty b.book.vol}"><span class="text-body-secondary small">(<c:out value="${b.book.vol}"/>)</span></c:if>
              </div>
              <div class="small text-body-secondary"><c:out value="${b.book.publisher}"/> · <c:out value="${b.book.isbn13}"/></div>
              <div class="small mt-1 d-flex flex-wrap align-items-center gap-2">
                <span class="badge text-bg-${b.status.badge}"><c:out value="${b.status.label}"/></span>
                <c:if test="${b.status.hasUsableData()}"><span>소장 도서관 <strong>${b.libraryCount}곳</strong></span></c:if>
                <c:if test="${not empty b.succeededAtText()}">
                  <span class="text-body-secondary"><c:out value="${b.succeededAtText()}"/> 수집</span>
                </c:if>
              </div>
              <c:if test="${not empty b.lastError()}">
                <div class="small text-danger">마지막 시도 <c:out value="${b.lastAttemptAtText()}"/> 실패: <c:out value="${b.lastError()}"/></div>
              </c:if>
            </div>
            <c:if test="${not view.nothingCollected()}">
              <form method="post" action="${ctx}/collect" class="m-0 flex-shrink-0">
                <c:forEach items="${s.isbns}" var="i"><input type="hidden" name="isbn" value="${fn:escapeXml(i)}"></c:forEach>
                <input type="hidden" name="region" value="${fn:escapeXml(s.region)}">
                <input type="hidden" name="dtl" value="${fn:escapeXml(s.dtl)}">
                <input type="hidden" name="min" value="${view.min}">
                <button type="submit" name="force" value="${fn:escapeXml(b.book.isbn13)}"
                        class="btn btn-sm btn-outline-secondary text-nowrap">다시 수집</button>
              </form>
            </c:if>
          </li>
        </c:forEach>
      </ul>

      <c:if test="${view.unknownCount > 0 and not view.nothingCollected()}">
        <p class="small text-danger mt-2 mb-0">
          ${view.unknownCount}권은 소장 정보를 확인하지 못했습니다. 이 책은 어느 도서관에서도 "없음"으로 세지 않고
          아래에 "확인 불가"로 따로 표시합니다. [다시 수집]으로 다시 시도할 수 있습니다.
        </p>
      </c:if>
    </div>
  </section>

  <%-- 도서관 목록 (집계: CompareDao.aggregateSql) --%>
  <section aria-labelledby="libTitle">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
      <h2 class="h5 mb-0" id="libTitle">
        함께 소장한 도서관 <span class="text-body-secondary fw-normal">${fn:length(view.libraries)}곳</span>
      </h2>
      <form method="get" action="${ctx}/compare" class="d-flex align-items-center gap-2 m-0">
        <c:forEach items="${s.isbns}" var="i"><input type="hidden" name="isbn" value="${fn:escapeXml(i)}"></c:forEach>
        <input type="hidden" name="region" value="${fn:escapeXml(s.region)}">
        <c:if test="${not empty s.dtl}"><input type="hidden" name="dtl" value="${fn:escapeXml(s.dtl)}"></c:if>
        <label for="min" class="small text-nowrap">최소</label>
        <select id="min" name="min" class="form-select form-select-sm" style="width:auto" onchange="this.form.submit()">
          <c:forEach items="${minOptions}" var="m">
            <option value="${m}" ${m == view.min ? 'selected' : ''}>${m}권 이상</option>
          </c:forEach>
        </select>
        <noscript><button type="submit" class="btn btn-sm btn-outline-secondary">적용</button></noscript>
      </form>
    </div>

    <c:choose>
      <c:when test="${view.nothingCollected()}">
        <div class="alert alert-secondary" role="status">
          이 지역으로는 아직 수집하지 않았습니다. 위의 [지금 수집하기]를 누르면 책마다 정보나루에서 소장 도서관을 모읍니다.
        </div>
      </c:when>
      <c:when test="${view.usableCount() == 0}">
        <div class="alert alert-danger" role="status">
          선택한 책 모두 소장 정보를 확인하지 못해 도서관을 셀 수 없습니다. 소장 도서관이 0곳이라는 뜻은 아닙니다.
        </div>
      </c:when>
      <c:when test="${empty view.libraries and view.min == 1}">
        <div class="alert alert-secondary" role="status">
          <c:out value="${regionLabel}"/>에는 선택한 책을 소장한 도서관이 없습니다 (정보나루 응답 정상, 0곳).
          세부지역을 넓혀 보세요.
        </div>
      </c:when>
      <c:when test="${empty view.libraries}">
        <div class="alert alert-secondary" role="status">
          ${view.min}권 이상 함께 소장한 도서관이 없습니다. 최소 권수를 낮춰 보세요.
        </div>
      </c:when>
      <c:otherwise>
        <%-- [대출 상태 보기] 버튼들이 한 폼을 함께 쓴다 (누른 버튼의 libCode만 전송). 비교 조건은 숨은 값으로 한 번만 둔다. --%>
        <form method="post" action="${ctx}/loan-check" class="m-0">
        <c:forEach items="${s.isbns}" var="i"><input type="hidden" name="isbn" value="${fn:escapeXml(i)}"></c:forEach>
        <input type="hidden" name="region" value="${fn:escapeXml(s.region)}">
        <input type="hidden" name="dtl" value="${fn:escapeXml(s.dtl)}">
        <input type="hidden" name="min" value="${view.min}">
        <ul class="list-group">
          <c:forEach items="${view.libraries}" var="r">
            <c:set var="lib" value="${r.library}"/>
            <li class="list-group-item py-3" id="lib-${fn:escapeXml(lib.libCode)}">
              <div class="d-flex justify-content-between align-items-start gap-3">
                <div style="min-width:0">
                  <h3 class="h6 mb-1"><c:out value="${lib.libName}"/></h3>
                  <div class="mb-2">
                    선택한 ${view.total}권 중 <strong>${r.heldCount}권 소장</strong>
                    <c:if test="${view.unknownCount > 0}"><span class="text-danger"> · ${view.unknownCount}권 확인 불가</span></c:if>
                  </div>
                </div>
                <div class="text-end flex-shrink-0">
                  <span class="fs-4 fw-semibold">${r.heldCount}</span><span class="text-body-secondary">/${view.total}</span>
                </div>
              </div>

              <div class="d-flex flex-wrap gap-1 mb-2">
                <c:forEach items="${r.held}" var="hb">
                  <span class="badge rounded-pill bg-success-subtle text-success-emphasis border border-success-subtle fw-normal text-wrap text-start">
                    <c:out value="${hb.title}"/>
                  </span>
                </c:forEach>
              </div>
              <c:if test="${not empty r.missing}">
                <div class="small text-body-secondary mb-2">없음:
                  <c:forEach items="${r.missing}" var="mb" varStatus="st"><c:out value="${mb.title}"/><c:if test="${not st.last}">, </c:if></c:forEach>
                </div>
              </c:if>

              <div class="small">
                <c:out value="${empty lib.address ? '주소 정보 없음' : lib.address}"/>
                <c:if test="${not empty lib.tel}"> · <c:out value="${lib.tel}"/></c:if>
                <c:if test="${not empty r.homepageUrl}">
                  · <a href="${fn:escapeXml(r.homepageUrl)}" target="_blank" rel="noopener noreferrer">홈페이지</a>
                </c:if>
              </div>
              <c:if test="${not empty lib.closed}">
                <div class="small text-body-secondary">휴관일: <c:out value="${lib.closed}"/></div>
              </c:if>

              <c:choose>
                <c:when test="${r.open}">
                  <%-- 펼친 도서관: 저장된 loan_check만 읽어 그린다 (조회는 POST /loan-check가 했다) --%>
                  <div class="border rounded mt-2 p-2 bg-body-tertiary" id="loan-${fn:escapeXml(lib.libCode)}">
                    <div class="d-flex justify-content-between align-items-center mb-1">
                      <strong class="small">소장한 책의 대출 상태</strong>
                      <a class="small" href="${fn:escapeXml(compareUrl)}#lib-${fn:escapeXml(lib.libCode)}">닫기</a>
                    </div>
                    <c:forEach items="${r.loans}" var="lr">
                      <div class="py-1 border-top" data-loan-isbn="${fn:escapeXml(lr.book.isbn13)}">
                        <div class="d-flex flex-wrap align-items-center gap-2">
                          <span><c:out value="${lr.book.title}"/></span>
                          <span class="badge text-bg-${lr.status.badge}" data-loan-status="${lr.status}"><c:out value="${lr.status.label}"/></span>
                        </div>
                        <div class="small text-body-secondary">
                          <c:if test="${not empty lr.check and not empty lr.check.checkedAt()}">
                            대출 가능 여부: <span data-basis="${lr.check.basisDateText()}"><c:out value="${lr.check.basisDateText()}"/></span> 기준
                            (정보나루, 조회일 전날 상태) · 조회 <c:out value="${lr.check.checkedAtText()}"/> ·
                          </c:if>
                          소장 정보: <c:out value="${lr.collectedAtText}"/> 수집
                        </div>
                        <c:if test="${lr.status == 'MISMATCH'}">
                          <div class="small text-warning-emphasis">
                            수집한 소장 목록에는 있지만, 대출 상태 조회에서는 이 도서관이 소장하지 않는다고 나왔습니다.
                            위의 소장 권수는 수집 데이터 기준이라 바꾸지 않았습니다.
                          </div>
                        </c:if>
                        <c:if test="${not empty lr.check and not empty lr.check.lastError()}">
                          <div class="small text-danger">
                            <c:if test="${lr.stale()}">최신 조회 실패 — 위는 이전 조회 결과입니다. </c:if>
                            <c:out value="${lr.check.lastAttemptAtText()}"/> 실패: <c:out value="${lr.check.lastError()}"/>
                          </div>
                        </c:if>
                      </div>
                    </c:forEach>
                  </div>
                </c:when>
                <c:otherwise>
                  <button type="submit" name="libCode" value="${fn:escapeXml(lib.libCode)}"
                          class="btn btn-sm btn-outline-primary mt-2">대출 상태 보기</button>
                </c:otherwise>
              </c:choose>
            </li>
          </c:forEach>
        </ul>
        </form>
      </c:otherwise>
    </c:choose>
  </section>

  <p class="small text-body-secondary mt-4 mb-0">
    소장 정보: 도서관 정보나루 「도서 소장 도서관 조회」. 책마다 위 수집 현황의 시각에 받은 데이터이고, 같은 지역은 7일 동안 다시 받지 않습니다.
    [대출 상태 보기]는 그 도서관이 소장한 책만 정보나루 「도서관별 도서 소장여부 및 대출 가능여부」로 조회하며, 대출 가능 여부는 조회일 전날 기준입니다.
  </p>
</c:when>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
