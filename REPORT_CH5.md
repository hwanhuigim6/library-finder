# 보고서 5장 작성 재료 — 구현 (과제 개발 목표별)

이 파일은 **5장을 쓰기 위한 재료**다. 보고서에 그대로 붙여 넣는 글이 아니다.
- **코드 토막**: 실제 코드에서 줄인 것이다. `// …`는 뺀 줄이다. 보고서에는 절마다 **1개(많아야 2개), 10–20줄**만 고른다.
- **숫자**: VERIFY.md 기록 그대로라 인용해도 된다.
- **✍️ 표시**: 나만 쓸 수 있는 곳이다. 직접 채운다.
- **"설명할 수 있나?"**: 원문 목적의 "AI가 만든 코드를 이해하고 검증"에 대비한 질문이다. 답을 펼치기 전에 먼저 스스로 답해 본다.

권장 분량: 5–7쪽 (보고서에서 가장 긴 장). 절마다 **무엇을 → 코드 → 왜 → 확인한 숫자** 순서로 쓴다.

---

## 5.0 서두 — 코드 구조 한눈에 (반 쪽)

| 패키지 | 역할 | 대표 클래스 |
|---|---|---|
| `web` | 서블릿: 입력 검증, 흐름, redirect/forward | `SearchServlet`, `CollectServlet`, `CompareServlet`, `Visitor` |
| `service` | 규칙: 수집, 집계 화면 묶기, 조건 검증 | `HoldingCollector`, `LibraryPager`, `CompareService`, `Selection` |
| `api` | 정보나루 HTTP 호출, JSON 파싱 | `Data4LibClient`, `Data4LibParser`, `DailyCapBudget` |
| `api.dto` | 응답을 옮겨 담는 record | `BookInfo`, `LibraryInfo`, `LibSrchPage`, `BookExistResult` |
| `dao` | JDBC: 테이블마다 한 클래스 | `WishDao`, `HoldingDao`, `CompareDao`, `ApiUsageDao` |
| `config`, `util` | 환경변수, 입력 검증, 시간 | `AppConfig`, `Validators`, `Times` |
| `WEB-INF/views` | JSP 5개 + 공통 머리·바닥 | `search.jsp`, `wishlist.jsp`, `compare.jsp` |

- 규모: Java 파일 **52개, 약 3,700줄**, JSP 5개, 단위 테스트 **84개**.
- 요청 8개 (서블릿마다 `@WebServlet` 주소 하나):

| 주소 | 방식 | 하는 일 | DB | 정보나루 |
|---|---|---|---|---|
| `/search` | GET | 제목 검색 | 읽기 (담김 표시) | srchBooks |
| `/wishlist/add` | POST | 담기 → 검색 화면으로 redirect | 쓰기 | srchBooks (ISBN 재확인, 없을 때만) |
| `/wishlist` | GET | 관심 목록, 책·지역 고르기 | 읽기 | — |
| `/wishlist/remove` | POST | 빼기 → redirect | 쓰기 | — |
| `/collect` | POST | 책마다 소장 도서관 수집 → `/compare`로 redirect | 쓰기 | libSrchByBook |
| `/compare` | GET | 비교 결과 | 읽기만 | — |
| `/loan-check` | POST | 도서관 1곳 대출 상태 → redirect | 쓰기 | bookExist |
| `/health` | GET | 상태 점검 | 읽기 | — |

> 원칙 한 줄: **GET은 DB를 읽기만 하고(검색만 예외), 바꾸는 일은 POST로 처리한 뒤 redirect한다.** (5.5에서 설명)

---

## 5.1 Maven 프로젝트 구성·관리

**무엇을:** `packaging war` 프로젝트. `mvn package` 한 번으로 컴파일 → 테스트 84개 → `library-finder.war`. 배포(Docker)도 같은 명령으로 만든다.

**코드** — `pom.xml` (줄임):
```xml
<packaging>war</packaging>
<properties>
  <maven.compiler.release>25</maven.compiler.release>
</properties>

<!-- Tomcat이 이미 가지고 있으므로 provided: WAR에 넣지 않는다 -->
<dependency>
  <groupId>jakarta.servlet</groupId>
  <artifactId>jakarta.servlet-api</artifactId>
  <version>6.1.0</version>
  <scope>provided</scope>
</dependency>

<!-- JSTL 3.0: Tomcat 11에는 없으므로 WAR에 포함한다 -->
<dependency>
  <groupId>jakarta.servlet.jsp.jstl</groupId>
  <artifactId>jakarta.servlet.jsp.jstl-api</artifactId>
  <version>3.0.2</version>
  <exclusions>
    <!-- EL은 Tomcat 11(EL 6.0)이 제공한다. 옛 EL 5.0이 WAR에 섞이지 않게 뺀다 -->
    <exclusion><groupId>jakarta.el</groupId><artifactId>jakarta.el-api</artifactId></exclusion>
  </exclusions>
</dependency>
```

**왜:**
- **scope를 나눈 이유**: Servlet·JSP·EL은 Tomcat에 이미 있어서 `provided`로 둔다. WAR에 또 넣으면 서로 다른 버전이 충돌할 수 있다. JSTL·Jackson·MySQL 드라이버는 Tomcat에 없어서 WAR에 넣는다.
- **exclusion 두 개**:
  - JSTL이 끌고 오는 옛 EL API를 뺐다.
  - MySQL 드라이버가 끌고 오는 protobuf(X DevAPI용, 안 씀)를 뺐다.
