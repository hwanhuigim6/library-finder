# VERIFY — 단계별 검증 기록

PLAN.md 9장의 검증표를 실제로 돌린 결과를 여기에 적는다. "통과"는 직접 확인한 것만 쓴다.

---

## 실행 방법

### A. Eclipse (수업 환경)
1. *File → Import → Maven → Existing Maven Projects* → `pom.xml`이 있는 이 프로젝트 폴더.
2. *Window → Preferences → Server → Runtime Environments*에서 Tomcat 11 런타임 경로를 `C:\apache-tomcat-11.0.27`로 맞춘다 (지금은 11.0.4로 등록되어 있음).
3. 프로젝트 우클릭 → *Run As → Run on Server* → Tomcat v11.0.
4. 환경변수: Servers 탭에서 서버 더블클릭 → *Open launch configuration* → **Environment** 탭에 4개 추가 → 서버 재시작.
5. 주소: `http://localhost:8080/library-finder/health`

### B. 명령줄 (설치된 Tomcat 설정을 건드리지 않음)
1. 빌드: Eclipse에서 프로젝트 우클릭 → *Run As → Maven build…* → Goals에 `package`. (`mvn` 명령은 이 PC에 없음)
2. 실행: `powershell -ExecutionPolicy Bypass -File scripts\dev-tomcat.ps1` → `http://localhost:8090/library-finder/health`
   - 프로젝트 안 `.dev-tomcat` 폴더를 CATALINA_BASE로 쓴다. 환경변수는 Windows 사용자 환경변수에서 물려받는다.

### 환경변수 4개

| 이름 | 값 |
|---|---|
| `D4L_AUTH_KEY` | 정보나루에서 발급받은 인증키 |
| `DB_URL` | `jdbc:mysql://localhost:3306/library_finder?serverTimezone=Asia/Seoul&characterEncoding=UTF-8` |
| `DB_USER` | `libfinder` |
| `DB_PASSWORD` | `sql/00_create_database.sql`을 실행할 때 정한 비밀번호 |

- 넣는 곳: Eclipse라면 위 A-4. 명령줄이라면 Windows 검색 → "계정의 환경 변수 편집".
- PowerShell 창에 `$env:DB_PASSWORD = '...'`로 직접 치면 명령 기록 파일에 남을 수 있으니 피한다.
- 선택: `D4L_BASE_URL` — 정보나루 주소를 바꿀 때만 (https 시험, 일부러 실패시키는 시험).

---

## 0단계 — 뼈대 (2026-11-22)

| # | 확인 | 결과 |
|---|---|---|
| 1 | `package` → `target/library-finder.war`. `WEB-INF/lib`에 JSTL·Connector/J·Jackson이 있고 servlet-api는 없음 | **통과.** lib = jackson 3개, JSTL api·구현, mysql-connector-j. 처음 빌드 때 `jakarta.el-api 5.0`(Tomcat 11은 EL 6.0 내장)과 `protobuf-java`(X DevAPI용)가 딸려 와서 pom에서 제외함 |
| 2 | JSTL 출력 | **통과.** `/health`에서 `<c:out>`이 `<b>…</b>`를 글자 그대로 출력 → JSTL 동작 + HTML 이스케이프 |
| 3 | 환경변수가 없을 때 로그에 이름만 | **통과.** 시작 로그: `설정되지 않은 환경변수: [D4L_AUTH_KEY, DB_URL, DB_USER, DB_PASSWORD]`. 화면도 설정 여부만 표시 |
| + | 단위 테스트 | **33개 모두 통과** (2026-11-22). 처음에는 `RealSampleTest`가 샘플이 없어 건너뛰었으나, 실제 오류 응답 샘플 2개를 넣은 뒤 건너뛰지 않고 통과 |
| + | Tomcat 11.0.27 + JDK 25에서 배치·JSP 컴파일 | **통과.** record를 JSP EL로 읽음 (Tomcat 11의 RecordELResolver) |
| + | 입력 검증 | **통과.** 하이픈 섞인 ISBN 정리 / 체크 숫자 틀린 ISBN 거부 / region=11 + dtl=31010 거부 / `/dev/collect` GET → 405 / `/dev/raw?api=evil` → 400 / 키 없이 `/dev/raw` → 502 |
| + | PRG | **통과.** `POST /dev/collect` → 302 → `/dev/holdings`, 메시지는 한 번만 표시 |
| + | 세션 ID 노출 | **통과.** 주소에 `;jsessionid` 없음, 쿠키 `HttpOnly` |
| + | DB 연결과 테이블 7개 | **통과 (2026-11-22).** 사용자 환경변수 4개 설정 → `/health`: 4개 "설정됨", `libfinder` 계정으로 MySQL 8.0.44 "연결됨", "필요한 테이블 7개가 모두 있습니다". 시작 로그 `필수 환경변수 확인 완료` |

---

## 1단계 — 실제 책 한 권 → 소장 도서관 수집 → DB 저장 → JSP 재조회

코드는 완성. **2026-11-23 인증키 승인 후 실제 데이터로 검증했다** (아래 결과 칸).
※ 아래 방법에 나오는 개발용 화면(`/dev/holdings`, `/dev/collect`, `/dev/raw`)은 검증을 마치고 2026-11-27에 지웠다. 결과는 기록으로 남긴다.

### 준비
1. 정보나루 회원가입 → 인증키 신청·발급. **마이페이지에서 일일 호출 한도를 확인해 아래 "확인한 사실"에 적는다.**
2. MySQL Workbench(root)에서 `sql/00_create_database.sql` 실행 — 비밀번호 부분은 편집기에서만 바꾸고 파일에 저장하지 않는다. 이어서 `sql/01_schema.sql`, `sql/02_region_seed.sql`(지역 코드, 3단계) 실행.
3. 환경변수 4개 설정 → 서버 재시작 → `/health`에서 4개 모두 "설정됨", DB "연결됨", "필요한 테이블 7개가 모두 있습니다".

### 실행
4. `/dev/holdings`에서 실제 책 ISBN + 서울(11) → [수집].
5. "정보나루 원본 응답 보기" → 브라우저에서 저장 → `src/test/resources/samples/real/libSrchByBook_<ISBN>_11.json`. 키가 없는지 열어 확인. 같은 방법으로 `srchBooks_<ISBN>.json`, 틀린 키로 받은 `error_badkey.json` (방법은 그 폴더의 README).
6. 다시 `package` → `RealSampleTest`가 **건너뛰지 않고 통과**해야 한다. 실패하면 파서의 가정(JSON 모양·오류 형식)이 틀린 것이니 `Data4LibParser`를 고친다.

