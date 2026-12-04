# 한 번에 몇 권? — 관심 도서 목록으로 도서관 찾기

읽고 싶은 책 여러 권과 지역을 고르면, 그 책들을 **가장 많이 함께 소장한 도서관**부터 보여 주는 웹 서비스입니다.
한 도서관에 가서 여러 권을 한 번에 빌리려고 만들었습니다. 데이터는 [도서관 정보나루](https://www.data4library.kr/) Open API를 씁니다.

- **설치 없이 바로 보기**: https://library-finder-i4io.onrender.com (무료 서버라 첫 접속은 1분쯤 걸릴 수 있습니다)
- **직접 실행하기**: JDK 25, Tomcat 11, MySQL 8, 정보나루 인증키가 필요합니다 → [처음 준비](#처음-준비).
  인증키와 DB 비밀번호는 저장소에 없으니 자신의 값을 환경변수로 넣습니다. 빠진 값이 있으면 화면에 이름이 나옵니다.

```
① 책 검색 (제목 + Enter) → 저자·출판사로 판본을 골라 [담기]           → MySQL: book, wish_item
② 관심 목록에서 비교할 책(1–10권)과 지역 선택 → [이 책들로 도서관 찾기]
     └ 책마다 정보나루 「도서 소장 도서관 조회」를 마지막 페이지까지 → MySQL: library, holding_fetch, holding
③ 결과: DB만 읽어 SQL로 도서관별 집계 → "○○도서관 — 선택한 4권 중 3권 소장" + 책 제목
     └ [대출 상태 보기] → 그 도서관이 소장한 책만 「도서 소장여부 및 대출 가능여부」 → MySQL: loan_check
        → 책별 대출 가능 / 대출 중 / 소장 정보 불일치 / 조회 실패 + 기준일(조회일 전날)
```

## 기술과 버전

| 항목 | 버전 |
|---|---|
| Java | 25 (Temurin 25.0.3) |
| Tomcat | 11.0.27 (Servlet 6.1, JSP 4.0, EL 6.0 — `jakarta.*`) |
| 빌드 | Maven WAR (`target/library-finder.war`) |
| JSTL | Jakarta Standard Tag Library 3.0 (taglib URI `jakarta.tags.core`) |
| DB | MySQL 8.0.44 + JDBC `mysql-connector-j` 9.7.0 (PreparedStatement만 사용) |
| JSON | Jackson `jackson-databind` 2.22.4 (JsonNode → Java record) |
| 화면 | JSP + Bootstrap 5.3.3 · Bootstrap Icons 1.11.3 · Pretendard 글꼴 (CDN) + 공통 스타일 `assets/app.css` |
| 테스트 | JUnit 5.14.4 |

구조는 Servlet(입력 검증·흐름) → Service(수집 규칙) → `Data4LibClient`(HTTP + JSON) / DAO(JDBC) → JSP(JSTL로 출력만)입니다.
JSP는 `WEB-INF/views/` 아래에 있어서 반드시 서블릿을 거칩니다.

```
sql/        00_create_database.sql, 01_schema.sql, 02_region_seed.sql,
            03_multi_visitor.sql(옛 DB 변경), 00_create_database_remote.sql(호스팅 DB)
Dockerfile, docker/start.sh, docker-compose.yml   배포용 (DEPLOY.md)
scripts/    dev-tomcat.ps1 (설치된 Tomcat 설정을 건드리지 않고 WAR 실행)
src/main/java/com/libraryfinder/
  config/   AppConfig(환경변수), StartupListener
  api/      Data4LibClient, Data4LibParser, ApiException, DailyCapBudget(하루 호출 상한), dto/
  dao/      Db, BookDao, WishDao, RegionDao, HoldingDao, LibraryDao, CompareDao(집계 SQL), LoanCheckDao, ApiUsageDao
  service/  Selection(비교 조건 검증), RegionCatalog, HoldingCollector, LibraryPager, CompareService, CompareView, LoanCheckService
  web/      SearchServlet, WishAddServlet, WishlistServlet, WishRemoveServlet, CollectServlet, CompareServlet, LoanCheckServlet, HealthServlet,
            Visitor(방문자 쿠키), Errors(DB 오류 문구)
src/main/webapp/WEB-INF/views/   search.jsp, wishlist.jsp, compare.jsp, health.jsp, error.jsp, common/
src/main/webapp/                 assets/app.css(색·글꼴·모양), favicon.svg, robots.txt
src/test/   단위 테스트 84개 + samples/real/ (정보나루 실제 응답 샘플 6개)
```

## 처음 준비

### 1. 데이터베이스

MySQL Workbench에서 **root**로 차례대로 실행합니다.

1. `sql/00_create_database.sql` — DB `library_finder`와 앱 전용 계정 `libfinder`(SELECT·INSERT·UPDATE·DELETE 권한만)를 만듭니다.
   비밀번호 부분(`'여기에_비밀번호'`)은 **Workbench 편집기에서만 바꿔 실행하고 파일에는 저장하지 않습니다.**
2. `sql/01_schema.sql` — 테이블 8개.
3. `sql/02_region_seed.sql` — 지역 코드 (광역 17 + 세부지역 264, 정보나루 매뉴얼 부록). 여러 번 실행해도 됩니다.
4. **2026-11-27 이전에 DB를 만들었다면** `sql/03_multi_visitor.sql` — 관심 목록을 방문자별로 나누고 호출 수 테이블을 만듭니다.

### 2. 환경변수 (API 키와 DB 비밀번호는 서버 환경변수로만)

| 이름 | 값 |
|---|---|
| `D4L_AUTH_KEY` | 정보나루에서 발급받은 인증키 |
| `DB_URL` | `jdbc:mysql://localhost:3306/library_finder?serverTimezone=Asia/Seoul&characterEncoding=UTF-8` |
| `DB_USER` | `libfinder` |
| `DB_PASSWORD` | 1단계에서 정한 libfinder 비밀번호 (root 비밀번호가 아님) |
| `D4L_DAILY_CAP` | (선택) 정보나루 하루 호출 상한. 기본 500. 넘으면 부르지 않고 저장된 결과만 보여 준다 |
| `D4L_BASE_URL` | (선택) 정보나루 주소를 바꿀 때만. 기본 `https://data4library.kr/api/` (요청 주소에 인증키가 들어가므로 암호화되는 https) |

- 설정하는 곳은 셋 중 하나입니다.
  - Windows 검색 → "계정의 환경 변수 편집" — `scripts/dev-tomcat.ps1`이 여기서 읽습니다.
  - Eclipse: Servers 탭에서 Tomcat 더블클릭 → *Open launch configuration* → **Environment** 탭.
  - 단독 Tomcat: `C:\apache-tomcat-11.0.27\bin\setenv.bat` (프로젝트 폴더 밖, `.gitignore`에도 들어 있음).
- 소스, JSP, 설정 파일, 로그, 샘플 응답 어디에도 값을 적지 않습니다. 정보나루 주소를 로그에 남길 때는 `authKey=****`로 가립니다.
- 앱이 시작할 때 빠진 변수의 **이름만** 로그에 남깁니다. `/health` 화면도 빠진 설정의 **이름만** 알려 주고, 서버·Java·DB 버전은 보여 주지 않습니다.

### 3. 빌드와 실행

- **Eclipse**: *File → Import → Maven → Existing Maven Projects* → 프로젝트 우클릭 *Run As → Maven build…* (Goals: `package`) → *Run As → Run on Server* (Tomcat 11) → `http://localhost:8080/library-finder/`
- **명령줄**: 빌드 후 `powershell -ExecutionPolicy Bypass -File scripts\dev-tomcat.ps1` → `http://localhost:8090/library-finder/`
  - 프로젝트 안 `.dev-tomcat` 폴더를 CATALINA_BASE로 써서, 설치된 Tomcat 설정은 바꾸지 않습니다.
  - `-NoApiKey`: 키 없이 실행 (화면이 DB만 읽는지 확인). `-BaseUrl http://localhost:1/api/`: 일부러 실패시키기.
- 처음 실행하면 주소 뒤에 `/health`를 붙여 열어(운영자용이라 메뉴에는 없음) 필수 설정 4개, DB 연결, 테이블 8개, 지역 코드 17·264, 오늘 정보나루 호출 수를 확인합니다. 하나라도 문제가 있으면 "점검이 필요합니다"와 함께 503으로 응답합니다.

## 배포

**서비스 주소: https://library-finder-i4io.onrender.com** (Render 무료 + TiDB Cloud 무료, 2026-11-27 배포)

실제 주소(https)로 서비스하는 방법은 [DEPLOY.md](DEPLOY.md) — Docker 이미지(Tomcat 11 + JDK 25)를 **Render 무료 + TiDB Cloud 무료(MySQL 호환) + UptimeRobot 핑**으로 올리는 단계별 안내 (`render.yaml`).

## 주소

| 요청 | 하는 일 |
|---|---|
| `GET /robots.txt` | 검색 로봇 차단 (`Disallow: /`) |
| `GET /search?title=&page=` | 책 검색 (결과를 저장하지 않으므로 GET에서 정보나루를 부르는 유일한 화면) |
| `POST /wishlist/add` | 담기 — 서버가 ISBN으로 정보나루에 다시 확인한 책 정보만 저장 |
| `GET /wishlist` | 관심 목록 + 지역 선택 (DB만 읽음) |
| `POST /wishlist/remove` | 빼기 — 관심 목록에서만 지움 (책 정보·수집 기록은 남김) |
| `POST /collect` | 비교 조건 검증 → 책마다 소장 도서관 수집 (7일 안에 받은 것은 생략) → `/compare`로 redirect |
| `GET /compare?isbn=…&region=&dtl=&min=&open=` | 비교 결과 (DB만 읽음) |
| `POST /loan-check` | 도서관 1곳의 대출 상태 조회 (오늘 조회한 것은 생략) → `/compare?…&open=`으로 redirect |
| `GET /health` | 서비스 상태(운영자용, 메뉴에 없음) — 필수 설정(빠진 것만 이름 표시), DB 연결, 테이블·지역 코드 수, 오늘 호출 수. 버전은 표시하지 않음. 문제가 있으면 503 |

POST는 모두 처리 후 redirect합니다(PRG). 그래서 새로고침해도 담기·수집·조회가 다시 실행되지 않습니다.

## 정해 둔 규칙

- **관심 목록은 방문자(브라우저)마다 따로**입니다. 로그인 대신 무작위 ID 쿠키(`lf_id`, HttpOnly·SameSite=Lax)로 나눕니다. 소장·대출 수집 결과는 모두가 함께 씁니다.
- **정보나루 하루 호출 상한**(`D4L_DAILY_CAP`, 기본 500)을 넘으면 정보나루를 부르지 않고, 이미 받아 둔 결과만 보여 줍니다. `/health`에 오늘 호출 수가 나옵니다.

- **"0곳"과 "실패"는 다릅니다.** 정보나루 응답이 정상인데 0건이면 "없음"으로 셉니다. 호출이 실패한 책은 어느 도서관에서도 "없음"으로 세지 않고 "확인 불가"로 따로 표시합니다. 분모(선택한 권수)는 바꾸지 않습니다.
- 한 권의 수집이 실패해도 나머지 책은 계속 모읍니다. 실패하면 예전에 성공한 데이터는 그대로 두고 "최신 수집 실패 · 예전 데이터 사용 중"으로 표시합니다.
- 대출 가능 여부는 정보나루 매뉴얼대로 **조회일 전날 기준**입니다. 집계 숫자에는 넣지 않고 펼친 도서관에서만 보여 줍니다.
  배지에 "어제 대출 가능"처럼 기준일을 붙이고(며칠 지난 조회면 "11-22 대출 가능"), 펼친 칸 아래에 "도서관 홈페이지에서 지금 상태 확인" 버튼을 둡니다.
  실시간 대출 상태는 정보나루에 없고, 도서관마다 다른 대출 시스템에는 공개 API가 없어 연동하지 않았습니다.
- 정보나루에서 온 글자는 모두 `<c:out>` 또는 `fn:escapeXml`로 출력합니다. 표지 이미지는 화면 표시만 하고 저장하지 않습니다 (정보나루 이용 조건).
- 주소창으로 온 값(ISBN, 지역 코드, 도서관 코드, 페이지, 정렬)은 모두 서버에서 다시 검증합니다.

## 테스트

`package`를 실행하면 단위 테스트가 함께 돌아갑니다. DB·네트워크 없이 다음을 검사합니다.
- JSON 파서: 0건, 오류 응답, XML 응답, 필드 누락, Y/N 외의 값.
- 페이지 처리, 입력 검증, 지역 코드 seed와 매뉴얼 대조.
- 집계 결과 묶기, 수집·대출 상태 판정, 주소 조립.

`src/test/resources/samples/real/`에 정보나루 실제 응답을 넣으면 `RealSampleTest`가 자동으로 검사합니다 (방법은 그 폴더의 README).

화면·DB까지 이어지는 확인은 [VERIFY.md](VERIFY.md)에 단계별로 기록했습니다. 인증키 승인 전에는 이 PC 안에서만 도는 가짜 정보나루 서버로, 승인 뒤(2026-11-23)에는 실제 정보나루 데이터로 1–5단계를 확인했습니다. 실제 응답 샘플 6개가 `samples/real/`에 있습니다.

## 가정과 한계

| 항목 | 지금 값 | 근거 |
|---|---|---|
| 사용자 | 로그인 없음, 관심 목록은 방문자(브라우저 쿠키)별 | 과제 범위. 처음엔 1명 전제였으나 공개 배포 때 바꿈 (2026-11-27) |
| 정보나루 하루 호출 | 앱이 500번으로 제한 (`D4L_DAILY_CAP`) | 정보나루의 실제 일일 한도는 공개되어 있지 않음 (2026-11-27 확인) |
| 한 번에 비교할 책 | 1–10권 | 대출 상태 조회 호출 수 제한 |
| 소장 정보 재수집 | 7일 | 매뉴얼에 장서 데이터 갱신 주기가 없음 |
| 소장 도서관 조회 pageSize | 100 | 매뉴얼에 최대값 없음 — 실제로 1000도 받지만 100 유지 |
| 대출 상태 값 | Y/N (그 밖의 값은 "조회 실패") | 매뉴얼에 형식 없음 — 실제 응답으로 확인 (2026-11-23) |
| 라이브러리 버전 | 위 표 | 수업에서 정한 버전 없음 (2026-11-27 확인) |

## 남은 일

- 본인 확인 — [REPORT_NOTES.md](REPORT_NOTES.md)의 "내가 확인할 것" (결과 도서관을 도서관 홈페이지에서 확인 등). 정보나루 일일 호출 한도는 마이페이지·매뉴얼·웹 검색 모두에서 공개 수치를 찾지 못했다 (2026-11-27).
- 1단계 개발용 화면(`/dev/holdings`, `/dev/collect`, `/dev/raw`)은 실제 데이터 검증을 마치고 2026-11-27에 지웠습니다. 그 화면으로 한 검증 기록은 VERIFY.md에 남아 있습니다.

## 문서

- [ASSIGNMENT.md](ASSIGNMENT.md) — 과제 원문
- [PLAN.md](PLAN.md) — 설계 (API 정리, 테이블, 요청 흐름, 집계 기준, 실패와 0건)
- [VERIFY.md](VERIFY.md) — 단계별 검증 기록
- [DEPLOY.md](DEPLOY.md) — 공개 배포 (Render + TiDB Cloud + UptimeRobot)
- [REPORT_NOTES.md](REPORT_NOTES.md) — 보고서용: AI가 만든 코드와 직접 확인할 것

데이터 출처: 도서관 정보나루 Open API — 도서 검색, 도서 소장 도서관 조회, 도서관별 도서 소장여부 및 대출 가능여부.