- **JSP API도 provided로 추가한 이유**: 실행에는 필요 없다. 다만 Eclipse의 JSP 검사기가 JSP를 검사하려면 빌드 경로에 있어야 한다. 없을 때 빨간 X가 떴다 (2026-11-27, 8장 사례로도 쓸 수 있음).

**확인한 숫자:**
- WAR의 `WEB-INF/lib`에는 **jar 6개만** 들어 있다: jackson 3개, jstl 2개, mysql-connector-j 1개. Servlet·JSP·EL jar는 없다 → provided가 의도대로 동작한다.
- `mvn -B -ntp clean package` → 테스트 84개 통과, BUILD SUCCESS.

✍️ Maven을 써서 편했던 점 / 처음에 헷갈렸던 점 (예: provided의 뜻, Eclipse에서 Maven Update):

<details><summary>설명할 수 있나? — "servlet-api를 provided가 아니라 기본(compile)으로 두면?"</summary>

WAR 안에 servlet-api jar가 들어간다. Tomcat이 가진 것과 두 벌이 되어, 버전이 다르면 클래스 충돌이 날 수 있다. 쓸데없이 WAR도 커진다.
</details>

---

## 5.2 외부 Open API 데이터 수집

**무엇을:** 도서관 정보나루 API 3개를 Java `HttpClient`로 부른다.
- 쓰는 곳: srchBooks는 검색과 담기, libSrchByBook은 소장 도서관 수집, bookExist는 대출 상태.
- 소장 도서관은 **마지막 페이지까지** 모은다.
- 같은 책·지역은 **7일 동안 다시 부르지 않는다.**

**코드 ①** — `Data4LibClient.get()` (모든 호출이 지나는 한 곳, 줄임):
```java
private String get(String api, Map<String, String> params) throws ApiException {
    String key = authKey();                 // 환경변수 D4L_AUTH_KEY, 없으면 NOT_CONFIGURED
    budget.acquire();                       // 하루 상한에 닿았으면 여기서 멈춤 (5.8)
    String url = buildUrl(AppConfig.baseUrl(), api, key, params);   // …&format=json
    String safeUrl = mask(url, key);        // 로그에는 키를 ****로

    HttpResponse<String> response;
    try {
        // Accept 헤더는 보내지 않는다. 정보나루는 "Accept: application/json"을 받으면 HTTP 406을 준다.
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(REQUEST_TIMEOUT)   // 10초
                .GET().build();
        response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }   // … catch: 시간 초과·연결 실패·잘못된 주소는 Kind.NETWORK로
    if (response.statusCode() != 200) {
        throw failure(Kind.HTTP, "HTTP " + response.statusCode(), safeUrl);
    }
    return response.body();
}
```

**코드 ②** — `LibraryPager.fetchAll()` (페이지 모으기, 줄임):
```java
for (int pageNo = 1; pageNo <= maxPages; pageNo++) {
    LibSrchPage page = fetcher.fetch(pageNo, pageSize);   // 실패하면 예외 → 부분 결과는 버림
    pages++;
    if (pageNo == 1) {
        numFound = page.numFound();
    }
    if (page.libs().isEmpty()) {
        break;
    }
    received += page.libs().size();
    for (LibraryInfo lib : page.libs()) {
        byCode.putIfAbsent(lib.libCode(), lib);           // 같은 도서관이 두 번 오면 한 번만
    }
    if (received >= numFound) {
        break;
    }
}
if (received < numFound) {
    throw new ApiException(Kind.INCOMPLETE, "전체 " + numFound + "곳 중 " + received + "곳만 받았습니다");
}
```

**왜:**
- **한 페이지라도 실패하면 전체 실패**: 3페이지 중 2페이지만 저장하면, 3페이지에 있던 도서관이 "소장 안 함"으로 잘못 세진다. 틀린 답보다 "확인 불가"가 낫다.
- **7일 재사용** (`HoldingCollector.FRESH_FOR`): 같은 비교를 다시 열 때마다 수십 번 호출하지 않으려고. 장서 갱신 주기가 문서에 없어 7일로 정했다 ([가정], 8.4 판단 대상). [다시 수집] 버튼으로 무시할 수 있다.
- **호출은 `get()` 한 곳으로만**: 키 가리기, 시간 제한, 호출 상한, 실패 판정을 한 군데에서 한다.
- **`PageFetcher`를 인터페이스로 뺀 이유**: 네트워크 없이 가짜 페이지로 단위 테스트(`LibraryPagerTest` 7개)를 하려고.

**확인한 숫자 (VERIFY.md 2단계·실제 데이터):**
- 『소년이 온다』 × 서울: numFound **321** = 저장 **321**. pageSize 100으로 **4페이지** 호출, 약 3초.
- 한강 4권 강제 수집: 9.5초 (정보나루 14번 호출). 7일 안에 다시 찾기: **0.1초, 호출 0번**.
- 수집 실패를 일부러 일으킴(주소를 `localhost:1`로): 예전 321행이 그대로 남고, 실패 사유만 기록된다.

✍️ 이 부분을 읽고 이해한 내용 한두 줄 (예: 왜 numFound는 첫 페이지 값만 쓰는지):

<details><summary>설명할 수 있나? — "pageSize를 1000으로 하면 한 번에 끝나는데 왜 100?"</summary>