### 검증표

DB 확인용 SQL:
```sql
SELECT f.fetch_id, f.region, f.dtl_region, f.num_found, f.succeeded_at, f.last_attempt_at, f.last_error,
       COUNT(h.lib_code) AS saved
FROM holding_fetch f LEFT JOIN holding h ON h.fetch_id = f.fetch_id
WHERE f.isbn13 = '여기에ISBN'
GROUP BY f.fetch_id;
```

| # | 확인 | 방법 | 통과 기준 | 결과 |
|---|---|---|---|---|
| 1 | 수집 건수 | 위 SQL의 `num_found`와 `saved` | 같다 (화면에도 "numFound와 일치") | **통과 (2026-11-23).** 『소년이 온다』(창비 2014, 9788936434120) × 서울: `num_found` 321 = `saved` 321, 화면 "numFound와 일치" |
| 2 | 페이지 처리 | 소장 도서관이 100곳 넘는 인기 도서 + 서울. 서버 로그 `정보나루 호출: …pageNo=2` | 2페이지 이상 호출, 건수 일치 | **통과.** pageSize 100으로 pageNo 1–4 호출 (서버 로그), 321곳 일치. 한 번 수집에 약 3초 |
| 3 | 다시 실행 | '강제 재수집'으로 두 번 | `saved` 그대로, holding_fetch 1행 | **통과.** 강제 재수집 두 번 → `saved` 321 그대로, holding_fetch 1행, library 321행 |
| 4 | 화면이 DB에서 읽는지 | `D4L_AUTH_KEY`를 지우고 재시작 → `/dev/holdings?isbn=…&region=11` | 목록이 그대로 보인다 | **통과.** `-NoApiKey`로 재시작 → `/dev/holdings` 목록 321행 그대로, `/health` "D4L_AUTH_KEY 없음" |
| 5 | 정상 0건 | 소장 0곳인 조합 (드문 책 + 작은 세부지역) | 배지 "정상", `num_found = 0`, 화면 "0곳 (정상 결과)" | **통과.** 『바다에서 온 소년』(9791124038338) × 경북 울릉군(37630): 배지 "정상", numFound 0, DB 0행, "numFound와 일치" |
| 6 | 실패 | `D4L_BASE_URL=http://localhost:1/api/`로 재시작 → 강제 재수집. 또는 틀린 키 | 배지 "최신 수집 실패 · 예전 데이터", `saved` 그대로, `last_error` 기록 | **통과.** `-BaseUrl http://localhost:1/api/`로 재시작 → 강제 재수집 → "최신 수집 실패 · 예전 데이터 사용 중", `saved` 321 그대로, `last_error` "네트워크 오류: 정보나루 서버에 연결하지 못했습니다 (…)". 틀린 키 경우는 `error_badkey.json` 샘플과 파서 테스트로 대신 |
| 7 | 실제와 맞는지 | 목록 중 2곳을 도서관 홈페이지에서 검색 | 실제로 소장 | **본인 확인 필요** (REPORT_NOTES.md). 후보: 가락몰도서관(송파구), 갈산도서관 |
| 8 | 한글 | 도서관명·주소 | DB·화면 모두 깨짐 없음 | **통과.** DB·화면 모두 정상 (예: "가락몰도서관 / 서울특별시 송파구 양재대로 932") |

참고: "format=json 빠뜨림 → XML 응답 → 실패" 경우는 단위 테스트(`XML_응답은_실패다…`)가 맡는다.

### 확인한 사실 (PLAN.md 2.5절 미확인 항목)

| 항목 | 확인 방법 | 결과 |
|---|---|---|
| JSON 중첩 모양 (`libs[].lib`, 숫자 형식) | 저장한 샘플 | **확인 (2026-11-23).** `docs[].doc`, `libs[].lib` 꼴. numFound·resultNum은 숫자, libSrchByBook의 pageNo·pageSize와 srchBooks의 loan_count는 문자열 → 파서 가정과 같음. 실제 샘플 6개로 RealSampleTest 통과 |
| 오류 응답 형식 | `error_badkey.json`, `error_inactive.json` + RealSampleTest | **확인.** HTTP 200 + `{"response":{"errCode":"…","error":"…"}}`. 파서 가정(`response.error`)과 같음, RealSampleTest 통과. 본 값: 틀린 키 `authErr` "인증정보가 일치하지 않습니다.", 승인 대기 키 `vitalizationErr` "API 활성화 상태가아닙니다." |
| `Accept` 헤더 | 같은 주소를 `Accept: application/json` 있이/없이 curl | **확인.** 헤더가 있으면 **HTTP 406** (text/html). 없으면 200 JSON. → `Data4LibClient`에서 헤더 제거 (format=json으로만 정함) |
| 일일 호출 한도 | 정보나루 마이페이지, 매뉴얼, 웹 검색 | **공개 수치를 찾지 못함 (2026-11-27).** 마이페이지에 표시 없음(본인 확인), 매뉴얼 v20260620에도 없음, 웹 검색에서도 공식 수치 없음. 그래서 앱은 수집 7일·대출 상태 하루 단위로 다시 부르지 않게 해 호출을 아낀다. 실제 검증에 쓴 호출은 약 55번, 한도 초과 오류는 없었음 |
| libSrchByBook pageSize 최대값 | `/dev/raw?…&pageSize=1000` → `resultNum` 확인 | **확인.** pageSize=1000 → resultNum 321 (한 페이지에 전부). 최대값은 적어도 321 이상. 앱은 100을 유지 (321곳 = 4번 호출, 약 3초) |
| https 지원 | `D4L_BASE_URL=https://data4library.kr/api/` → `/dev/raw` | **확인.** `https://data4library.kr/api/`도 같은 JSON → **기본 주소를 https로 바꿨다** (인증키가 든 요청 주소가 암호화됨) |

---

## 2단계 — 화면 1: 검색 + 담기 (2026-11-22)

코드: `SearchServlet`(GET /search), `WishAddServlet`(POST /wishlist/add), `WishDao`, `SearchRow`, `util/Paging`, `views/search.jsp`. 첫 화면 `/` → `/search`.
단위 테스트 **44개 모두 통과** (추가: `PagingTest` 5, `SearchServletTest` 3, `ValidatorsTest` +2, `Data4LibClientTest` +1).

### A. 가짜 정보나루 서버로 확인 (화면·DB 연결)

