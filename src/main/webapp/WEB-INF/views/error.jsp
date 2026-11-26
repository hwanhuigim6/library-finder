<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<c:set var="pageTitle" value="${code == 404 ? '페이지 없음' : '오류'}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%-- 없는 주소·허용되지 않은 방식·서버 오류 때 보여 준다. Tomcat 기본 오류 화면은 서버 버전과 내부 오류를 드러내므로 쓰지 않는다 (web.xml).
     예외 내용은 화면에 내지 않고 서버 로그에만 남는다. --%>

<div class="card">
  <div class="card-body text-center py-5">
    <c:choose>
      <c:when test="${code == 404}">
        <h1 class="h4">찾는 페이지가 없습니다</h1>
        <p class="text-body-secondary">주소가 바뀌었거나 잘못 입력되었을 수 있습니다.</p>
      </c:when>
      <c:when test="${code == 405}">
        <h1 class="h4">이 주소는 화면의 버튼으로만 쓸 수 있습니다</h1>
        <p class="text-body-secondary">주소창에 직접 넣지 말고 화면에서 다시 시도해 주세요.</p>
      </c:when>
      <c:otherwise>
        <h1 class="h4">잠시 문제가 생겼습니다</h1>
        <p class="text-body-secondary">잠시 후 다시 시도해 주세요. 계속되면 관리자에게 알려 주세요.</p>
      </c:otherwise>
    </c:choose>
    <a class="btn btn-primary" href="${pageContext.request.contextPath}/search">책 검색으로</a>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