정보나루가 1000도 받는다는 것은 확인했다 (2026-11-23). 하지만 매뉴얼에 최대값이 없어 언제 바뀔지 모른다. 응답이 커지면 시간 제한(10초)에 걸릴 위험도 있다. 100이면 321곳도 4번이면 되고, 페이지 처리 코드가 실제로 검증된다.
</details>

---

## 5.3 JSON 파싱과 객체 변환

**무엇을:** Jackson의 `JsonNode` 트리로 읽고, 필요한 칸만 꺼내 Java `record`(DTO)로 옮긴다.

**실제 응답 모양** (`src/test/resources/samples/real/`, 줄임):
```json
{"response":{"numFound":321,"resultNum":10,"pageNo":"1",
  "libs":[{"lib":{"libCode":"711618","libName":"KB국민은행과 함께하는 나무 작은도서관", …}}, …]}}

{"response":{"result":{"hasBook":"Y","loanAvailable":"N"}}}
```

**코드** — `Data4LibParser` (줄임):
```java
public LibSrchPage parseLibSrchByBook(String body) throws ApiException {
    JsonNode response = responseNode(body);           // JSON 아님·response 없음·error 있음 → 실패
    int numFound = requiredInt(response, "numFound"); // 없으면 실패 (0건과 구별)

    List<LibraryInfo> libs = new ArrayList<>();
    for (JsonNode lib : items(response, "libs", "lib")) {   // {"lib":{…}} 감싸기를 벗긴다
        String libCode = text(lib, "libCode");
        if (libCode.isEmpty()) throw new ApiException(Kind.MISSING_FIELD, "도서관 항목에 libCode가 없습니다.");
        libs.add(new LibraryInfo(libCode, text(lib, "libName"), text(lib, "address"), /* … 9칸 */));
    }
    int resultNum = optionalInt(response, "resultNum", libs.size());
    return new LibSrchPage(numFound, resultNum, libs);
}

private static boolean yesNo(JsonNode node, String field) throws ApiException {   // bookExist
    JsonNode value = node.get(field);
    // … 칸이 없으면 MISSING_FIELD, true/false(불리언)면 그대로
    String s = value.asText("").trim().toUpperCase(Locale.ROOT);
    return switch (s) {
        case "Y", "TRUE" -> true;
        case "N", "FALSE" -> false;
        default -> throw new ApiException(Kind.UNEXPECTED_VALUE, field + " = \"" + value.asText() + "\" (Y/N 예상)");
    };
}
```

DTO 예 — `api/dto/LibraryInfo.java`는 필드 9개짜리 `record`다 (getter·생성자를 Java가 만들어 준다).

**왜:**
- **트리(JsonNode)로 읽은 이유**: 응답 모양이 일정하지 않다.
  - 목록 원소가 `{"lib":{…}}`로 한 번 더 감싸져 온다.
  - 같은 `pageNo`가 srchBooks에서는 숫자 `1`, libSrchByBook에서는 문자열 `"1"`로 온다 (실제 샘플).
  - 클래스에 바로 매핑(data binding)하면 이런 차이에서 깨지기 쉽다. 트리로 읽고 `toInt()`가 숫자·문자열을 모두 받게 했다.
- **"너그럽게 읽고, 엄격하게 실패 판정"**:
  - 모양 차이는 받아 준다.
  - 다음 경우는 반드시 실패로 본다: JSON이 아님, `response` 없음, `error` 있음, `numFound` 없음, Y/N이 아닌 값.
  - 실패를 "0건"으로 착각하지 않게 하려는 것이다 (4.5 "0건과 실패").
- **오류 응답**: HTTP 200인데 본문이 `{"response":{"errCode":"authErr","error":"…"}}`인 경우가 있다. 이때 `hint()`가 "무엇을 하면 되는지"를 덧붙인다.

**확인:**
- 파서 테스트: `Data4LibParserTest` 14개, `BookExistParserTest` 5개.
- `RealSampleTest`: 실제로 받은 응답 6개(정상 4, 오류 2)를 그대로 읽는다.

✍️ JSON을 처음 다뤄 보며 알게 된 점 (예: 매뉴얼은 XML 모양만 보여 줘서 실제 응답을 받아 봐야 했던 것):

<details><summary>설명할 수 있나? — "numFound가 없으면 왜 0으로 보지 않고 실패로 보나?"</summary>

0으로 보면 "이 책을 가진 도서관이 없다"는 잘못된 결론이 저장된다. 응답이 깨졌는데 "0곳 소장"이라고 보여 주는 것이 이 서비스에서 가장 나쁜 오답이다. 그래서 실패로 기록하고 화면에 "확인 불가"로 따로 보여 준다.
</details>

---

## 5.4 JDBC와 MySQL 데이터 저장·관리

**무엇을:**
- 테이블 8개를 DAO 클래스로 다룬다.
- 모든 SQL은 `PreparedStatement`로 실행하고, 연결은 `try-with-resources`로 닫는다.
- 연결 정보는 환경변수에서 읽는다 (`Db.open()`).