인증키가 승인 대기라 실제 검색을 할 수 없어서, 이 PC 안(127.0.0.1)에서만 도는 가짜 `srchBooks` 서버를 잠깐 띄우고 `D4L_BASE_URL`을 그쪽으로 돌려 확인했다.
가짜 서버의 JSON 모양은 파서의 [가정]과 같으므로 **화면 흐름만 확인한 것**이고, 실제 응답 모양은 B에서 확인한다.
가짜 책 ISBN은 `2999…`(실제 ISBN은 978/979로 시작)로 만들었고, 확인 뒤 book·wish_item에서 지웠다 (지금 두 테이블 모두 0행).

| 확인 | 결과 |
|---|---|
| `/` → `/search` | **통과** (302) |
| 페이지: 45건 검색 → 1쪽 "1–20", 2쪽 "21–40"(첫 항목이 21번째 책), 3쪽 "41–45", "2 / 3 페이지" | **통과** |
| 판본 구별: 같은 제목 3권이 출판사·출판년도·권으로 구별됨 | **통과** |
| 정상 0건: "‘없음’에 대한 검색 결과가 없습니다 (정보나루 응답 정상, 0건)" | **통과** |
| 실패(HTTP 500): "검색하지 못했습니다 … 결과가 0건이라는 뜻은 아닙니다 / HTTP 오류: HTTP 500" — 0건과 다른 메시지 | **통과** |
| `page=abc` → 1쪽, `page=99` → "이 페이지에는 결과가 없습니다 (전체 45건, 3페이지)", 101자 검색어 → 거부 | **통과** |
| 정보나루 글자에 `<b>`, `<script>`, `"`, `&` → 모두 글자 그대로 (`&lt;script&gt;`) | **통과** |
| 검색어 `<b>x</b>">` → 입력칸에 이스케이프되어 다시 표시 | **통과** |
| 표지 주소가 `javascript:` → `<img>`를 만들지 않음 / ISBN 없는 책 → [담을 수 없음] | **통과** |
| 같은 책 두 번 담기 → 두 번째는 "이미 관심 목록에 있습니다", **DB wish_item 1행** (mysql로 확인), 두 번째에는 정보나루를 부르지 않음 (가짜 서버 로그 1회) | **통과** |
| 다른 판본 담기 → 2행, [담김] 2개, "관심 목록 2권" | **통과** |
| 형식 틀린 ISBN → 거부 / 정보나루에 없는 ISBN → "찾을 수 없어 담지 않았습니다 (결과 0건)", 저장 안 함 | **통과** |
| PRG: 담기 → 302 → `/search?title=…#book-ISBN`, 메시지는 한 번만 / `GET /wishlist/add` → 405 | **통과** |
| DB 한글 (book.title, publisher) | **통과** |

### B. 실제 정보나루 (인증키 승인 대기 중)

| 확인 | 결과 |
|---|---|
| `/search?title=소년이 온다` | 실패 메시지 + "정보나루 오류 응답: API 활성화 상태가아닙니다." — 0건 메시지와 구별됨 |
| 담기 (9788936434120) | "책 정보를 확인하지 못해 담지 않았습니다 — …" , 저장 안 함 |

### 키 승인 후 할 일 (PLAN.md 9장 2단계 검증을 실제 데이터로)

| # | 확인 | 결과 |
|---|---|---|
| 1 | 같은 제목의 여러 판본이 저자·출판사로 구별된다 (예: 고전 소설) | **통과 (2026-11-23).** "소년이 온다": 창비 2014 / 2017 권 1 / 2017 권 2 / 2020이 출판년도·권으로 구별됨 |
| 2 | 2페이지 첫 항목 = 1페이지 결과 다음 순서 (대출건수순) | **통과.** 총 82건, 1쪽 1–20, 2쪽 21–40, 두 쪽 사이 겹치는 ISBN 없음, "2 / 5 페이지" |
| 3 | 같은 책 두 번 담기 → wish_item 1행 | **통과.** 두 번째는 "이미 관심 목록에 있습니다", wish_item에서 9788936434120은 1행 |
| 4 | 결과 0건 검색어와 틀린 키(`authErr`)가 다른 메시지 | **통과.** 없는 제목 → "검색 결과가 없습니다 (정보나루 응답 정상, 0건)". 실패 쪽은 승인 대기 키(vitalizationErr)의 실제 화면으로 확인. 틀린 키(authErr)는 샘플과 파서 테스트로 대신 |
| 5 | 실제 제목·저자에 특수문자가 있어도 깨지지 않음 | **통과.** 제목의 `:` 등이 그대로 표시됨 (예: "소년이 온다 :한강 장편소설") |
| 6 | 샘플 저장: `/dev/raw?api=srchBooks&title=소년이 온다` → `samples/real/srchBooks_title.json`, `/dev/raw?api=srchBooks&isbn13=9788936434120` → `srchBooks_9788936434120.json` → RealSampleTest | **통과.** 저장한 파일에 키가 없음을 확인 (사용자 환경변수 값과 비교, 값은 출력 안 함), RealSampleTest 통과 |

---

## 3단계 — 화면 2: 관심 목록 + 지역 선택 (2026-11-22)

코드: `WishlistServlet`(GET /wishlist), `WishRemoveServlet`(POST /wishlist/remove), `CollectServlet`(POST /collect — 이 단계에서는 **검증까지만**), `service/Selection`(비교 조건 검증), `service/RegionCatalog`, `dao/RegionDao`, `WishDao.list/remove`, `views/wishlist.jsp`. 메뉴에 [관심 목록] 추가.
지역 코드: `sql/02_region_seed.sql` (광역 17 + 세부지역 264). libfinder 계정으로 실행했다 (`mysql --default-character-set=utf8mb4`).
단위 테스트 **58개 모두 통과** (추가: `RegionSeedTest` 4, `SelectionTest` 7, `WishlistServletTest` 3).

### 지역 코드표를 매뉴얼에서 옮긴 방법

- 매뉴얼 PDF의 텍스트에서 페이지 경계마다 이름 열이 코드 열보다 한두 줄 밀려 있다 (예: 64쪽 첫 코드 11250의 이름 "강동구"가 다른 줄에 있음). 그래서 줄 단위로 맞추지 않고, 코드와 이름을 각각 순서대로 모아 차례로 짝지었다.
- 페이지마다 코드 수 = 이름 수 (24, 37 ×6, 20 → 합계 266). 페이지 경계 근처를 중심으로 21개 코드를 매뉴얼 표와 하나씩 대조했고, 그 값을 `RegionSeedTest`에 넣었다.
- 매뉴얼 266행 중 "(코드삭제)" 2행(23030 인천 남구, 37310 경북 군위군)은 넣지 않았다 → **264개**. 군위군은 대구(22520)로 옮겨져 있다.
- DB: 광역 17 · 세부지역 264 · 앞 두 자리와 소속 광역이 다른 행 0 (mysql로 확인). 상태 점검 화면에도 "광역 17개 · 세부지역 264개"로 나온다.

