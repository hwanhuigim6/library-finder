<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="도서관 찾기 결과"/>
<c:set var="activeNav" value="wishlist"/>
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
  <div class="lf-page-head"><h1 class="lf-title">도서관 찾기 결과</h1></div>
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

  <a class="lf-back" href="${fn:escapeXml(wishlistUrl)}"><i class="bi bi-arrow-left" aria-hidden="true"></i>관심 목록 (고른 책·지역 그대로)</a>
  <div class="lf-page-head">
    <div>
      <div class="lf-eyebrow"><i class="bi bi-geo-alt-fill" aria-hidden="true"></i>도서관 찾기 결과</div>
      <h1 class="lf-title"><c:out value="${regionLabel}"/>에서 ${view.total}권 비교</h1>
    </div>
  </div>

  <%-- 한눈에 보기: 목록은 소장 권수가 많은 순이라 첫 도서관이 최대값이다 (CompareDao.aggregateSql) --%>
  <c:if test="${not empty view.libraries}">
    <c:set var="allCount" value="${0}"/>
    <c:forEach items="${view.libraries}" var="r">
      <c:if test="${r.heldCount == view.total}"><c:set var="allCount" value="${allCount + 1}"/></c:if>
    </c:forEach>
    <div class="lf-stats">
      <div class="lf-card lf-stat">
        <div class="lf-stat-label">${view.min}권 이상 가진 도서관</div>
        <div class="lf-stat-value">${fn:length(view.libraries)}<small>곳</small></div>
      </div>
      <div class="lf-card lf-stat">
        <div class="lf-stat-label">한 곳에서 최대</div>
        <div class="lf-stat-value">${view.libraries[0].heldCount}<small>/ ${view.total}권</small></div>
      </div>
      <div class="lf-card lf-stat">
        <div class="lf-stat-label">모두 가진 도서관</div>
        <div class="lf-stat-value">${allCount}<small>곳</small></div>
      </div>
    </div>
  </c:if>

  <%-- 수집 현황: 책마다 상태 4가지 (PLAN.md 8장). 모두 정상이면 접어 두고, 문제가 있으면 펼친다. --%>
  <c:set var="okCount" value="${0}"/>
  <c:set var="staleCount" value="${0}"/>
  <c:set var="notCollectedCount" value="${0}"/>
  <c:forEach items="${view.books}" var="b">
    <c:if test="${b.status == 'OK'}"><c:set var="okCount" value="${okCount + 1}"/></c:if>
    <c:if test="${b.status == 'STALE'}"><c:set var="staleCount" value="${staleCount + 1}"/></c:if>
    <c:if test="${b.status == 'NOT_COLLECTED'}"><c:set var="notCollectedCount" value="${notCollectedCount + 1}"/></c:if>
  </c:forEach>
  <details class="lf-card lf-fetch" ${okCount == view.total ? '' : 'open'}>
    <summary>
      <h2 class="lf-section-title" id="fetchTitle">책별 수집 현황</h2>
      <span class="small text-body-secondary">
        정상 ${okCount}권<c:if test="${staleCount > 0}"> · 예전 데이터 ${staleCount}권</c:if><c:if
          test="${view.unknownCount > 0}"> · <span class="text-danger">확인 불가 ${view.unknownCount}권</span></c:if><c:if
          test="${notCollectedCount > 0}"> · 아직 수집 안 함 ${notCollectedCount}권</c:if>
      </span>
    </summary>
    <div class="lf-fetch-body">
      <c:if test="${not view.nothingCollected()}">
        <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 pb-2">
          <span class="small text-body-secondary">같은 지역은 7일 동안 다시 받지 않고 저장해 둔 결과를 씁니다.</span>
          <form method="post" action="${ctx}/collect" class="m-0">
            <c:forEach items="${s.isbns}" var="i"><input type="hidden" name="isbn" value="${fn:escapeXml(i)}"></c:forEach>
            <input type="hidden" name="region" value="${fn:escapeXml(s.region)}">
            <input type="hidden" name="dtl" value="${fn:escapeXml(s.dtl)}">
            <input type="hidden" name="min" value="${view.min}">
            <button type="submit" name="force" value="all" class="btn btn-sm btn-outline-secondary">
              <i class="bi bi-arrow-clockwise" aria-hidden="true"></i> 모두 다시 수집</button>
          </form>
        </div>
      </c:if>

      <c:forEach items="${view.books}" var="b">
        <div class="lf-fetch-row" id="fetch-${fn:escapeXml(b.book.isbn13)}">
          <div class="lf-fetch-book">
            <div class="fw-semibold">
              <c:out value="${b.book.title}"/>
              <c:if test="${not empty b.book.vol}"><span class="lf-vol"><c:out value="${b.book.vol}"/></span></c:if>
            </div>
            <div class="small text-body-secondary"><c:out value="${b.book.publisher}"/><c:if test="${not empty b.book.pubYear}"> · <c:out value="${b.book.pubYear}"/></c:if> · <span class="lf-num"><c:out value="${b.book.isbn13}"/></span></div>
            <c:if test="${not empty b.lastError()}">
              <div class="small text-danger mt-1">마지막 시도 <c:out value="${b.lastAttemptAtText()}"/> 실패: <c:out value="${b.lastError()}"/></div>
            </c:if>
          </div>
          <div class="d-flex flex-wrap align-items-center gap-2 small">
            <span class="lf-badge lf-badge-${b.status.badge}"><c:out value="${b.status.label}"/></span>
            <c:if test="${b.status.hasUsableData()}"><span>소장 도서관 <strong class="lf-num">${b.libraryCount}곳</strong></span></c:if>
            <c:if test="${not empty b.succeededAtText()}">
              <span class="text-body-secondary lf-num"><c:out value="${b.succeededAtText()}"/> 수집</span>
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
        </div>
      </c:forEach>

      <c:if test="${view.unknownCount > 0 and not view.nothingCollected()}">
        <p class="small text-danger mt-2 mb-0">
          ${view.unknownCount}권은 소장 정보를 확인하지 못했습니다. 이 책은 어느 도서관에서도 "없음"으로 세지 않고
          아래에 "확인 불가"로 따로 표시합니다. [다시 수집]으로 다시 시도할 수 있습니다.
        </p>
      </c:if>
    </div>
  </details>

  <%-- 도서관 목록 (집계: CompareDao.aggregateSql) --%>
  <section aria-labelledby="libTitle">
    <div class="lf-results-head">
      <h2 id="libTitle">함께 소장한 도서관 <span>${fn:length(view.libraries)}곳</span></h2>
      <c:if test="${not view.nothingCollected()}">
        <form method="get" action="${ctx}/compare" class="d-flex align-items-center gap-2 m-0">
          <c:forEach items="${s.isbns}" var="i"><input type="hidden" name="isbn" value="${fn:escapeXml(i)}"></c:forEach>
          <input type="hidden" name="region" value="${fn:escapeXml(s.region)}">
          <c:if test="${not empty s.dtl}"><input type="hidden" name="dtl" value="${fn:escapeXml(s.dtl)}"></c:if>
          <label for="min" class="small fw-semibold text-body-secondary text-nowrap">최소</label>
          <select id="min" name="min" class="form-select form-select-sm" style="width:auto" onchange="this.form.submit()">
            <c:forEach items="${minOptions}" var="m">
              <option value="${m}" ${m == view.min ? 'selected' : ''}>${m}권 이상</option>
            </c:forEach>
          </select>
          <noscript><button type="submit" class="btn btn-sm btn-outline-secondary">적용</button></noscript>
        </form>
      </c:if>
    </div>

    <c:choose>
      <c:when test="${view.nothingCollected()}">
        <div class="lf-card lf-empty" role="status">
          <div class="lf-empty-icon"><i class="bi bi-cloud-download" aria-hidden="true"></i></div>
          <h3 class="h5 fw-bold">이 지역으로는 아직 찾아보지 않았습니다</h3>
          <p>누르면 고른 책마다 정보나루에서 이 지역의 소장 도서관을 모읍니다. 몇 초 걸릴 수 있습니다.</p>
          <form method="post" action="${ctx}/collect" class="m-0">
            <c:forEach items="${s.isbns}" var="i"><input type="hidden" name="isbn" value="${fn:escapeXml(i)}"></c:forEach>
            <input type="hidden" name="region" value="${fn:escapeXml(s.region)}">
            <input type="hidden" name="dtl" value="${fn:escapeXml(s.dtl)}">
            <input type="hidden" name="min" value="${view.min}">
            <button type="submit" class="btn btn-primary btn-lg px-4">지금 수집하기</button>
          </form>
        </div>
      </c:when>
      <c:when test="${view.usableCount() == 0}">
        <div class="alert alert-danger" role="status">
          선택한 책 모두 소장 정보를 확인하지 못해 도서관을 셀 수 없습니다. 소장 도서관이 0곳이라는 뜻은 아닙니다.
        </div>
      </c:when>
      <c:when test="${empty view.libraries and view.min == 1}">
        <div class="lf-card lf-empty" role="status">
          <div class="lf-empty-icon"><i class="bi bi-building-x" aria-hidden="true"></i></div>
          <h3 class="h5 fw-bold"><c:out value="${regionLabel}"/>에는 고른 책을 소장한 도서관이 없습니다</h3>
          <p class="mb-0">정보나루 응답은 정상이었고 0곳입니다. 세부지역을 넓혀 보세요.</p>
        </div>
      </c:when>
      <c:when test="${empty view.libraries}">
        <div class="lf-card lf-empty" role="status">
          <div class="lf-empty-icon"><i class="bi bi-funnel" aria-hidden="true"></i></div>
          <h3 class="h5 fw-bold">${view.min}권 이상 함께 소장한 도서관이 없습니다</h3>
          <p class="mb-0">위의 [최소] 권수를 낮춰 보세요.</p>
        </div>
      </c:when>
      <c:otherwise>
        <%-- 같은 제목의 다른 판본을 함께 골랐으면 카드의 책 이름만으로 구별되지 않으므로 출판사·연도를 붙인다 --%>
        <c:set var="sameTitle" value="${false}"/>
        <c:forEach items="${view.books}" var="x"><c:forEach items="${view.books}" var="y">
          <c:if test="${x.book.isbn13 != y.book.isbn13 and x.book.title == y.book.title}"><c:set var="sameTitle" value="${true}"/></c:if>
        </c:forEach></c:forEach>
        <%-- [대출 상태 보기] 버튼들이 한 폼을 함께 쓴다 (누른 버튼의 libCode만 전송). 비교 조건은 숨은 값으로 한 번만 둔다. --%>
        <form method="post" action="${ctx}/loan-check" class="m-0">
        <c:forEach items="${s.isbns}" var="i"><input type="hidden" name="isbn" value="${fn:escapeXml(i)}"></c:forEach>
        <input type="hidden" name="region" value="${fn:escapeXml(s.region)}">
        <input type="hidden" name="dtl" value="${fn:escapeXml(s.dtl)}">
        <input type="hidden" name="min" value="${view.min}">
        <ol class="lf-libs">
          <c:forEach items="${view.libraries}" var="r" varStatus="st">
            <c:set var="lib" value="${r.library}"/>
            <c:set var="isAll" value="${r.heldCount == view.total}"/>
            <li class="lf-card lf-lib ${isAll ? 'is-all' : ''}" id="lib-${fn:escapeXml(lib.libCode)}">
              <div class="lf-lib-head">
                <h3 class="lf-lib-name">
                  <span class="lf-rank">${st.count}</span><c:out value="${lib.libName}"/>
                  <c:if test="${isAll}"><span class="lf-all"><i class="bi bi-star-fill" aria-hidden="true"></i>모두 소장</span></c:if>
                </h3>
                <div class="lf-score">
                  <span class="visually-hidden">선택한 ${view.total}권 중 </span><strong>${r.heldCount}</strong><span>/${view.total}권</span><span class="visually-hidden"> 소장</span>
                  <c:if test="${view.unknownCount > 0}"><div class="lf-score-unknown">${view.unknownCount}권 확인 불가</div></c:if>
                </div>
              </div>
              <div class="lf-meter" aria-hidden="true"><span style="width:${r.heldCount * 100 / view.total}%"></span></div>

              <div class="lf-chips">
                <c:forEach items="${r.held}" var="hb">
                  <span class="lf-chip lf-chip-held"><i class="bi bi-check-lg" aria-hidden="true"></i><span><c:out value="${hb.title}"/><c:if test="${sameTitle}"> (<c:out value="${hb.publisher}"/> <c:out value="${hb.pubYear}"/><c:if test="${not empty hb.vol}">, 권 <c:out value="${hb.vol}"/></c:if>)</c:if></span></span>
                </c:forEach>
                <c:forEach items="${r.missing}" var="mb">
                  <span class="lf-chip lf-chip-miss"><i class="bi bi-x-lg" aria-hidden="true"></i><span><span class="visually-hidden">없음: </span><c:out value="${mb.title}"/><c:if test="${sameTitle}"> (<c:out value="${mb.publisher}"/> <c:out value="${mb.pubYear}"/><c:if test="${not empty mb.vol}">, 권 <c:out value="${mb.vol}"/></c:if>)</c:if></span></span>
                </c:forEach>
              </div>

              <div class="lf-lib-info">
                <span><i class="bi bi-geo-alt" aria-hidden="true"></i><c:out value="${empty lib.address ? '주소 정보 없음' : lib.address}"/></span>
                <c:if test="${not empty lib.tel}">
                  <span><i class="bi bi-telephone" aria-hidden="true"></i><span class="lf-num"><c:out value="${lib.tel}"/></span></span>
                </c:if>
                <c:if test="${not empty lib.operatingTime and lib.operatingTime != '-'}">
                  <span><i class="bi bi-clock" aria-hidden="true"></i><c:out value="${lib.operatingTime}"/></span>
                </c:if>
                <c:if test="${not empty lib.closed and lib.closed != '-'}">
                  <span><i class="bi bi-calendar-x" aria-hidden="true"></i>휴관 <c:out value="${lib.closed}"/></span>
                </c:if>
                <c:if test="${not empty r.homepageUrl}">
                  <a href="${fn:escapeXml(r.homepageUrl)}" target="_blank" rel="noopener noreferrer"><i class="bi bi-box-arrow-up-right" aria-hidden="true"></i>홈페이지</a>
                </c:if>
              </div>

              <c:choose>
                <c:when test="${r.open}">
                  <%-- 펼친 도서관: 저장된 loan_check만 읽어 그린다 (조회는 POST /loan-check가 했다).
                       정보나루는 조회일 전날의 대출 상태만 주므로, 배지와 제목에 "어제"(또는 기준 날짜)를 붙이고
                       지금 상태는 도서관 홈페이지에서 보게 안내한다. --%>
                  <c:set var="headDay" value=""/>
                  <c:forEach items="${r.loans}" var="lr">
                    <c:if test="${empty headDay and not empty lr.check and not empty lr.check.checkedAt()}">
                      <c:set var="headDay" value="${lr.check.basisDayWord()}"/>
                    </c:if>
                  </c:forEach>
                  <div class="lf-loan" id="loan-${fn:escapeXml(lib.libCode)}">
                    <div class="lf-loan-head">
                      <span><i class="bi bi-journal-check text-primary" aria-hidden="true"></i> 소장한 책의 대출 상태<c:if
                          test="${not empty headDay}"> <span class="lf-loan-basis"><c:out value="${headDay}"/> 기준</span></c:if></span>
                      <a href="${fn:escapeXml(compareUrl)}#lib-${fn:escapeXml(lib.libCode)}">닫기</a>
                    </div>
                    <c:forEach items="${r.loans}" var="lr">
                      <div class="lf-loan-row" data-loan-isbn="${fn:escapeXml(lr.book.isbn13)}">
                        <div class="lf-loan-title">
                          <span class="lf-loan-book">
                            <c:out value="${lr.book.title}"/><c:if test="${not empty lr.book.vol}"><span class="lf-vol">권 <c:out value="${lr.book.vol}"/></span></c:if>
                            <span class="lf-loan-edition"><c:out value="${empty lr.book.publisher ? '출판사 정보 없음' : lr.book.publisher}"/><c:if
                                test="${not empty lr.book.pubYear}"> · <c:out value="${lr.book.pubYear}"/></c:if> · <span class="lf-num">ISBN <c:out value="${lr.book.isbn13}"/></span></span>
                          </span>
                          <span class="lf-badge lf-badge-${lr.status.badge}" data-loan-status="${lr.status}"><c:if
                              test="${(lr.status == 'AVAILABLE' or lr.status == 'ON_LOAN') and not empty lr.check}"><c:out
                              value="${lr.check.basisDayWord()}"/> </c:if><c:out value="${lr.status.label}"/></span>
                        </div>
                        <div class="lf-loan-meta">
                          <c:if test="${not empty lr.check and not empty lr.check.checkedAt()}">
                            대출 가능 여부: <span data-basis="${lr.check.basisDateText()}"><c:out value="${lr.check.basisDateText()}"/></span> 기준
                            (정보나루, 조회일 전날 상태) · 조회 <c:out value="${lr.check.checkedAtText()}"/> ·
                          </c:if>
                          소장 정보: <c:out value="${lr.collectedAtText}"/> 수집
                        </div>
                        <c:if test="${lr.status == 'MISMATCH'}">
                          <div class="small text-warning-emphasis mt-1">
                            수집한 소장 목록에는 있지만, 대출 상태 조회에서는 이 도서관이 소장하지 않는다고 나왔습니다.
                            위의 소장 권수는 수집 데이터 기준이라 바꾸지 않았습니다.
                          </div>
                        </c:if>
                        <c:if test="${not empty lr.check and not empty lr.check.lastError()}">
                          <div class="small text-danger mt-1">
                            <c:if test="${lr.stale()}">최신 조회 실패 — 위는 이전 조회 결과입니다. </c:if>
                            <c:out value="${lr.check.lastAttemptAtText()}"/> 실패: <c:out value="${lr.check.lastError()}"/>
                          </div>
                        </c:if>
                      </div>
                    </c:forEach>
                    <div class="lf-loan-foot">
                      <span><i class="bi bi-info-circle" aria-hidden="true"></i>
                        정보나루는 <strong>조회일 전날 기준</strong>의 대출 상태만 알려 줍니다(하루 단위 데이터). 지금은 다를 수 있습니다.
                        홈페이지에는 같은 제목의 다른 판본도 나오니 <strong>출판사와 연도가 같은 책</strong>을 보세요.</span>
                      <c:if test="${not empty r.homepageUrl}">
                        <a class="btn btn-sm btn-outline-primary" href="${fn:escapeXml(r.homepageUrl)}" target="_blank" rel="noopener noreferrer">
                          <i class="bi bi-box-arrow-up-right" aria-hidden="true"></i> 도서관 홈페이지에서 지금 상태 확인</a>
                      </c:if>
                    </div>
                  </div>
                </c:when>
                <c:otherwise>
                  <div class="lf-lib-actions">
                    <button type="submit" name="libCode" value="${fn:escapeXml(lib.libCode)}" class="btn btn-sm btn-outline-primary">
                      <i class="bi bi-journal-check" aria-hidden="true"></i> 대출 상태 보기</button>
                    <span class="small text-body-secondary ms-2">정보나루 · 어제 기준</span>
                  </div>
                </c:otherwise>
              </c:choose>
            </li>
          </c:forEach>
        </ol>
        </form>
        <div class="text-center mt-3" id="moreBox" hidden>
          <button type="button" class="btn btn-outline-secondary px-4" id="moreLibs"></button>
        </div>
      </c:otherwise>
    </c:choose>
  </section>

  <div class="lf-note">
    <i class="bi bi-info-circle" aria-hidden="true"></i>
    <div>
      소장 정보는 도서관 정보나루 「도서 소장 도서관 조회」에서 책마다 위 수집 현황의 시각에 받은 데이터이고, 같은 지역은 7일 동안 다시 받지 않습니다.
      [대출 상태 보기]는 그 도서관이 소장한 책만 「도서관별 도서 소장여부 및 대출 가능여부」로 조회합니다.
      이 API는 <strong>조회일 전날 기준</strong>의 대출 상태만 주므로(하루 단위 데이터), 방문 전에는 도서관 홈페이지에서 지금 상태를 확인하세요.
    </div>
  </div>