**코드** — `HoldingDao.saveSuccess()` 수집 성공을 한 트랜잭션으로 교체 저장 (줄임):
```java
try (Connection c = Db.open()) {
    c.setAutoCommit(false);
    try {
        libraryDao.upsertAll(c, libs, now);                    // 도서관 정보 갱신
        // holding_fetch: 성공 시각·numFound 기록 (INSERT … ON DUPLICATE KEY UPDATE col = VALUES(col))
        long fetchId = findFetch(c, isbn13, region, dtlRegion).fetchId();

        try (PreparedStatement ps = c.prepareStatement("DELETE FROM holding WHERE fetch_id = ?")) {
            ps.setLong(1, fetchId);
            ps.executeUpdate();                                // 예전 소장 행 전부 삭제
        }
        if (!libs.isEmpty()) {                                 // 정상 0곳이면 넣을 것이 없다
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO holding (fetch_id, lib_code) VALUES (?, ?)")) {
                for (LibraryInfo lib : libs) {
                    ps.setLong(1, fetchId);
                    ps.setString(2, lib.libCode());
                    ps.addBatch();                             // 321행을 한 번에
                }
                ps.executeBatch();
            }
        }
        int saved = countHoldings(c, fetchId);                 // 실제로 들어간 행 수
        c.commit();
        return saved;
    } catch (SQLException | RuntimeException e) {
        c.rollback();                                          // 중간에 실패하면 예전 데이터 그대로
        throw e;
    }
}
```

다른 곳에서 보여 줄 만한 것 (하나 골라 짧게):
- `WishDao.add()`: `INSERT IGNORE`를 쓰지 않았다. 중복(오류 번호 1062)만 "이미 있음"으로 처리하고, 외래 키 위반은 그대로 오류로 올린다.
- `HoldingDao.recordFailure()`: 실패하면 시도 시각과 사유만 바꾼다. 소장 데이터는 건드리지 않는다.
- upsert 문법: MySQL 8의 `AS new` 대신 `VALUES(col)`을 썼다. 배포 DB(TiDB)가 `AS new`를 지원하지 않아서다 (8장 사례 ③).

**왜:**
- **교체 저장을 트랜잭션으로**: "지우기"와 "넣기" 사이에 실패하면 소장 도서관이 0곳이 되어 버린다. 트랜잭션으로 묶어 **전부 반영되거나 전부 취소**되게 했다.
- **수집 기록(`holding_fetch`)과 소장(`holding`)을 나눈 이유**: "언제 성공했나, 마지막 시도는 실패했나"를 소장 목록과 따로 남기려고. 그래서 "최신 수집 실패 · 예전 데이터 사용 중"을 보여 줄 수 있다.
- **PreparedStatement**: 값은 모두 `?`로 넣는다 (SQL 주입 방지, 5.8).

**확인한 숫자:**
- 강제 재수집 두 번 → 저장 행 321 그대로, `holding_fetch` 1행 (중복 행이 생기지 않음).
- 실패를 일으킨 뒤 → 321행 그대로, `last_error`만 기록.
- upsert를 `VALUES(col)`로 고친 뒤 화면 흐름 확인 15개: TiDB **15/15**, MySQL 8.0 **15/15**, 앱 로그의 SQL 예외 0건 (2026-11-27).

✍️ ERD를 보며 테이블 관계를 설명하는 한두 줄 (4.3과 이어짐):

<details><summary>설명할 수 있나? — "rollback이 없으면 무슨 일이 생기나?"</summary>

`setAutoCommit(false)` 상태에서 commit하지 않고 연결을 닫으면 드라이버나 DB가 보통 취소한다. 하지만 명시적으로 rollback해야 의도가 분명하고, 연결을 재사용하는 환경에서도 안전하다. 핵심은 DELETE만 반영되고 INSERT가 빠진 상태가 절대 남지 않게 하는 것이다.
</details>

---

## 5.5 Servlet·JSP 기반 MVC 구조

**무엇을:**
- **Controller** = 서블릿 8개: 입력 검증, 서비스 호출, 결과를 request에 담아 JSP로 forward.
- **Model** = service, dao, dto.
- **View** = `WEB-INF/views` 아래 JSP. JSTL과 EL만 쓰고 Java 코드(스크립틀릿)는 0줄이다.

**코드 ①** — `CollectServlet.doPost()` (POST → 처리 → redirect, 줄임):
```java
// … try 안에서 (DB 오류면 관심 목록으로 돌아가 안내)
check = Selection.check(req.getParameterValues("isbn"),
        req.getParameter("region"), req.getParameter("dtl"), regions, wishDao.allIsbns(Visitor.id(req, resp)));
// …
if (!check.ok()) {
    Flash.put(req, "warning", "도서관 찾기를 시작하지 않았습니다 — " + String.join(" ", check.errors()));
    resp.sendRedirect(WishlistServlet.backUrl(req, null));
    return;
}
Selection s = check.selection();
for (String isbn : s.isbns()) {
    boolean forceThis = force.contains("all") || force.contains(isbn);      // [다시 수집]이면 7일 규칙 무시
    summary.add(collector.collect(isbn, s.region(), s.dtl(), forceThis));   // 책마다, 실패해도 다음 책 계속
}
Flash.put(req, summary.level(), summary.message(s.isbns().size()));
resp.sendRedirect(CompareServlet.url(req.getContextPath(), s, min));         // PRG
```

**코드 ②** — `compare.jsp` (EL·JSTL로만 출력, 줄임):
```jsp
<c:forEach items="${view.libraries}" var="r">
  <c:set var="lib" value="${r.library}"/>
  <h3 class="h6 mb-1"><c:out value="${lib.libName}"/></h3>
  선택한 ${view.total}권 중 <strong>${r.heldCount}권 소장</strong>
  <c:if test="${view.unknownCount > 0}"><span class="text-danger"> · ${view.unknownCount}권 확인 불가</span></c:if>
  <c:forEach items="${r.held}" var="hb">
    <span class="badge rounded-pill bg-success-subtle …"><c:out value="${hb.title}"/></span>
  </c:forEach>
  <%-- … 없는 책, 주소·전화, [대출 상태 보기] --%>
</c:forEach>
```