### 가짜 정보나루 서버로 확인

2단계와 같은 방법 (127.0.0.1의 가짜 서버, 가짜 책 ISBN `2999…`). 가짜 `libSrchByBook`은 "소장 0곳(정상 0건)"만 돌려준다. 확인 뒤 가짜 행을 모두 지웠다 (book·wish_item·holding_fetch·holding·library·loan_check 0행, region 281행).

| PLAN.md 9장 3단계 | 확인 | 결과 |
|---|---|---|
| 지역 select = region 표 | 광역 option 17, 세부지역 option 264, optgroup 17, 강남구(11230)는 서울 optgroup 안 | **통과** |
| 광역과 안 맞는 세부지역 거부 | 주소창 `/wishlist?region=11&dtl=31010` → "주소의 세부지역이 서울에 속하지 않아…" 경고, 서울만 선택 / `POST /collect` region=11, dtl=31010 → "세부지역이 고른 광역 지역(서울)에 속하지 않습니다 (세부지역 코드 31010)." / `region=99` → 경고, 선택 없음 / 광역 없이 세부지역만 → 경고 | **통과** |
| 0권, 11권 거부 | 0권 → "비교할 책을 1권 이상 고르세요." / 11권 → "한 번에 10권까지 … (지금 11권 선택)" / 브라우저에서 12권 체크 후 버튼 → 같은 거부, 체크 12개·지역 그대로 유지 | **통과** |
| [빼기] 후에도 book·수집 기록 남음 | 가짜 책에 `/dev/collect`로 수집 기록을 만든 뒤 빼기 → wish_item 0행, **book 1행, holding_fetch 1행 그대로** (mysql로 확인) | **통과** |

그 밖에 확인한 것

| 확인 | 결과 |
|---|---|
| 빈 목록 → "아직 담은 책이 없습니다" + [책 검색에서 담기] | **통과** |
| 10권 넘게 담겨 있으면 처음에 아무것도 체크하지 않음 (10권 이하면 모두 체크) | **통과** |
| 정상 3권 · 서울 강남구 → "조건 확인 완료: 3권 · 서울 강남구. … 4단계에서 연결합니다." 후 체크·지역·정렬 유지 | **통과** |
| 같은 ISBN 두 번 → 1권으로 셈 / 관심 목록에 없는 책·체크 숫자 틀린 ISBN·광역 없음 → 각각 거부 | **통과** |
| 빼기: 고르던 체크·지역·정렬 유지(뺀 책만 체크에서 빠짐) / 다시 빼기 → "이미 관심 목록에 없습니다" / 형식 틀린 ISBN → 경고 | **통과** |
| 돌아갈 주소에 줄바꿈·다른 사이트 값을 넣어도 `/wishlist?sel=1`로만 돌아감 | **통과** |
| 제목에 `<script>` → 글자 그대로, `javascript:` 표지 → `<img>` 없음 | **통과** |
| Enter로 제출될 때의 기본 버튼 = [이 책들로 도서관 찾기] (폼에서 첫 submit 버튼, [빼기]가 아님) | **통과** |
| 정렬: 제목순(가짜 책 01→12) / 담은 순(마지막에 담은 책이 맨 위) / 모르는 `sort` 값 → 담은 순 | **통과** |
| `GET /collect`, `GET /wishlist/remove` → 405 | **통과** |
| 브라우저: 광역을 서울로 고르면 세부지역은 서울 25개만 고를 수 있음, 강남구를 고른 뒤 경기로 바꾸면 세부지역이 "전체"로 돌아감, 선택 권수가 0권·11권 이상이면 빨간 안내 | **통과** |
| 휴대폰 폭(375px): 가로 스크롤 없음, 지역 카드가 목록 위, 목록 끝에도 [도서관 찾기] | **통과** |
| 실제 환경변수로 다시 띄운 화면 → 빈 목록 안내 정상 | **통과** |

### 4단계로 넘기는 것

- `CollectServlet`의 통과 분기에 수집(책마다 `HoldingCollector.collect`)과 `/compare` redirect를 붙인다.

---

## 4단계 — 여러 권 수집 + 화면 3 비교 결과 (2026-11-22)

코드
- `CollectServlet`(POST /collect): 검증을 통과하면 책마다 `HoldingCollector.collect`를 실행하고 `/compare`로 redirect한다.
- `CompareServlet`(GET /compare): DB만 읽는다.
- `dao/CompareDao`: 집계 SQL, 수집 현황, 도서관별 소장 ISBN.
- `service/CompareView`, `service/CompareService`, `BookDao.findAll`, `views/compare.jsp`.

단위 테스트 **67개 모두 통과** (추가: `CompareViewTest` 4, `CompareServletTest` 3, `CompareDaoTest` 2).

### 가짜 정보나루 서버로 확인

2단계·3단계와 같은 방법(127.0.0.1의 가짜 서버)이고, 이번에는 가짜 `libSrchByBook`이 책마다 정해진 도서관 목록을 돌려준다.

| 책 | 소장 도서관 | 확인 용도 |
|---|---|---|
| 책1 | 1–120번 (120곳) | pageSize 100 → 2페이지 |
| 책2 | 1–10번, 50–60번 | 책1과 겹침 |
| 책3 | 5–15번 | 책1·책2와 겹침 |
| 책4 | 1–3번 | |
| 책6 | 0곳 | 정상 0건 |

- 세부지역을 주면 번호가 3의 배수인 도서관만 돌려준다.
- 확인용 스위치로 특정 책을 HTTP 500으로 실패시킬 수 있다.
- 가짜 도서관 코드는 `FAKE…`이다. 확인 뒤 가짜 행을 모두 지웠다 (book·wish_item·holding_fetch·holding·library·loan_check 0행, region 281행).

"MySQL 집계"는 `CompareDao.aggregateSql`과 같은 SQL을 mysql 명령줄에서 직접 실행한 결과다 (Workbench에서 돌리는 것과 같음). 화면의 (도서관 코드, 소장 권수) 목록과 **순서까지** 비교했다.

