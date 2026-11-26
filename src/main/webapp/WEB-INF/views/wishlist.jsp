<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="관심 목록"/>
<c:set var="activeNav" value="wishlist"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%-- 화면 2 (PLAN.md 4장). DB에서 읽은 책 정보도 정보나루에서 온 글자이므로 c:out / fn:escapeXml로만 출력한다. --%>

<div class="d-flex flex-wrap justify-content-between align-items-baseline gap-2 mb-3">
  <h1 class="h3 mb-0">관심 목록</h1>
  <c:if test="${fn:length(rows) > 1}">
    <div class="btn-group btn-group-sm" role="group" aria-label="정렬">
      <c:forEach items="${sorts}" var="s">
        <a class="btn btn-outline-secondary ${s == sort ? 'active' : ''}" href="${fn:escapeXml(sortUrls[s.param])}"
           ${s == sort ? 'aria-current="true"' : ''}><c:out value="${s.label}"/></a>
      </c:forEach>
    </div>
  </c:if>
</div>

<c:if test="${not empty flash}">
  <div class="alert alert-${flash.level}" role="alert"><c:out value="${flash.message}"/></div>
</c:if>
<c:if test="${not empty dbError}">
  <div class="alert alert-danger" role="alert"><c:out value="${dbError}"/></div>
</c:if>
<c:forEach items="${warnings}" var="w">
  <div class="alert alert-warning" role="alert"><c:out value="${w}"/></div>
</c:forEach>

<c:choose>
  <c:when test="${not empty dbError}">
    <%-- 목록을 못 읽었을 때는 빈 목록 안내를 보여 주지 않는다 (0권과 읽기 실패는 다르다) --%>
  </c:when>

  <c:when test="${empty rows}">
    <div class="card">
      <div class="card-body text-center py-5">
        <p class="mb-3">아직 담은 책이 없습니다.</p>
        <a class="btn btn-primary" href="${ctx}/search">책 검색에서 담기</a>
      </div>
    </div>
  </c:when>

  <c:otherwise>
    <%-- [빼기]도 이 폼 안의 버튼(formaction)이라 고르던 지역·체크 상태가 함께 넘어가 그대로 유지된다.
         지역 카드를 DOM에서 목록보다 먼저 두어, Enter로 폼이 제출될 때의 기본 버튼이 [빼기]가 아니라 [도서관 찾기]가 되게 한다. --%>
    <form method="post" action="${ctx}/collect" id="compareForm" data-max="${maxBooks}">
      <input type="hidden" name="sort" value="${fn:escapeXml(sort.param)}">
      <div class="row g-4">

        <div class="col-lg-4 order-lg-2">
          <section class="card sticky-lg-top" style="top:1rem" aria-labelledby="pickTitle">
            <div class="card-body">
              <h2 class="h5 mb-3" id="pickTitle">어느 지역에서 찾을까요?</h2>

              <c:choose>
                <c:when test="${regions.isEmpty()}">
                  <div class="alert alert-warning small" role="alert">
                    지역 코드표(region 테이블)가 비어 있습니다. <code>sql/02_region_seed.sql</code>을 실행하세요.
                  </div>
                </c:when>
                <c:otherwise>
                  <div class="mb-3">
                    <label for="region" class="form-label">광역 <span class="text-danger">(필수)</span></label>
                    <select id="region" name="region" class="form-select" required>
                      <option value="">광역 지역 선택</option>
                      <c:forEach items="${regions.provinces}" var="p">
                        <option value="${fn:escapeXml(p.code)}" ${p.code == region ? 'selected' : ''}><c:out value="${p.name}"/></option>
                      </c:forEach>
                    </select>
                  </div>
                  <div class="mb-3">
                    <label for="dtl" class="form-label">세부지역 <span class="text-body-secondary">(선택)</span></label>
                    <select id="dtl" name="dtl" class="form-select">
                      <option value="">전체</option>
                      <c:forEach items="${regions.provinces}" var="p">
                        <optgroup label="${fn:escapeXml(p.name)}" data-region="${fn:escapeXml(p.code)}">
                          <c:forEach items="${regions.districtsOf(p.code)}" var="d">
                            <option value="${fn:escapeXml(d.code)}" ${d.code == dtl ? 'selected' : ''}><c:out value="${d.name}"/></option>
                          </c:forEach>
                        </optgroup>
                      </c:forEach>
                    </select>
                    <div class="form-text">세부지역을 고르지 않으면 광역 전체에서 찾습니다.</div>
                  </div>
                </c:otherwise>
              </c:choose>

              <p id="pickCount" class="mb-2 ${checkedCount < 1 or checkedCount > maxBooks ? 'text-danger' : ''}" aria-live="polite">
                선택 <strong>${checkedCount}</strong>권 / 최대 ${maxBooks}권
              </p>
              <button type="submit" class="btn btn-primary w-100">이 책들로 도서관 찾기</button>
              <p class="small text-body-secondary mt-2 mb-0">
                고른 책마다 정보나루에서 이 지역의 소장 도서관을 모은 뒤, 여러 권을 함께 소장한 도서관부터 보여 줍니다.
              </p>
            </div>
          </section>
        </div>

        <div class="col-lg-8 order-lg-1">
          <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
            <span class="text-body-secondary">담은 책 <strong>${fn:length(rows)}</strong>권 · 비교할 책을 체크하세요</span>
            <div class="d-none" id="pickAllBox">
              <button type="button" class="btn btn-sm btn-link px-1" data-pick="all">모두 선택</button>
              <button type="button" class="btn btn-sm btn-link px-1" data-pick="none">모두 해제</button>
            </div>
          </div>

          <ul class="list-group">
            <c:forEach items="${rows}" var="row">
              <c:set var="b" value="${row.item.book}"/>
              <c:set var="isbn" value="${fn:escapeXml(b.isbn13)}"/>
              <li class="list-group-item" id="wish-${isbn}">
                <div class="d-flex gap-3 align-items-start">
                  <input class="form-check-input mt-1 flex-shrink-0" type="checkbox" name="isbn" value="${isbn}"
                         id="pick-${isbn}" ${row.checked ? 'checked' : ''}>
                  <label for="pick-${isbn}" class="d-flex gap-3 flex-grow-1" style="min-width:0;cursor:pointer">
                    <c:choose>
                      <c:when test="${not empty row.coverUrl}">
                        <img src="${fn:escapeXml(row.coverUrl)}" alt="" width="48" height="69"
                             class="rounded border flex-shrink-0 object-fit-cover" loading="lazy" referrerpolicy="no-referrer">
                      </c:when>
                      <c:otherwise>
                        <span class="rounded border bg-body-secondary flex-shrink-0" style="width:48px;height:69px"></span>
                      </c:otherwise>
                    </c:choose>
                    <span class="d-block" style="min-width:0">
                      <span class="d-block fw-semibold">
                        <c:out value="${b.title}"/>
                        <c:if test="${not empty b.vol}">
                          <span class="badge text-bg-light border fw-normal">권 <c:out value="${b.vol}"/></span>
                        </c:if>
                      </span>
                      <span class="d-block small"><c:out value="${empty b.authors ? '저자 정보 없음' : b.authors}"/></span>
                      <span class="d-block small text-body-secondary">
                        <c:out value="${empty b.publisher ? '출판사 정보 없음' : b.publisher}"/>
                        <c:if test="${not empty b.pubYear}"> · <c:out value="${b.pubYear}"/></c:if>
                        · ISBN <c:out value="${b.isbn13}"/>
                      </span>
                      <span class="d-block small text-body-secondary">담은 날 <c:out value="${row.item.addedAtText()}"/></span>
                    </span>
                  </label>
                  <button type="submit" class="btn btn-sm btn-outline-danger flex-shrink-0"
                          formaction="${ctx}/wishlist/remove" formnovalidate name="isbn13" value="${isbn}"
                          aria-label="${fn:escapeXml(b.title)} 빼기">빼기</button>
                </div>
              </li>
            </c:forEach>
          </ul>

          <%-- 휴대폰 폭에서는 지역 카드가 목록 위에 있으므로 목록 끝에도 같은 버튼을 둔다 --%>
          <button type="submit" class="btn btn-primary w-100 mt-3 d-lg-none">이 책들로 도서관 찾기</button>
        </div>
      </div>
    </form>
  </c:otherwise>