**왜:**
- **PRG (Post → Redirect → Get)**: 수집 결과 화면에서 새로고침해도 POST가 다시 실행되지 않는다. 그래서 수집이 다시 돌거나 정보나루를 또 부르는 일이 없다. 결과 화면(`/compare`)은 GET이라 주소를 복사해 다시 열 수 있다.
- **redirect 뒤의 안내 문구**: request가 끝나므로 세션에 한 번만 담았다가 꺼낸다 (`Flash`).
- **JSP를 `WEB-INF` 아래에 둔 이유**: 브라우저가 JSP 주소로 직접 들어올 수 없다. 반드시 서블릿을 거치므로, 검증하지 않은 값으로 화면이 그려지는 일이 없다.
- **스크립틀릿 0줄**: 화면에는 출력만 둔다. 계산(소장 권수, 상태 배지 색)은 `CompareView` 같은 Java 쪽에서 끝낸다.
- **서블릿 등록**: web.xml 대신 `@WebServlet` 어노테이션을 썼다 (Servlet 3.0 이후 방식).

**확인:**
- JSP 5개에서 `<% … %>` 스크립틀릿을 검색하면 0건이다.
- 결과 화면(`/compare`)을 3번 다시 열기 → 정보나루(가짜 서버) 호출 **0번** (VERIFY.md).

✍️ MVC로 나눠서 좋았던 점을 내 경험으로 (예: 화면만 고칠 때 Java를 건드리지 않아도 됐던 것):

<details><summary>설명할 수 있나? — "/compare를 POST로 만들면 무엇이 불편한가?"</summary>

새로고침할 때마다 "양식 다시 제출" 경고가 뜨고, 확인을 누르면 수집이 다시 돈다. 결과 주소를 북마크하거나 공유할 수도 없다. 그래서 "바꾸는 일"(수집)은 POST, "보는 일"(결과)은 GET으로 나눴다.
</details>

---

## 5.6 검색·정렬·필터링·가공

원문 목표의 네 가지를 하나씩 보여 준다. **가공(집계 SQL)이 핵심**이다.

| 기능 | 어디서 | 방법 |
|---|---|---|
| **검색** | `SearchServlet` → 정보나루 srchBooks | 제목 → 20건씩 페이지 (`Paging`: 전체 건수, 이전/다음) |
| **정렬** | 관심 목록 `WishItem.Sort` | 담은 순 / 제목순. ORDER BY는 enum에 적힌 고정 문자열만 쓴다 |
| **필터** | 관심 목록 지역 선택, 결과의 "최소 N권" | 광역 17개 → 세부지역 264개 (`region` 테이블), `HAVING … >= ?` |
| **가공** | `CompareDao.aggregateSql` + `CompareView` | 책 N권의 소장 목록 → 도서관별 "N권 중 M권" + 가진 책·없는 책 이름 |

**코드 ①** — 집계 SQL (`CompareDao.aggregateSql`이 4권일 때 만드는 문장, SELECT 열은 줄임):
```sql
SELECT l.lib_code, l.lib_name, l.address, …,
       COUNT(DISTINCT f.isbn13) AS held_count
FROM holding h
JOIN holding_fetch f ON f.fetch_id = h.fetch_id
JOIN library l       ON l.lib_code = h.lib_code
WHERE f.isbn13 IN (?, ?, ?, ?)            -- 고른 책 수만큼 ? 를 만든다
  AND f.region = ? AND f.dtl_region = ?
  AND f.succeeded_at IS NOT NULL          -- 한 번도 성공 못 한 책은 세지 않는다 (= 확인 불가)
GROUP BY l.lib_code
HAVING COUNT(DISTINCT f.isbn13) >= ?      -- "최소 N권 이상"
ORDER BY held_count DESC, l.lib_name ASC, l.lib_code ASC
```

**코드 ②** — 정렬 (`WishItem.Sort`, 줄임):
```java
public enum Sort {
    ADDED("added", "담은 순", "w.added_at DESC, w.isbn13"),
    TITLE("title", "제목순", "b.title, w.isbn13");
    // …
    public static Sort from(String param) { … return ADDED; }   // 모르는 값이면 기본값
}
// WishDao.list(): "… ORDER BY " + sort.orderBy   ← 주소창 값이 아니라 enum의 고정 문자열
```

**왜:**
- **집계를 Java가 아니라 SQL로**: 도서관이 수백 곳이라도 DB가 한 번에 세고 정렬한다. 그리고 **같은 SQL을 Workbench에서 직접 돌려 화면과 비교할 수 있다** → 검증이 쉽다.
- **`COUNT(DISTINCT isbn13)`**: 같은 도서관이 한 책에 대해 두 번 들어와도 1권으로 센다.
- **`succeeded_at IS NOT NULL`**: 수집에 실패한 책을 "그 도서관에 없음"으로 세지 않는다. 대신 화면에 "N권 확인 불가"로 따로 표시한다.
- **ORDER BY만 문자열로 붙이는 이유**: ORDER BY의 열 이름은 `?`로 넣을 수 없다. 그래서 사용자가 보낸 값은 enum을 고르는 데만 쓰고, SQL에는 코드에 적어 둔 문자열만 붙인다.
- **정렬 기준을 세 번째 열(`lib_code`)까지 둔 이유**: 권수와 이름이 같아도 순서가 매번 같게 → 화면과 Workbench 결과를 줄 단위로 비교할 수 있다.