| PLAN.md 9장 4단계 | 확인 | 결과 |
|---|---|---|
| 집계 SQL 결과 = 화면 숫자 | 책 1–3, 서울 전체: 120곳 (3권 6곳 · 2권 20곳 · 1권 94곳). 화면 = 손으로 계산한 기대값 = MySQL 직접 실행 결과. 4권 선택일 때도 같음 | **통과** |
| 한 권만 실패 → "1권 확인 불가", 다른 책 숫자 그대로 | 책4를 실패시키고 책 1–4로 찾기 → 책4 "확인 불가", 도서관마다 "· 1권 확인 불가", 소장 권수는 3권일 때와 같고 분모만 4 | **통과** |
| 7일 안에 다시 수집하면 API를 부르지 않음, [다시 수집]은 부름 | 같은 조건으로 다시 찾기 → 가짜 서버 호출 0번, Tomcat 로그 `수집 생략(신선함)` 3줄, 안내 "최근 7일 안에 받은 데이터 사용 3권 (API 호출 안 함)". 책2만 [다시 수집] → 책2 1번 호출. [모두 다시 수집] → 5번 (책1 2페이지 + 3권) | **통과** |
| 결과 화면 새로고침해도 수집 안 함 (PRG) | `/compare`를 3번 다시 열기 → 가짜 서버 호출 0번 | **통과** |
| "최소 N권" = HAVING | 최소 2권 → 26곳, 3권 → 6곳. 둘 다 MySQL `HAVING COUNT(DISTINCT f.isbn13) >= N` 결과와 같음 | **통과** |

그 밖에 확인한 것

| 확인 | 결과 |
|---|---|
| 수집 후 `/compare?region=11&isbn=…`로 redirect, 책1은 2페이지 호출 (가짜 서버 로그) | **통과** |
| 도서관마다 "선택한 3권 중 3권 소장" + 소장 책 제목, 수집은 됐지만 그 도서관에 없는 책은 "없음: …" | **통과** |
| 예전 데이터: 책2를 실패시키고 [다시 수집] → "최신 수집 실패 · 예전 데이터 사용 중" + 실패 사유. 소장 숫자는 예전 데이터 그대로 | **통과** |
| 책4가 확인 불가일 때 다음 찾기에서 자동으로 다시 시도 (성공한 적이 없으므로 7일 규칙에 걸리지 않음) | **통과** |
| 세부지역(서울 강남구)은 서울 전체와 따로 수집·집계 | **통과** |
| 정상 0곳 → "소장한 도서관이 없습니다 (정보나루 응답 정상, 0곳)" / 모두 실패 → "소장 도서관이 0곳이라는 뜻은 아닙니다" — 서로 다른 메시지 | **통과** |
| 주소창으로 수집한 적 없는 지역을 열면 "아직 수집하지 않았습니다" + [지금 수집하기], 호출 0번 | **통과** |
| `/compare` 주소 검증: 광역과 안 맞는 세부지역, 관심 목록에 없는 책, 0권 → 오류 안내 | **통과** |
| `min=9` → 선택 권수로 맞춤, `min=abc` → 1 | **통과** |
| 도서관 이름의 `<b>` → 글자 그대로, `javascript:` 홈페이지 → 링크 없음 | **통과** |
| 브라우저: 관심 목록 [도서관 찾기] → 결과 화면, 책별 [다시 수집], 휴대폰 폭(375px)에서 가로 스크롤 없음 | **통과** |

고친 점
- 수집 현황을 표로 그렸더니 휴대폰 폭에서 칸이 좁아져 한 행이 아주 길어졌다 → 줄바꿈되는 목록으로 바꿨다.
- 수집 로그가 `region=1111230`처럼 광역과 세부지역을 붙여 썼다 → `region=11 dtl=11230`으로 고쳤다.

### 키 승인 후 할 일 (실제 데이터)

| # | 확인 | 결과 |
|---|---|---|
| 1 | 실제 책 3–4권(예: 『소년이 온다』 등)으로 서울 전체 수집 → MySQL에서 집계 SQL 직접 실행 → 화면 숫자와 같음 | **통과 (2026-11-23).** 한강 4권(소년이 온다·채식주의자·작별하지 않는다·희랍어 시간) × 서울 전체: 책별 numFound = 저장 행 (321·293·319·269). 화면 335곳 = MySQL 직접 실행 결과 (순서까지). 4권 228곳 · 3권 80곳 · 2권 23곳 · 1권 4곳. 최소 2·3·4권 = 331·308·228곳, HAVING 결과와 같음 |
| 2 | 결과 상위 도서관 1–2곳이 정보나루 사이트나 도서관 홈페이지에서 실제로 그 책들을 소장 | **본인 확인 필요** (REPORT_NOTES.md). 후보: 가락몰도서관 (4권 소장, 대출 상태 모두 "대출 가능") |
| 3 | 10권 수집에 걸리는 시간 (책마다 차례로 호출) | **부분 확인.** 4권 강제 수집 9.5초 (정보나루 14번 호출). 10권은 재지 않음 — 책당 2–3초로 보면 20–30초 예상. 7일 안에 다시 찾기 0.1초 (호출 0번) |

---

## 5단계 — 도서관 펼치기 + 대출 가능 여부 (2026-11-22)

코드
- `LoanCheckServlet`(POST /loan-check): 비교 조건을 다시 검증하고, 도서관 코드가 이 조건의 수집 결과에 있는 소장 도서관인지 확인한다. 그 도서관이 소장한 선택 책만 조회한 뒤 `/compare?…&open=코드#lib-코드`로 redirect한다.
- `service/LoanCheckService`: 오늘 성공한 조회가 있으면 부르지 않는다.
- `service/LoanStatus`: 대출 가능 / 대출 중 / 소장 정보 불일치 / 대출 상태 조회 실패.
- `dao/LoanCheckDao`, `CompareDao.heldIsbns`, `Data4LibClient.bookExist`, `Data4LibParser.parseBookExist`.
- `CompareServlet`: `open` 값은 저장된 loan_check만 읽어 펼친다.

단위 테스트 **76개 모두 통과** (추가: `BookExistParserTest` 5, `LoanCheckTest` 4).

bookExist 응답 모양(`response.result.hasBook / loanAvailable`)과 값 형식(Y/N)은 아직 **[가정]**이다. 파서는 Y/N과 true/false만 받고, 그 밖의 값은 추측하지 않고 "조회 실패"로 처리한다. 키 승인 뒤 `/dev/raw?api=bookExist&…`로 샘플을 저장하면 `RealSampleTest`가 검사한다.

### 가짜 정보나루 서버로 확인