</c:choose>

<script>
  // 편의 기능만 한다 (없어도 서버가 같은 규칙으로 검증한다): 선택 권수 표시, 광역에 맞는 세부지역만 고르게 하기.
  (function () {
    const form = document.getElementById('compareForm');
    if (!form) return;
    const max = Number(form.dataset.max);
    const boxes = Array.from(form.querySelectorAll('input[name="isbn"]'));
    const count = document.getElementById('pickCount');
    const region = document.getElementById('region');
    const dtl = document.getElementById('dtl');

    function syncCount() {
      const n = boxes.filter(b => b.checked).length;
      let text = '선택 ' + n + '권 / 최대 ' + max + '권';
      if (n < 1) text += ' — 1권 이상 고르세요';
      if (n > max) text += ' — ' + (n - max) + '권을 빼세요';
      count.textContent = text;
      count.classList.toggle('text-danger', n < 1 || n > max);
    }

    function syncDtl() {
      if (!region || !dtl) return;
      for (const g of dtl.querySelectorAll('optgroup')) {
        const on = g.dataset.region === region.value;
        g.disabled = !on;
        g.hidden = !on;
      }
      const chosen = dtl.selectedOptions[0];
      if (chosen && chosen.parentElement.tagName === 'OPTGROUP' && chosen.parentElement.disabled) {
        dtl.value = '';
      }
    }

    form.addEventListener('change', e => { if (e.target.name === 'isbn') syncCount(); });
    if (region) region.addEventListener('change', syncDtl);
    document.getElementById('pickAllBox').classList.remove('d-none');
    document.querySelectorAll('[data-pick]').forEach(btn => btn.addEventListener('click', () => {
      boxes.forEach(b => { b.checked = btn.dataset.pick === 'all'; });
      syncCount();
    }));
    syncCount();
    syncDtl();
  })();
</script>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