**확인한 숫자 (VERIFY.md 실제 데이터 검증, 2026-11-23):**
- 한강 4권 × 서울 전체: 책별 numFound = 저장 행 (321 · 293 · 319 · 269).
- 화면 **335곳** = Workbench에서 같은 SQL 실행 결과 (**순서까지** 같음).
- 소장 권수 분포: 4권 228곳 · 3권 80곳 · 2권 23곳 · 1권 4곳.
- 최소 2 · 3 · 4권 필터 → **331 · 308 · 228곳** (= 위 분포의 누적 합과 일치).
- 정상 0건 확인: 울릉군(세부지역)으로 수집 → "0곳 (정보나루 응답 정상)" 안내.

✍️ Workbench에서 직접 돌린 결과 (TODO 4-2, 캡처 8번과 함께):

<details><summary>설명할 수 있나? — "COUNT(*)가 아니라 COUNT(DISTINCT f.isbn13)인 이유는?"</summary>

`COUNT(*)`는 행 수를 센다. 만약 같은 책·같은 도서관 행이 두 번 있으면 2권으로 잘못 센다. 우리가 알고 싶은 것은 "고른 책 중 몇 종류를 가졌나"이므로 서로 다른 ISBN 수를 센다. 저장할 때도 중복을 지우지만(`LibraryPager`의 putIfAbsent), 집계에서 한 번 더 막는다.
</details>

<details><summary>설명할 수 있나? — "검색 결과 0건과 검색 실패는 화면에서 어떻게 다른가?"</summary>

`SearchServlet`은 둘을 서로 다른 속성으로 넘긴다. 정상이면 `paging.numFound == 0`, 실패면 `apiError`다. 그래서 `search.jsp`의 안내도 다르다.
- 정상 0건: 회색 안내 "검색 결과가 없습니다 (정보나루 응답 정상, 0건)"
- 실패: 빨간 안내 "검색하지 못했습니다 … 결과가 0건이라는 뜻은 아닙니다"
</details>

---

## 5.7 화면 디자인 (Bootstrap + 공통 스타일)

**무엇을:** Bootstrap 5.3.3(CDN)으로 격자·폼·버튼의 틀을 잡고, 색·글꼴·카드 모양은 공통 스타일 파일 `assets/app.css` 한 곳에서 정했다. 아이콘은 Bootstrap Icons 1.11.3, 한글 글꼴은 Pretendard다. 공통 머리(`header.jspf`)와 바닥(`footer.jspf`)을 모든 JSP가 include한다.
2026-12-02에 "과제 화면"이 아니라 실제 서비스처럼 보이도록 바꿨다 (그 전에는 Bootstrap 기본 모양 그대로였다).

**코드** — `common/header.jspf` (줄임):
```html
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="description" content="읽고 싶은 책을 담아 두면, …">
<link rel="icon" href="${ctx}/favicon.svg" type="image/svg+xml">
<link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css">
<link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
<link rel="stylesheet" href="https://cdn.jsdelivr.net/gh/orioncactus/pretendard@v1.3.9/dist/web/variable/pretendardvariable-dynamic-subset.min.css">
<link rel="stylesheet" href="${ctx}/assets/app.css?v=20261202">
…
<header class="lf-header">
  <a class="lf-brand" href="${ctx}/search"><svg …/> 한 번에 몇 권?</a>
  <nav class="lf-nav" aria-label="주 메뉴">
    <a class="lf-nav-link ${activeNav == 'search' ? 'active' : ''}" href="${ctx}/search">검색</a>
    <a class="lf-nav-link ${activeNav == 'wishlist' ? 'active' : ''}" href="${ctx}/wishlist">관심 목록</a>
  </nav>
</header>
```

**코드** — `assets/app.css` (줄임). 색은 변수 한 곳에서 정하고 Bootstrap 변수를 덮어쓴다:
```css
:root {
  --lf-green: #1e6b52;   /* 대표색 */
  --lf-amber: #c9801f;   /* 강조: "모두 소장" */
  --lf-paper: #f6f4ef;   /* 배경 */
  --bs-primary: var(--lf-green);
  --bs-body-bg: var(--lf-paper);
  --bs-body-font-family: "Pretendard Variable", …, "Malgun Gothic", sans-serif;
}
body { word-break: keep-all; }   /* 한글을 어절 단위로 줄바꿈 */
```

**디자인 결정** (표로 정리하기 좋다):