4단계와 같은 가짜 서버에 `bookExist`를 추가했다.
- (도서관 번호 + 책 번호)가 짝수면 대출 가능, 홀수면 대출 중이다.
- FAKE005 × 책3만 `hasBook=N`(소장 정보 불일치 확인용)이다.
- 확인용 스위치로 특정 책의 조회를 HTTP 500으로 실패시킬 수 있다.

책 1–3을 서울 전체로 수집한 뒤 확인했고, **30개 항목 모두 통과**했다. 확인 뒤 가짜 행을 모두 지웠다 (loan_check 포함 0행, region 281행).

| PLAN.md 9장 5단계 | 확인 | 결과 |
|---|---|---|
| 펼친 도서관 1곳 × 소장한 선택 책 수만큼만 호출 | FAKE005(책 1·2·3 소장) → bookExist 3번. FAKE001(책 1·2만 소장) → 2번, 칸도 2개. 다른 도서관을 펼치면 앞의 도서관은 닫힘 | **통과** |
| 같은 날 다시 펼치면 호출 0번 | 같은 도서관 [대출 상태 보기] 다시 → 0번 + "오늘 이미 조회한 대출 상태" 안내. 펼친 화면 새로고침 2번 → 0번. GET `open=` → 저장된 결과로 펼침, 0번 | **통과** |
| 기준일 = 조회일 − 1일 | 화면 "2026-11-21 기준 (정보나루, 조회일 전날 상태) · 조회 2026-11-22 …". DB에서 `basis_date ≠ DATE(checked_at) − 1`인 행 0 | **통과** |
| hasBook=N → "소장 정보 불일치" | FAKE005 × 책3 → "소장 정보 불일치" + 설명. 도서관의 "3권 소장" 숫자는 그대로 (집계는 수집 데이터 기준) | **통과** |
| 한 권만 조회 실패 → 그 칸만 실패 | 책2를 실패시키고 FAKE010 → 책2 칸만 "대출 상태 조회 실패" + 사유, 책 1·3은 정상 판정. 안내 "3권 중 1권 조회 실패". 복구 후 다시 → 실패했던 책2만 1번 호출 | **통과** |

그 밖에 확인한 것

| 확인 | 결과 |
|---|---|
| 어제 조회한 기록은 오늘 다시 부름. 그때 실패하면 어제 결과(대출 중, 기준일 이틀 전)를 보여 주고 "최신 조회 실패 — 위는 이전 조회 결과입니다" 표시 (DB의 조회 시각을 하루 앞당겨 확인) | **통과** |
| 소장 도서관이 아닌 코드(FAKE150) / 형식이 틀린 코드(`<script>`) / 광역과 안 맞는 세부지역 → 호출 0번, 각각 안내 | **통과** |
| `GET /loan-check` → 405 / `open=`이 목록에 없는 도서관·이상한 값·`min` 필터로 빠진 도서관이면 펼치지 않음 | **통과** |
| 4단계 확인 38개를 다시 실행 → 모두 통과 (결과 화면을 바꾼 뒤의 회귀 확인) | **통과** |
| 브라우저: 펼친 패널(배지·기준일·조회 시각·소장 정보 수집 시각·최신 조회 실패 표시), 휴대폰 폭(375px)에서 가로 스크롤 없음 | **통과** |

### 키 승인 후 할 일 (실제 데이터)

| # | 확인 | 결과 |
|---|---|---|
| 1 | `/dev/raw?api=bookExist&libCode=…&isbn13=…` → `samples/real/bookExist_<코드>_<ISBN>.json` 저장 → RealSampleTest (응답 모양·Y/N 확인, PLAN.md 2.5절 4번) | **통과 (2026-11-23).** `bookExist_711618_9788936434120.json`: `{"result":{"hasBook":"Y","loanAvailable":"N"}}` → Y/N 가정이 맞음, RealSampleTest 통과 |
| 2 | 실제 도서관 1곳 펼치기 → 대출 가능 여부를 그 도서관 홈페이지의 소장 자료 검색과 비교 (전날 기준이라 다를 수 있음을 감안) | **부분 확인.** 상위 2곳: 가락몰도서관 4권 모두 "대출 가능", KB국민은행과 함께하는 나무 작은도서관 4권 모두 "대출 중". 기준일 모두 2026-11-22(조회일 전날), 같은 날 다시 펼치기 호출 0번, DB 8행 모두 기준일 = 조회일 − 1. 도서관 홈페이지와의 비교는 **본인 확인 필요** |
| 3 | 소장 정보 불일치가 실제로 나오는지 (수집 데이터와 bookExist의 차이) | **이번에는 나오지 않음.** 8건 조회 중 hasBook=N 0건 |

---

## 6단계 — 마무리 (2026-11-22)

바꾼 것
- **오류 문구.** "무엇이 틀렸는지"에 더해 "무엇을 하면 되는지"를 알려 준다.
  - 확인한 정보나루 오류 코드 두 가지에 안내를 붙였다.
    - `authErr` → "인증키가 맞지 않습니다. 서버 환경변수 D4L_AUTH_KEY 값을 확인하세요."
    - `vitalizationErr` → "인증키가 아직 활성화되지 않았습니다. 정보나루 마이페이지에서 승인 상태를 확인하세요."
  - 모르는 코드는 "(오류 코드 …)"만 덧붙인다.
  - 통신 오류는 예외 클래스 이름 대신 "정보나루 서버에 연결하지 못했습니다 (인터넷 연결 또는 D4L_BASE_URL 확인)" 같은 문장으로 바꿨다.
  - 환경변수가 없을 때는 "서버 환경변수 ○○가 설정되지 않았습니다. README의 '환경변수'를 참고해 설정한 뒤 서버를 다시 시작하세요."
- **메뉴.** 상단은 [검색] [관심 목록]만 둔다. 상태 점검과 1단계 수집 확인은 화면 아래 "개발·점검" 줄로 옮겼다.
- **첫 화면.** 검색 전에 ① 책 담기 ② 책과 지역 고르기 ③ 도서관 고르기 안내를 보여 준다.
- **문서.** [README.md](README.md)(실행 방법·환경변수 이름·주소·규칙·가정), [REPORT_NOTES.md](REPORT_NOTES.md)(보고서용: AI가 만든 것 / AI가 확인한 것 / 내가 확인할 것).