</c:when>
</c:choose>

<script>
  // 편의 기능만 한다: 도서관이 많으면 20곳씩 보여 준다 (스크립트가 없으면 모두 보인다).
  // 주소의 #lib-… 이 가리키는 도서관(대출 상태를 펼친 곳)은 처음부터 보이게 한다.
  (function () {
    const list = document.querySelector('.lf-libs');
    const box = document.getElementById('moreBox');
    if (!list || !box) return;
    const items = Array.from(list.children);
    const STEP = 20;
    let shown = STEP;
    const target = location.hash ? document.getElementById(decodeURIComponent(location.hash.slice(1))) : null;
    const at = target ? items.indexOf(target.closest('.lf-lib')) : -1;
    if (at >= 0) shown = Math.ceil((at + 1) / STEP) * STEP;
    const btn = document.getElementById('moreLibs');

    function render() {
      items.forEach((li, i) => { li.hidden = i >= shown; });
      const left = items.length - shown;
      box.hidden = left <= 0;
      btn.textContent = '도서관 ' + Math.min(STEP, left) + '곳 더 보기 (남은 ' + left + '곳)';
    }
    btn.addEventListener('click', () => { shown += STEP; render(); });
    render();

    // 목록을 줄이고 글꼴을 받는 동안 높이가 바뀌어 브라우저의 #lib-… 이동이 어긋나므로 직접 맞춘다.
    // 그 사이 사용자가 스크롤을 시작했으면 다시 옮기지 않는다.
    if (at >= 0) {
      let touched = false;
      ['wheel', 'touchstart', 'keydown'].forEach(t => addEventListener(t, () => { touched = true; }, { once: true, passive: true }));
      const go = () => { if (!touched) target.scrollIntoView({ block: 'start', behavior: 'instant' }); };
      go();
      if (document.fonts) document.fonts.ready.then(go);
      addEventListener('load', go);
    }
  })();
</script>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