| 정한 것 | 내용 | 이유 |
|---|---|---|
| 색 | 초록(대표) + 호박색(강조) + 따뜻한 종이색 배경 | 도서관·책 느낌. 강조색은 "모두 소장"에만 써서 눈에 띄게 |
| 글꼴 | Pretendard, 제목은 굵게 | 화면용 한글 글꼴. 없으면 맑은 고딕으로 |
| 줄바꿈 | `word-break: keep-all` | 한글이 낱자 중간에서 끊기지 않게 |
| 로고·파비콘 | 책 3권 모양 SVG (`favicon.svg`, 머리 로고) | 브라우저 탭에서 알아보게 |
| 첫 화면 | 큰 제목 + 큰 검색창 + ①②③ 안내 카드 | 처음 온 사람이 무엇을 하는 사이트인지 바로 알게 |
| 비교 결과 | 요약 숫자 3칸 + 도서관 카드(순위, "3/4권", 막대, 가진 책 ✓·없는 책 ✕, 주소·전화·운영시간·휴관일) | 숫자만이 아니라 **어느 책이 있는지**를 한눈에 |
| 수집 현황 | 모두 정상이면 접어 두고, 실패·예전 데이터가 있으면 펼친 채로 | 평소에는 결과를 먼저, 문제가 있을 때는 숨기지 않게 |
| 긴 목록 | 도서관 20곳씩 [더 보기] (JS가 꺼져 있으면 모두 보임) | 335곳을 한 번에 그리면 화면이 너무 길다 |
| 상태 색 | 정상 초록 · 실패 빨강 · 일부 실패 노랑 · 0건 회색 | "0건과 실패"를 색으로도 구별 |
| 대출 상태 | 배지를 "어제 대출 가능"·"어제 대출 중"처럼 기준일과 함께, 펼친 칸 아래에 "도서관 홈페이지에서 지금 상태 확인" | 정보나루 값은 전날 기준이라 "지금 빌릴 수 있다"로 읽히면 안 된다 (12-02 본인 확인 4-3에서 발견) |
| 판본 구별 | 펼친 칸의 책마다 출판사·출판년도·ISBN. 같은 제목의 판본을 함께 골랐으면 도서관 카드의 책 이름에도 "(창비 2014)" | 대출 상태는 판본(ISBN)마다 다른데 제목만 보여 구별되지 않았다 (12-03 본인 확인 4-3에서 발견) |
| 휴대폰 폭 | 375px에서 가로 넘침 0 (12-02 확인). 지역 카드가 목록 위로, 찾기 버튼은 목록 끝에도 | 휴대폰으로 보는 사람이 많다 |
| 접근성 | "본문으로 건너뛰기", 현재 메뉴 `aria-current`, 아이콘은 `aria-hidden`, "3/4권"의 뜻은 화면 낭독용 글자로 | 아이콘·색만으로 뜻을 전하지 않게 |
| 운영 화면 숨김 | 바닥글의 "점검: 상태 점검" 링크를 없앴다. `/health`는 버전 없이 상태만 | 방문자에게 필요 없는 화면이고, 버전은 공격에 쓰일 수 있다 |

**쓴 Bootstrap 기능:** 격자(`row`/`col-lg-*`), `form-select`·`form-control`, `btn`, `alert`, `visually-hidden`. 카드·책 목록·배지·요약 숫자는 `app.css`의 `lf-*` 클래스로 직접 만들었다. 수집 현황은 처음에 표였는데, 휴대폰에서 너무 길어져 **목록으로 바꿨다** (4단계 확인 중).

**JS는 편의 기능만:** 세부지역 목록 갱신, 선택 권수 표시, 최소 N권 선택(`onchange`), 도서관 [더 보기]. JS가 꺼져 있어도 서버가 같은 규칙으로 검증하고, 최소 N권은 `<noscript>` [적용] 버튼으로 바꿀 수 있다.

- **외부 글자는 항상 `<c:out>`**: 디자인과 별개로, 화면에 넣는 정보나루 글자는 이스케이프한다 (5.8).

**넣을 그림:** 캡처 1(검색 첫 화면), 4(비교 결과), 9(휴대폰 폭). REPORT_OUTLINE 캡처 목록 참고. 12-02 개편 전 화면과 나란히 놓으면 바뀐 점이 잘 보인다 (개편 전 화면은 커밋 `38535bd`).

✍️ 화면을 직접 써 보고 고치고 싶은 점 한 가지 (9장 한계와 이어짐):

---

## 5.8 (추가) 보안 — 공개 주소로 배포했기 때문에

원문 목표에는 없지만, 실제 주소로 공개했기 때문에 넣은 것들이다. **표 하나 + 코드 한 토막**이면 충분하다.

| 위험 | 대응 | 코드 |
|---|---|---|
| 인증키·DB 비밀번호 노출 | 코드·파일에 값 없음, **서버 환경변수**에서만 읽음. 로그에는 변수 이름만 | `AppConfig`, `Db.open()` |
| 로그·오류에 키가 찍힘 | 요청 주소의 키를 `****`로 가림, 기본 주소를 https로 | `Data4LibClient.mask()`, `DEFAULT_BASE_URL` |
| SQL 주입 | 값은 모두 `?`. ORDER BY는 enum 고정 문자열, `IN (?, …)`의 개수는 검증된 책 수로 | `WishItem.Sort`, `CompareDao.placeholders()` |
| XSS (정보나루가 준 글자에 `<script>`) | 출력은 `<c:out>` / `fn:escapeXml`. 링크·이미지 주소는 http(s)일 때만 | JSP 전체, `Validators.safeHttpUrl()` |
| 이상한 입력 | 서버에서 다시 검증: ISBN 체크 숫자, 지역 코드표, 1–10권, 관심 목록에 있는 책만 | `Validators`, `Selection.check()` |
| 화면 값을 그대로 저장 | 담기 때 책 정보는 ISBN으로 정보나루에 **다시 물어본 것만** 저장 | `BookService.findOrFetch()` |
| 다른 사이트로 튀는 redirect | 돌아갈 주소를 화면에서 받지 않고 서버가 다시 만듦 | `SearchServlet.url()`, `CompareServlet.url()` |
| 방문자끼리 목록이 섞임 | 무작위 ID 쿠키로 목록을 나눔 | `Visitor`, `wish_item.owner_id` |
| 정보나루 한도 소진·남용 | 하루 호출 상한 (기본 500, 환경변수로 조정) | `DailyCapBudget`, `ApiUsageDao` |
| 오류 화면에 서버 정보·SQL 노출 | 앱 오류 화면, SQL 오류 문장은 로그에만 | `Errors.db()`, `error.jsp`, web.xml |
| DB 계정 권한 | 앱 계정은 SELECT·INSERT·UPDATE·DELETE만 (테이블 생성·삭제 불가) | `sql/00_create_database*.sql` |

