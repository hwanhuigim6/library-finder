<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="${empty title ? '책 검색' : title.concat(' 검색')}"/>
<c:set var="activeNav" value="search"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%-- 화면 1 (PLAN.md 4장). 정보나루에서 온 글자는 모두 c:out 또는 fn:escapeXml로만 출력한다.
     검색 전에는 소개(첫 화면), 검색 뒤에는 검색창을 위에 작게 두고 결과를 보여 준다. --%>
<c:set var="intro" value="${empty paging and empty inputError and empty apiError}"/>

<c:if test="${not empty flash}">
  <div class="alert alert-${flash.level}" role="alert"><c:out value="${flash.message}"/></div>
</c:if>
<c:if test="${not empty dbError}">
  <div class="alert alert-warning" role="alert"><c:out value="${dbError}"/></div>
</c:if>

<c:choose>
  <c:when test="${intro}">
    <section class="lf-hero">
      <div class="lf-eyebrow"><i class="bi bi-buildings" aria-hidden="true"></i>공공도서관 소장 정보로 찾기</div>
      <h1>읽고 싶은 책들,<br><em>한 도서관에서 한 번에</em></h1>
      <p class="lf-lead">책을 관심 목록에 담고 지역을 고르면, 그 책들을 가장 많이 함께 가진 도서관부터 보여 드립니다.</p>
      <%-- method="get"이라 Enter를 누르면 바로 /search?title=… 로 검색된다 --%>
      <form method="get" action="${ctx}/search" class="lf-search" role="search">
        <i class="bi bi-search" aria-hidden="true"></i>
        <input type="search" name="title" class="form-control" value="${fn:escapeXml(title)}"
               placeholder="책 제목을 입력하세요" maxlength="100" aria-label="책 제목" autofocus>
        <button class="btn btn-primary" type="submit">검색</button>
      </form>
      <c:if test="${wishCount > 0}">
        <div class="mt-3">
          <a class="lf-pill" href="${ctx}/wishlist"><i class="bi bi-bookmark-heart" aria-hidden="true"></i>
            <span>담은 책 <strong>${wishCount}</strong>권 · 도서관 찾으러 가기</span> <i class="bi bi-arrow-right" aria-hidden="true"></i></a>
        </div>
      </c:if>

      <div class="lf-steps" id="howto">
        <div class="lf-card lf-step">
          <div class="lf-step-num">1</div>
          <h2>읽고 싶은 책 담기</h2>
          <p>제목으로 검색해 빌리려는 판본을 [담기]로 관심 목록에 넣습니다. 출판사·출판년도가 다르면 다른 판본입니다.</p>
        </div>
        <div class="lf-card lf-step">
          <div class="lf-step-num">2</div>
          <h2>책과 지역 고르기</h2>
          <p>관심 목록에서 비교할 책을 10권까지 체크하고, 광역·세부지역을 고른 뒤 [이 책들로 도서관 찾기]를 누릅니다.</p>
        </div>
        <div class="lf-card lf-step">
          <div class="lf-step-num">3</div>
          <h2>한 번에 빌릴 곳 정하기</h2>
          <p>여러 권을 함께 소장한 도서관부터 보여 줍니다. [대출 상태 보기]로 어제 기준 대출 가능 여부도 볼 수 있습니다.</p>
        </div>
      </div>
    </section>
  </c:when>

  <c:otherwise>
    <h1 class="visually-hidden">책 검색</h1>
    <div class="d-flex flex-wrap align-items-center justify-content-between gap-3">
      <form method="get" action="${ctx}/search" class="lf-search lf-search--compact flex-grow-1" role="search">
        <i class="bi bi-search" aria-hidden="true"></i>
        <input type="search" name="title" class="form-control" value="${fn:escapeXml(title)}"
               placeholder="책 제목을 입력하세요" maxlength="100" aria-label="책 제목">
        <button class="btn btn-primary" type="submit">검색</button>
      </form>
      <c:if test="${wishCount > 0}">
        <a class="lf-pill" href="${ctx}/wishlist"><i class="bi bi-bookmark-heart" aria-hidden="true"></i>
          <span>관심 목록 <strong>${wishCount}</strong>권</span></a>
      </c:if>
    </div>
    <p class="lf-search-help ms-0 ps-3">같은 제목이라도 출판사·출판년도·권이 다르면 다른 판본입니다. 빌리려는 판본을 담으세요.</p>

    <c:choose>
      <c:when test="${not empty inputError}">
        <div class="alert alert-warning mt-4" role="alert"><c:out value="${inputError}"/></div>
      </c:when>

      <c:when test="${not empty apiError}">
        <%-- 실패: 결과가 없다는 뜻이 아니다 --%>
        <div class="alert alert-danger mt-4" role="alert">
          <strong>검색하지 못했습니다.</strong> 정보나루 호출이 실패했습니다. 결과가 0건이라는 뜻은 아닙니다.
          <div class="small mt-1"><c:out value="${apiError}"/></div>
        </div>
      </c:when>

      <c:when test="${paging.numFound == 0}">
        <%-- 정상 결과 0건 --%>
        <div class="lf-card lf-empty mt-4" role="status">
          <div class="lf-empty-icon"><i class="bi bi-journal-x" aria-hidden="true"></i></div>
          <h2>‘<c:out value="${title}"/>’에 맞는 책이 없습니다</h2>
          <p class="mb-0">띄어쓰기를 바꾸거나 제목의 일부만 넣어 보세요.<br>
            <span class="small">(정보나루 응답은 정상이었고, 결과가 0건입니다.)</span></p>
        </div>
      </c:when>

      <c:when test="${paging.outOfRange()}">
        <div class="alert alert-warning mt-4" role="status">
          이 페이지에는 결과가 없습니다 (전체 ${paging.numFound}건, ${paging.totalPages()}페이지).
          <c:url var="firstUrl" value="/search"><c:param name="title" value="${title}"/></c:url>
          <a href="${fn:escapeXml(firstUrl)}" class="alert-link">첫 페이지로</a>
        </div>
      </c:when>

      <c:otherwise>
        <div class="lf-result-head">
          <h2 class="lf-section-title">‘<c:out value="${title}"/>’ 검색 결과</h2>
          <span class="lf-count lf-num">총 <strong>${paging.numFound}</strong>건 중 ${paging.firstItem()}–${paging.lastItem()}</span>
        </div>

        <ul class="lf-books">
          <c:forEach items="${rows}" var="row">
            <c:set var="b" value="${row.book}"/>
            <li class="lf-book" id="book-${fn:escapeXml(b.isbn13)}">
              <c:choose>
                <c:when test="${not empty row.coverUrl}">
                  <img src="${fn:escapeXml(row.coverUrl)}" alt="" width="64" height="92"
                       class="lf-cover" loading="lazy" referrerpolicy="no-referrer">
                </c:when>
                <c:otherwise>
                  <div class="lf-cover" aria-hidden="true"><i class="bi bi-book"></i></div>
                </c:otherwise>
              </c:choose>

              <div style="min-width:0">
                <div class="lf-book-title">
                  <c:out value="${b.title}"/>
                  <c:if test="${not empty b.vol}"><span class="lf-vol">권 <c:out value="${b.vol}"/></span></c:if>
                </div>
                <div class="lf-book-author"><c:out value="${empty b.authors ? '저자 정보 없음' : b.authors}"/></div>
                <div class="lf-book-meta">
                  <c:out value="${empty b.publisher ? '출판사 정보 없음' : b.publisher}"/>
                  <c:if test="${not empty b.pubYear}"> · <c:out value="${b.pubYear}"/></c:if>
                  · <span class="lf-num">ISBN <c:out value="${empty b.isbn13 ? '없음' : b.isbn13}"/></span>
                </div>
              </div>

              <div class="lf-book-action">
                <c:choose>
                  <c:when test="${row.wished}">
                    <button type="button" class="btn btn-sm btn-soft-success" disabled>
                      <i class="bi bi-check-lg" aria-hidden="true"></i> 담김</button>
                  </c:when>
                  <c:when test="${row.addable}">
                    <form method="post" action="${ctx}/wishlist/add" class="m-0">
                      <input type="hidden" name="isbn13" value="${fn:escapeXml(b.isbn13)}">
                      <input type="hidden" name="title" value="${fn:escapeXml(title)}">
                      <input type="hidden" name="page" value="${paging.page}">
                      <button type="submit" class="btn btn-sm btn-primary">
                        <i class="bi bi-plus-lg" aria-hidden="true"></i> 담기</button>
                    </form>
                  </c:when>
                  <c:otherwise>
                    <button type="button" class="btn btn-sm btn-outline-secondary" disabled
                            title="ISBN13이 없거나 올바르지 않아 담을 수 없습니다">담을 수 없음</button>
                  </c:otherwise>
                </c:choose>
              </div>
            </li>
          </c:forEach>
        </ul>

        <c:if test="${paging.totalPages() > 1}">
          <nav aria-label="검색 결과 페이지" class="lf-pager">
            <c:url var="prevUrl" value="/search">
              <c:param name="title" value="${title}"/>
              <c:param name="page" value="${paging.page - 1}"/>
            </c:url>
            <c:url var="nextUrl" value="/search">
              <c:param name="title" value="${title}"/>
              <c:param name="page" value="${paging.page + 1}"/>
            </c:url>
            <c:choose>
              <c:when test="${paging.hasPrev()}"><a class="btn btn-outline-secondary" href="${fn:escapeXml(prevUrl)}"><i class="bi bi-chevron-left" aria-hidden="true"></i> 이전</a></c:when>
              <c:otherwise><button class="btn btn-outline-secondary" disabled><i class="bi bi-chevron-left" aria-hidden="true"></i> 이전</button></c:otherwise>
            </c:choose>
            <span class="lf-pager-pos lf-num">${paging.page} / ${paging.totalPages()}</span>
            <c:choose>
              <c:when test="${paging.hasNext()}"><a class="btn btn-outline-secondary" href="${fn:escapeXml(nextUrl)}">다음 <i class="bi bi-chevron-right" aria-hidden="true"></i></a></c:when>
              <c:otherwise><button class="btn btn-outline-secondary" disabled>다음 <i class="bi bi-chevron-right" aria-hidden="true"></i></button></c:otherwise>
            </c:choose>
          </nav>
        </c:if>
      </c:otherwise>
    </c:choose>
  </c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