| 확인 | 결과 |
|---|---|
| 단위 테스트 (추가: `ErrorMessageTest` 2 — 오류 코드 안내, 통신 예외 문장) | **78개 모두 통과** |
| 실제 승인 대기 키로 검색 → "… API 활성화 상태가아닙니다. — 인증키가 아직 활성화되지 않았습니다. 정보나루 마이페이지에서 승인 상태를 확인하세요." | **통과** |
| 회귀: 가짜 정보나루로 3·4·5단계 확인 스크립트 다시 실행 (사이마다 가짜 데이터 삭제) | **3단계 40/40, 4단계 38/38, 5단계 30/30 통과** |
| 첫 화면 안내·메뉴·바닥글 (넓은 화면, 375px) | **통과** |

회귀 확인 때 3단계 스크립트의 3개 항목이 처음에 실패했다. 3단계에서는 [도서관 찾기]가 조건만 확인하고 관심 목록으로 돌아왔는데, 4단계부터는 실제로 수집하고 결과 화면으로 간다. 그 3개는 예전 동작을 기대한 검사였으므로 4단계 동작에 맞게 바꿨다.
- 결과 화면이 나오는지 확인한다.
- "← 관심 목록" 링크가 고른 책과 지역을 유지하는지 확인한다.

바꾼 검사는 모두 통과했다. 확인 뒤 DB에는 지역 코드표(281행)만 남아 있다.

---

## 실제 데이터 검증 요약 (2026-11-23, 인증키 승인 후)

각 단계 "키 승인 후 할 일" 표와 1단계 검증표·확인한 사실 표에 결과를 채웠다. 요약하면 다음과 같다.
- **가정이 맞았던 것**
  - 실제 응답 모양: `docs[].doc`, `libs[].lib`, 숫자가 문자열로 오는 칸.
  - 오류 형식.
  - bookExist 값이 Y/N.
  - 집계 SQL = 화면.
  - 7일·하루 생략 규칙.
- **새로 알게 되어 바꾼 것**
  - https가 된다 → 기본 주소를 https로 바꿨다.
  - pageSize 1000도 받는다 → 앱은 100을 유지한다.
- **본인 확인이 필요한 것**
  - 결과 도서관이 실제로 그 책을 소장·대출 가능한지(도서관 홈페이지).
  - 일일 호출 한도 — 2026-11-27 확인 결과 공개 수치 없음.
- **아직 못 한 것**
  - 10권 수집 시간(4권 9.5초).
  - 실제 "소장 정보 불일치" 사례(8건 중 0건).

DB에는 이번 실제 데이터를 남겨 두었다 (관심 목록 4권, 서울 전체 수집 기록, 상위 2개 도서관의 대출 상태, 0건 확인용 울릉군 수집 기록 1개).

---

## 개발용 화면 삭제 (2026-11-27)

지운 것
- `web/dev/` — DevCollectServlet, DevHoldingsServlet, DevRawServlet.
- `views/dev/holdings.jsp`.
- 그 화면만 쓰던 `Data4LibClient.getRaw`.
- 바닥글의 "1단계 수집 확인" 링크. 바닥글에는 "점검: 상태 점검"만 남겼다.

함께 고친 것
- 수집 생략 안내 문구: "'강제 재수집'을 체크하세요" → "결과 화면의 [다시 수집]을 누르세요".
- `samples/real/README.md`: 새 샘플을 받는 방법을 `/dev/raw` 대신 PowerShell 한 줄로 바꿨다 (사용자 환경변수의 키를 바로 넘기고 화면에 내지 않음).

| 확인 | 결과 |
|---|---|
| 단위 테스트 | **78개 모두 통과** |
| WAR 안에 `dev`가 들어간 파일 | **0개** |
| `GET /dev/holdings`, `GET /dev/raw`, `POST /dev/collect` | **모두 404** |
| `/search`, `/wishlist`, `/health`, `/compare?…&open=111456` | **모두 200.** 비교 화면은 실제 데이터 그대로 (335곳, 가락몰도서관 펼침, 4권 "대출 가능") |

---

## Eclipse 빨간 X (2026-11-27)

증상: Eclipse로 가져온 뒤 Maven Force Update를 해도 프로젝트에 빨간 X가 남았다.

원인: 작업공간 `eclipse-workspace`에 저장된 문제 표시(markers)를 읽어 확인했다. **오류는 모두 JSP 검사기**에서 나왔다.
- 오류 내용:
  - `jakarta.servlet.jsp.PageContext cannot be resolved to a type`
  - `The tag handler class for "c:if" (…IfTag) was not found on the Java Build Path`
- 원인: JSP API가 빌드 경로에 없었다. 실행할 때는 Tomcat이 넣어 주므로 앱 동작과는 관계없다.
- 나머지는 경고였다:
  - Java: `serialVersionUID` 없음, 쓰지 않는 람다 매개변수
  - HTML: header·footer 조각의 `<main>` 짝, `loading`·`referrerpolicy` 속성

고친 것:
- `pom.xml`: `jakarta.servlet.jsp-api` 4.0.0, `jakarta.el-api` 6.0.1을 `provided`로 추가했다.
- 서블릿 8개와 예외 2개: `serialVersionUID`를 넣었다.
- 쓰지 않는 람다 매개변수: `_`(Java 22+ 이름 없는 변수)로 바꿨다.

| 확인 | 결과 |
|---|---|
| `clean package` | 테스트 78개 통과 |
| WAR `WEB-INF/lib` | 그대로 6개 (추가한 API는 들어가지 않음) |
| Eclipse에서 Update Project 후 Errors 0개 | **본인 확인 필요** (TODO.md 2-1) |

---

## 공개 배포 준비 (2026-11-27)

바꾼 것과 이유는 [DEPLOY.md](DEPLOY.md) 0절에 정리했다.
- 방문자별 관심 목록(쿠키 `lf_id`).
- 정보나루 하루 호출 상한(`D4L_DAILY_CAP`, 기본 500).
- DB 오류 원문 숨김, 앱 오류 화면, robots.txt.
- Dockerfile과 docker-compose.yml.
- SQL 파일 맨 앞에 `SET NAMES utf8mb4`.

| 확인 | 결과 |
|---|---|
| 단위 테스트 (추가: `DailyCapBudgetTest` 3, `AppConfigTest` 1, `VisitorTest` 2) | **84개 모두 통과** |
| `docker compose build` — 컨테이너 안에서 Maven 빌드·테스트 | **통과** (84개) |