**코드 ①** — 방문자 쿠키 (`Visitor.id()`, 줄임):
```java
// … 쿠키 lf_id가 있고 32자리 16진수이면 그 값을 쓴다. 없을 때만 아래
id = newId();                                   // SecureRandom 16바이트 → 32자리 16진수
Cookie c = new Cookie(COOKIE, id);              // COOKIE = "lf_id"
c.setPath(req.getContextPath().isEmpty() ? "/" : req.getContextPath());
c.setMaxAge(ONE_YEAR);                          // 1년
c.setHttpOnly(true);                            // 스크립트에서 읽을 수 없음
c.setSecure(req.isSecure());                    // https로 들어오면 https에서만 전송
c.setAttribute("SameSite", "Lax");              // 다른 사이트에서 보낸 POST에는 붙지 않음
resp.addCookie(c);
```

**코드 ②** — 하루 상한을 동시에 여러 요청이 와도 넘지 않게 (`ApiUsageDao.tryUse()`):
```java
// 상한보다 작을 때만 1 늘린다. 한 문장이라 동시에 여러 요청이 와도 상한을 넘지 않는다.
"UPDATE api_usage SET calls = calls + 1 WHERE day = ? AND calls < ?"
return ps.executeUpdate() == 1;      // 1행 바뀌면 호출 허용, 0행이면 오늘 상한 도달
```

**왜:**
- **환경변수**: 과제 요구사항이다 ("API 키와 DB 비밀번호는 서버 환경변수로 관리"). 코드가 GitHub에 올라가도 비밀값은 없다. 내 PC는 Windows 환경변수, 배포 서버는 Render의 Environment 화면이다.
- **로그인 없이 쿠키로 나눈 이유**: 과제 범위에서 회원가입은 과하다. 다만 공개 주소에서 모든 방문자가 한 목록을 함께 고치는 문제는 막아야 했다 (8장 사례 ⑤).
- **상한을 "읽고 비교한 뒤 쓰기"가 아니라 UPDATE 한 문장으로**: 두 요청이 동시에 "아직 499"를 읽고 둘 다 통과하는 일을 막는다.
- **DB 문제로 셀 수 없으면 막지 않는 이유**: 상한은 보호 장치일 뿐이다. DB가 안 되면 어차피 수집·저장도 실패한다 (`DailyCapBudget`).

**확인:**
- 배포 주소에서 쿠키 속성 확인: HttpOnly, Secure, SameSite=Lax.
- 404·405 오류 화면에 서버 버전이 나오지 않는다. 상태 화면(`/health`)도 서버·Java·DB 버전을 보여 주지 않고, 빠진 설정만 이름으로 알린다 (12-02 변경).
- 테스트: `VisitorTest` 2개, `DailyCapBudgetTest` 3개, `ValidatorsTest` 7개, `SelectionTest` 7개.

✍️ TODO 4-1 비밀값 검사 결과 (값이 어디에도 없었는지):

<details><summary>설명할 수 있나? — "쿠키 ID를 다른 사람이 알면?"</summary>

그 사람의 관심 목록을 보고 고칠 수 있다. 다만 128비트 무작위 값이라 추측할 수는 없고, HttpOnly라서 페이지 스크립트로 훔칠 수도 없다. 관심 목록에는 개인정보가 없다는 점도 함께 적는다. 더 지키려면 로그인이 필요하다 (9장 한계).
</details>

---

## 코드 토막 고르는 기준 (쓸 때 참고)

| 절 | 1순위 토막 | 대신 쓸 수 있는 것 |
|---|---|---|
| 5.1 | `pom.xml` provided + exclusion | WAR 안 jar 6개 목록 |
| 5.2 | `LibraryPager.fetchAll` | `Data4LibClient.get` |
| 5.3 | `parseLibSrchByBook` + 실제 JSON | `yesNo` |
| 5.4 | `HoldingDao.saveSuccess` | `WishDao.add`의 1062 처리 |
| 5.5 | `CollectServlet.doPost` | `compare.jsp` 한 토막 |
| 5.6 | **집계 SQL** (꼭 넣기) | `WishItem.Sort` |
| 5.7 | `header.jspf` | 캡처로 대신 |
| 5.8 | `Visitor` 쿠키 | `ApiUsageDao` UPDATE |

- 토막 아래에는 **파일 이름**을 적는다 (예: "그림 5-3. `dao/CompareDao.java`의 집계 SQL").
- 코드 전체는 제출 zip에 있으니, 본문에는 "핵심 줄"만 둔다.
- 주석은 보고서에 맞게 줄이거나 지워도 된다. 단, **코드 자체는 바꾸지 않는다** (실제 동작과 달라지면 안 됨).