**docker compose로 띄워 확인 (앱 + MySQL 8.0, 가짜 정보나루) — 15/15 통과**
- 상태 점검: 테이블 8개, 지역 17·264, 오늘 호출 0.
- `/` → `/search` (ROOT 컨텍스트).
- `robots.txt` = `Disallow: /`.
- 404·405 → 앱 오류 화면 (Tomcat 버전 안 보임).
- 쿠키 `lf_id`: HttpOnly, SameSite=Lax, Path=/. `X-Forwarded-Proto: https`로 오면 Secure 붙음 (RemoteIpValve).
- 방문자 A 3권, B 1권으로 서로 안 보임:
  - B의 검색에서는 A가 담은 책이 [담김]이 아니다.
  - B가 A의 책을 빼려 해도 A 목록은 그대로다.
  - B가 A의 비교 주소를 열면 "관심 목록에 없는 책" 안내가 나온다.
- 수집 → 비교 120곳 → 대출 상태 펼침.
- 오늘 호출 수(13) = 가짜 서버가 받은 호출 수.

**하루 상한을 (사용 13 + 2) = 15로 낮춰 다시 띄워 확인 — 7/7 통과**
- 2번까지만 담기 성공, 그다음은 "오늘 … 조회량 … 다 썼습니다" 안내.
- 검색은 실패 안내로 나와 0건과 구별된다.
- 수집 시 정보나루 호출 0번.
- 막힌 책은 "확인 불가"로 잘못 기록되지 않는다.
- 상태 점검의 호출 수는 15/15에서 멈춘다.

**그 밖의 확인**

| 확인 | 결과 |
|---|---|
| 컨테이너 → **실제 정보나루**(https) 검색 1번 | **통과** ("소년이 온다" 82건) |
| `PORT=9090`으로 띄우면 Tomcat이 9090에서 열림 / 힙 `-Xmx256m` / 메모리 약 113MB | **통과** |

발견하고 고친 것
- Docker MySQL이 처음 뜰 때 `02_region_seed.sql`을 실행하는 클라이언트가 파일을 UTF-8로 읽지 않았다. 그래서 지역 이름이 깨져 저장됐다(`서울` → `ì„œìš¸`).
  - SQL 파일 5개 맨 앞에 `SET NAMES utf8mb4;`를 넣었다.
  - DB를 새로 만들어 `서울`, `강남구`, `서귀포시`가 제대로 들어가는 것을 확인했다.
  - Workbench가 아닌 클라이언트로 서버 DB를 초기화할 때도 같은 문제가 날 수 있었다.
- Compose 프로젝트 이름: 폴더 이름(한글)으로는 만들 수 없어 `name: library-finder`를 넣었다.

확인에 쓴 컨테이너·임시 DB는 모두 지웠다.

아직 안 한 것 (본인 — DEPLOY.md):
- 내 PC DB에 `03_multi_visitor.sql` 실행 (root 필요).
- Render + TiDB 가입·배포·환경변수·주소 만들기와 실제 주소에서 확인 (DEPLOY.md, 아래 "TiDB 호환성").

---

## TiDB 호환성 (2026-11-27) — 배포 DB를 TiDB Cloud로 정하고 로컬에서 먼저 확인

로컬 Docker `pingcap/tidb:v8.5.8` + 앱 컨테이너 + 가짜 정보나루로 확인했다.

| 확인 | 결과 |
|---|---|
| `00_create_database_remote.sql`(계정 이름만 임시 값으로), `01`, `02`를 TiDB에 그대로 실행 | **통과.** 외래 키, `utf8mb4_0900_ai_ci`, 지역 281행, 한글 정상 |
| 화면 흐름 확인 15개 (첫 시도) | **10/15** — 담기 실패. 로그: `SQLSyntaxErrorException … near "AS new"` |
| 원인 | MySQL 8.0.19+의 `INSERT … VALUES (…) AS new ON DUPLICATE KEY UPDATE col = new.col`(행 별칭)을 TiDB가 지원하지 않음 |
| 고친 것 | upsert 6곳(BookDao, HoldingDao 2, LibraryDao, LoanCheckDao 2)을 `col = VALUES(col)`로 |
| 고친 뒤 TiDB: 화면 흐름 15개 / 하루 상한 7개 / 앱 로그의 SQL 예외 | **15/15, 7/7, 0건** |
| 고친 뒤 MySQL 8.0 (docker compose): 화면 흐름 15개 | **15/15** |
| 단위 테스트 | 84개 통과 |

그 밖에 고친 것
- `docker-compose.yml`의 MySQL 상태 검사가 첫 실행 때 초기화용 임시 서버에도 통과했다. 그래서 앱이 너무 일찍 시작해 첫 DB 연결 1번이 실패했다.
  - 상태 검사를 TCP(`-h 127.0.0.1`)로 바꿨다.
  - 다시 띄워 SQL 예외 0건을 확인했다.

아직 확인하지 못한 것 — 실제 TiDB Cloud에서 확인한다 (DEPLOY.md 3-2, 3-6):
- 실제 TiDB Cloud의 TLS 접속(`sslMode=VERIFY_IDENTITY`).
- 사용자 이름 접두어.
- 무료 RU 사용량.

---

## 실제 배포 확인 (2026-11-27) — https://library-finder-i4io.onrender.com

구성: Render 무료(Docker, 싱가포르) + TiDB Cloud Starter 무료(싱가포르). 밖에서 조회만 하고, 정보나루 호출은 검색 1번만 썼다.

| 확인 | 결과 |
|---|---|
| `/health` | **통과.** 환경변수 4개 "설정됨", DB "연결됨"(MySQL 8.0.11-TiDB-v8.5.3-serverless), 테이블 8개, 지역 17·264, 오늘 호출 0/500, 정보나루 주소 https |
| `/` → `/search` (302, 상대 주소) / `http://` → `https://` (301, Render) | **통과** |
| 방문자 쿠키 `lf_id`: Secure, HttpOnly, SameSite=Lax, 1년 / 세션 쿠키: Secure, HttpOnly | **통과** — Render 프록시 뒤에서 RemoteIpValve가 https를 알아봄 |
| `robots.txt` = `Disallow: /` | **통과** |
| 없는 주소 → 404 앱 화면, `GET /collect` → 405 앱 화면, Tomcat 정보 안 보임 | **통과** |
| 실제 정보나루 검색 "소년이 온다" | **통과.** 82건, 응답 약 4초, 오늘 호출 1/500으로 늘어남 |

본인 확인 남음:
- UptimeRobot 핑 등록.
- 담기 → 비교 → 대출 상태 전체 흐름.
- 시크릿 창에서 목록이 비어 있는지.
- 다음 날 바로 뜨는지.

참고: `/health`는 서버·DB·Java 버전을 보여 준다. 비밀값은 아니지만 공개 서버에서는 숨기는 편이 낫다 (선택 개선).
