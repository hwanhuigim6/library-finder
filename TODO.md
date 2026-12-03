# 내가 직접 할 일 (2026-12-03 갱신)

코드와 실제 데이터 검증은 끝났다. 남은 것은 **나만 할 수 있는 일**과 **같이 할 일**이다.

> **기한: 2026-12-05 23시 30분 무렵** (11-27 04:32 기준 8일 19시간 남음, 정확한 시각은 LMS). 여유를 두고 **12-04까지 보고서를 끝내는 것**을 목표로 한다.

### 우선순위 (위에서부터) — 2026-12-03 갱신

| 순서 | 할 일 | 누가 | 시간 | 상태 |
|---|---|---|---|---|
| A | TiDB 호환성 확인·SQL 수정 | AI | — | **완료** (VERIFY.md "TiDB 호환성") |
| B | `render.yaml`, TiDB용 계정 스크립트, 배포 가이드 | AI | — | **완료** (DEPLOY.md) |
| C | 내 PC DB에 `sql/03_multi_visitor.sql` 실행 (Workbench, root) | 나 | 2분 | **완료** (11-27) |
| D | Eclipse *Maven → Update Project* (Force Update) → Problems의 Errors 0개 | 나 | 2분 | **완료** — 빨간 X 없음. 남은 노란 경고는 HTML 검사기 경고(아래 2-1)라 무시해도 됨 |
| E | 가입 4곳: GitHub, TiDB Cloud, Render, UptimeRobot (DEPLOY.md 3-1) | 나 | 20분 | **완료** (같은 Google 계정) |
| F | TiDB 클러스터(싱가포르) + SQL 3개 (DEPLOY.md 3-2) | 나 | 15분 | **완료** |
| G | GitHub에 올리기 (DEPLOY.md 3-3) | 같이 | 5분 | **완료** — `hwanhuigim6/library-finder` (Private), `main` |
| H | Render Blueprint 배포 + 환경변수 (3-4) | 나 | 15분 + 빌드 10분 | **완료** — https://library-finder-i4io.onrender.com |
| I | UptimeRobot 핑 등록 (3-5) | 나 | 3분 | |
| J | 실제 주소 확인 (3-6) | 나 + AI | 10분 | AI 확인 완료 (상태 점검·쿠키·오류 화면·검색, VERIFY.md). **남음: 담기→비교→대출 흐름, 시크릿 창, 다음 날** |
| K | 본인 확인 → 가정 판단 → 코드 이해 → 보고서 → 제출 zip (아래 4–8번) | 나 | 몇 시간 | 4번은 4-1–4-6 **완료** (12-02–03). 남음: 5–8번 |
| L | 화면 디자인 개편 + `/health` 버전 표시 제거 (12-02) | AI | — | **완료** — 실제 주소에서 새 화면을 본인이 확인 (12-02). **캡처는 새 화면으로** |
| M | 대출 상태에 "어제 기준"과 판본(출판사·출판년도·ISBN) 표시 (12-02–03) | 나 + AI | — | **완료** — 본인 확인 4-3에서 나온 개선 (VERIFY.md) |

C·D·E는 서로 기다릴 필요가 없으니 한꺼번에 해도 된다.

해결: 내 PC `DB_PASSWORD`가 내 PC MySQL 비밀번호와 맞지 않던 문제 (11-27 확인, 로그인 거절 1045) → 12-02에 같은 값으로 맞춰 Eclipse에서 `/health` 정상. 배포 사이트와는 무관.

### 전체 목록
- [x] 1. 과제 원문 뒷부분 확보 — 제출물 명시 없음(zip 또는 서비스 주소), 배점 비공개, 버전 지정 없음 (ASSIGNMENT.md에 기록)
- [x] **0. 내 PC DB 바꾸기 — Workbench(root)에서 `sql/03_multi_visitor.sql` 실행** (2026-11-27 공개 배포 변경. 안 하면 관심 목록·검색에서 DB 오류. DEPLOY.md 1절)
- [x] 2. Eclipse에서 직접 실행 — 빨간 X 원인 찾아 고침 (2-1 참고)
- [x] 3. 정보나루 일일 호출 한도 확인 — 마이페이지·매뉴얼·웹 검색 모두 공개 수치 없음 (VERIFY.md에 기록)
- [ ] 4. 본인 확인 — 4-1–4-6 통과 (결과는 REPORT_CH7.md 7.6). 남음: REPORT_NOTES.md "결과" 칸, 4-7(선택)
- [ ] 5. AI가 정한 가정에 대한 내 판단 적기
- [ ] 6. 코드 이해 (질문에 내 말로 답하기)
- [ ] 7. 보고서 작성
- [ ] 8. 제출 전 점검·시연 준비
- [x] 9. **배포 — [DEPLOY.md](DEPLOY.md) 3절 (가입 4곳 → TiDB DB 만들기 → GitHub에 올리기 → Render Blueprint → UptimeRobot 핑 → 확인)**. 채점이 끝날 때까지 켜 두기

---

## 1. 과제 원문 뒷부분 확보

받은 원문은 "2. 개발 주제 > 예시 2"에서 끝난다. 아래를 모르면 7·8번을 정할 수 없다.

- [ ] LMS 공지, 강의자료, 첫 주 오리엔테이션 자료에서 과제 안내문 전체를 찾는다.
- [ ] 없으면 조교나 교수님께 묻는다. 물어볼 것:
  - 제출물: 소스(zip)? WAR? 보고서(형식·분량)? 시연 영상? 발표?
  - 기한과 제출 방법
  - 평가 기준(배점)
  - 생성형 AI 활용 기록을 어떤 형식으로 내는지 (프롬프트 기록? 검증 기록?)
  - 수업에서 정한 JDK·Tomcat·라이브러리 버전이 있는지
- [ ] 받은 내용을 `ASSIGNMENT.md` 맨 아래 "추가 원문"에 **고치지 말고 그대로** 붙인다.
- [ ] 정한 버전이 있으면 README의 "기술과 버전" 표와 비교한다. 다르면 알려 달라고 하면 맞춰 준다.

## 2. Eclipse에서 직접 실행

지금까지는 명령줄 스크립트로만 실행했다. 시연할 환경(Eclipse + Tomcat)에서 한 번 돌려 봐야 한다.

### 2-1. 프로젝트 가져오기
1. Eclipse → *File → Import… → Maven → Existing Maven Projects* → Next.
2. Root Directory: `…\웹프로그래밍\웹프로그래밍 과제` → `pom.xml`이 체크됐는지 확인 → Finish.
3. 오른쪽 아래 진행 막대(라이브러리 내려받기)가 끝날 때까지 기다린다.
4. 빨간 X가 있으면 프로젝트 우클릭 → *Maven → Update Project…* → "Force Update" 체크 → OK.

**빨간 X 원인과 해결 (2026-11-27)**
- 원인: JSP 검사기가 JSP API(`PageContext` 등)를 빌드 경로에서 찾지 못했다.
  - 이 API는 실행할 때 Tomcat이 넣어 주므로 앱 실행에는 문제가 없었다.
  - 하지만 Eclipse는 JSP를 검사할 때도 이 API가 필요하다.
- 해결: `pom.xml`에 JSP 4.0·EL 6.0 API를 `provided`로 추가했다 (WAR에는 들어가지 않음).
- 내가 할 일:
  - [ ] 프로젝트 우클릭 → *Maven → Update Project…* → Force Update 체크 → OK. pom이 바뀌었으니 다시 한다.
  - [ ] 그래도 남으면 프로젝트 우클릭 → *Validate*.
  - [ ] 그래도 남으면 *Properties → Targeted Runtimes*에서 "Apache Tomcat v11.0"을 체크 → Apply. 2-2를 먼저 해야 목록에 나온다.
  - [x] *Window → Show View → Problems*에서 **Errors가 0개**인지 본다. (11-27 완료)
  - 남은 노란 경고 (모두 HTML 검사기 경고, 실행과 무관):
    - `header.jspf` "No end tag (</main>)", `footer.jspf` "No start tag (<main>)": `<main>`을 머리 조각에서 열고 꼬리 조각에서 닫아서 조각을 따로 검사하면 짝이 안 맞아 보인다.
    - `header.jspf` "Unknown tag (c:out)": taglib 선언이 이 조각을 포함하는 JSP에 있어서다.
    - "Undefined attribute name (loading / referrerpolicy)": 최신 HTML 속성인데 Eclipse 검사기 목록에 없다.
    - 숨기고 싶으면 *Window → Preferences → Web → HTML Files → Validation*에서 "Undefined attribute name"을 Ignore로 바꾼다 (선택).
    - 노란 경고(Warnings)는 남아도 된다. 예: header·footer 조각의 `<main>` 짝 경고, HTML `loading`·`referrerpolicy` 속성 경고.
- 참고: 프로젝트 폴더 안의 `.metadata` 폴더는 처음에 이 폴더를 작업공간으로 골랐을 때 생긴 것이다. 지금 Eclipse는 `C:\Users\FORYOUCOM\eclipse-workspace`를 쓰므로 쓰지 않는 폴더다. Eclipse를 끈 상태에서 지워도 되고, 제출 zip에서만 빼도 된다.

### 2-2. Tomcat 11.0.27 연결
1. *Window → Preferences → Server → Runtime Environments*.
2. 이미 있는 Tomcat v11.0을 골라 *Edit* → Tomcat installation directory를 `C:\apache-tomcat-11.0.27`로 바꾼다 (지금은 11.0.4로 등록되어 있음). JRE는 JDK 25 → Finish → Apply and Close.
3. Servers 탭에 서버가 없으면 링크 "No servers are available…"를 누른다 → *Apache → Tomcat v11.0 Server* → Next → `library-finder`를 오른쪽으로 Add → Finish.

### 2-3. 환경변수 (비밀값은 여기서 처음 넣지 않아도 된다)
- 4개(`D4L_AUTH_KEY`, `DB_URL`, `DB_USER`, `DB_PASSWORD`)는 이미 **Windows 사용자 환경변수**에 들어 있다.
- Eclipse는 **켜질 때** Windows 환경변수를 물려받는다. 그러니 먼저 **Eclipse를 완전히 껐다가 다시 켠다.**
- Eclipse 서버 설정(Environment 탭)에 값을 또 적으면 비밀값이 Eclipse 작업공간 파일에도 저장된다. 아래 2-4의 상태 점검에서 "없음"이 나올 때만 거기에 넣는다.
  - 넣는 곳: Servers 탭에서 서버 더블클릭 → *Open launch configuration* → Environment 탭 → Add.

### 2-4. 실행과 확인
1. 프로젝트 우클릭 → *Run As → Run on Server* → Tomcat v11.0 → Finish.
2. 브라우저에서 `http://localhost:8080/library-finder/`를 연다.
3. 주소 뒤에 `/health`를 붙여 열고(메뉴에는 없다) 다음을 확인한다.
   - [ ] "정상 운영 중입니다", 필수 설정 "4개 모두 있음"
   - [ ] 데이터베이스 "연결됨", 테이블 "8개 모두 있음"
   - [ ] 지역 코드 "광역 17 · 세부지역 264"
4. [ ] 0번(DB 변경) 뒤에는 예전에 담은 4권이 보이지 않는다 (방문자별 목록으로 바뀜). 검색에서 『소년이 온다』, 『채식주의자』(창비 2007), 『작별하지 않는다』(문학동네 2021), 『희랍어 시간』(문학동네 2011)을 다시 [담기] → **관심 목록** → 광역 "서울" → [이 책들로 도서관 찾기] → 결과 "335곳".
   - 2026-11-23에 받은 데이터라 11-30까지는 정보나루를 다시 부르지 않는다.
5. [ ] 도서관 하나에서 [대출 상태 보기] → 펼쳐지면 성공.

문제가 생기면:
| 증상 | 해결 |
|---|---|
| `jakarta.servlet` 등을 찾을 수 없다는 오류 | Maven → Update Project (Force Update) |
| 8080 포트 사용 중 | Servers 탭 서버 더블클릭 → Ports에서 HTTP/1.1을 8081 등으로 |
| 상태 점검에 DB "연결 안 됨" | 윈도우 서비스(services.msc)에서 MySQL80 실행 중인지 확인 |
| 환경변수 "없음" | Eclipse를 완전히 껐다 켜기 → 그래도 없으면 2-3의 Environment 탭 |
| 404 | 주소에 `/library-finder/`가 있는지, Servers 탭 서버 아래에 library-finder가 있는지 |

- [ ] (선택) Eclipse에서 빌드: 프로젝트 우클릭 → *Run As → Maven build…* → Goals: `clean package` → Run. Console에 `Tests run: 78, Failures: 0`과 `BUILD SUCCESS`가 나오면 된다.

## 3. 정보나루 일일 호출 한도 확인

- [ ] 정보나루 사이트에 로그인 → 마이페이지의 인증키 관리 화면에서 **하루 호출 한도**와 오늘 사용량을 본다.
- [ ] `VERIFY.md` 1단계 "확인한 사실" 표의 "일일 호출 한도" 칸에 적는다 (예: "하루 ○○○회, 2026-11-27 마이페이지").
- 참고 — 지금까지 실제 검증에 약 55번을 썼다.
  - 책 4권을 서울 전체로 수집하면 약 14번이 든다.
  - 도서관 하나를 펼치면 책 수만큼 든다.
  - 검색은 1페이지에 1번이 든다.

## 4. 본인 확인 — REPORT_NOTES.md "내가 확인할 것" 칸 채우기

과제 목적의 "생성형 AI가 만든 코드를 이해하고 검증"에 해당하는 부분이다. 직접 해 보고 REPORT_NOTES.md의 **결과** 칸에 적는다. 결과가 AI 기록과 달라도 그대로 적는다. 그것이 검증이다.

### 4-1. 비밀값이 파일에 없는지 — 통과 (12-02)
프로젝트 폴더에서 PowerShell을 연다 (탐색기에서 폴더를 열고 주소창에 `powershell` 입력 → Enter). 키 값은 화면에 나오지 않고, 키가 든 파일의 경로만 나온다.
```powershell
$k = [Environment]::GetEnvironmentVariable('D4L_AUTH_KEY','User'); Get-ChildItem -Recurse -File | Select-String -SimpleMatch -Pattern $k -List | Select-Object Path; Remove-Variable k
```
- [ ] 아무것도 안 나오면 통과. `DB_PASSWORD`로 바꿔 한 번 더 실행한다.
- [ ] `sql/00_create_database.sql`을 열어 비밀번호 자리가 `'여기에_비밀번호'` 그대로인지 본다.

### 4-2. 집계 SQL을 Workbench에서 직접 실행 → 화면과 비교 — 통과 (12-02)
```sql
USE library_finder;
SELECT l.lib_name, COUNT(DISTINCT f.isbn13) AS held_count
FROM holding h
JOIN holding_fetch f ON f.fetch_id = h.fetch_id
JOIN library l ON l.lib_code = h.lib_code
WHERE f.isbn13 IN ('9788936434120','9788936433598','9788954682152','9788954616515')
  AND f.region = '11' AND f.dtl_region = '' AND f.succeeded_at IS NOT NULL
GROUP BY l.lib_code
HAVING held_count >= 1
ORDER BY held_count DESC, l.lib_name;
```
- [ ] 335행인지 (Workbench 아래쪽 "335 row(s) returned"). 화면의 "함께 소장한 도서관 335곳"과 같은지.
- [ ] 위쪽 몇 줄의 순서가 화면과 같은지.
- [ ] `>= 1`을 `>= 4`로 바꿔 228행인지, 화면에서 "최소 4권 이상"을 골랐을 때 228곳인지.
- Workbench가 결과를 1000행으로 자르는 설정이어도 335행은 다 보인다.

### 4-3. 결과가 실제와 맞는지 — 통과 (12-03, 가락몰도서관 소장·대출 4/4권 일치)
- [ ] 결과 화면 위쪽 도서관 1–2곳을 고른다. 예: **가락몰도서관**(송파구, 앱에서는 4권 모두 "대출 가능").
- [ ] 그 도서관(또는 구립도서관 통합) 홈페이지의 소장자료 검색에서 네 권을 찾는다.
- [ ] 소장 여부와 대출 가능 여부를 앱과 비교해 적는다.
  - 앱의 대출 가능 여부는 정보나루가 주는 **조회일 전날 기준**이라 오늘 홈페이지와 다를 수 있다.
  - 다르면 "언제 무엇이 달랐는지"를 적으면 된다.

### 4-4. 지역 코드 — 통과 (12-03)
- [ ] Workbench에서 `SELECT * FROM library_finder.region WHERE name LIKE '%강남%';` → `11230 강남구`.
- [ ] 정보나루 API 매뉴얼(PDF) 63–70쪽 "세부지역 코드"에서 같은 코드인지 본다. 내가 사는 구·시로도 해 본다.

### 4-5. [빼기]가 관심 목록에서만 지우는지 — 통과 (12-03)
1. [ ] 관심 목록에서 『희랍어 시간』의 [빼기]를 누른다.
2. [ ] Workbench에서 실행한다. 결과가 `0 / 1 / 1`이면 통과다 (관심 목록에서만 빠지고 책 정보·수집 기록은 남음).
   ```sql
   SELECT (SELECT COUNT(*) FROM library_finder.wish_item WHERE isbn13='9788954616515' AND owner_id <> 'legacy') AS wish,
          (SELECT COUNT(*) FROM library_finder.book WHERE isbn13='9788954616515') AS book,
          (SELECT COUNT(*) FROM library_finder.holding_fetch WHERE isbn13='9788954616515') AS fetch_rows;
   ```
3. [ ] 검색에서 "희랍어 시간"을 찾아 문학동네 2011판을 다시 [담기] (검색 1번 호출).

### 4-6. 페이지 처리 로그 — 통과 (12-03)
- [ ] 결과 화면에서 『소년이 온다』의 [다시 수집]을 누른다 (정보나루 4번 호출).
- [ ] Eclipse Console에서 `정보나루 호출: …pageNo=1` ~ `pageNo=4`와 `수집 저장: … numFound=321 saved=321 pages=4`를 찾는다.
  - 로그의 주소에 인증키 대신 `authKey=****`가 찍혀 있는지도 본다.

### 4-7. (선택) 11권 거부
- 책을 7권 더 담아야 해서 정보나루 약 14번이 든다. 3번에서 한도가 넉넉할 때만 한다.
- 11권을 체크하고 [도서관 찾기] → "한 번에 10권까지 비교할 수 있습니다 (지금 11권 선택)"이 나오면 통과.

## 5. AI가 정한 가정에 대한 내 판단

REPORT_NOTES.md 2절 표의 "내 판단" 칸에 동의하는지, 바꿀지와 그 이유를 적는다.
- [ ] 한 번에 최대 10권
- [ ] 소장 정보 7일 동안 재사용
- [ ] 소장 도서관 조회 pageSize 100 (실제로는 1000도 됨)
- [ ] 사용자 1명, 로그인 없음
- [ ] 라이브러리 버전

바꾸고 싶은 것이 있으면 말하면 코드와 문서를 함께 고친다.

## 6. 코드 이해

아래 파일을 순서대로 읽고, 질문에 **내 말로** 답할 수 있으면 된다. 막히면 "○○ 설명해 줘"라고 물어본다.

| 순서 | 파일 | 답할 수 있어야 할 질문 |
|---|---|---|
| 1 | `config/AppConfig.java` | 비밀값을 어디서 읽나? 왜 로그에 이름만 남기나? |
| 2 | `api/Data4LibClient.java`, `api/Data4LibParser.java` | JSON 문자열이 어떻게 Java 객체(record)가 되나? "0건"과 "실패"는 어디서 갈리나? 왜 Accept 헤더를 안 보내나? |
| 3 | `service/LibraryPager.java`, `service/HoldingCollector.java` | 321곳을 어떻게 4페이지로 받나? 한 페이지라도 실패하면 왜 전부 버리나? 7일 규칙은 어디에 있나? |
| 4 | `dao/HoldingDao.java` | 저장을 왜 한 트랜잭션으로 하나? 실패하면 예전 데이터가 왜 남나? |
| 5 | `dao/CompareDao.java` | 왜 `COUNT(DISTINCT …)`인가? `WHERE`와 `HAVING`은 어떻게 다른가? `?`를 몇 개 만드나? |
| 6 | `service/Selection.java`, `web/*Servlet.java` | 주소창으로 이상한 값을 보내면 어디서 막나? POST 뒤에 왜 redirect하나(PRG)? |
| 7 | `webapp/WEB-INF/views/*.jsp` | 왜 `<c:out>`을 쓰나? JSP를 왜 `WEB-INF` 아래에 두나? |
| 8 | `sql/01_schema.sql` | 테이블 7개의 역할, 고유 키가 막는 문제 (PLAN.md 5장) |

## 7. 보고서 작성 (1번에서 양식을 확인한 뒤)

**목차와 장별로 쓸 내용·자료·캡처 목록은 [REPORT_OUTLINE.md](REPORT_OUTLINE.md)** (2026-12-02). 아래 표는 처음 잡았던 요약본.

추천 구성과 가져올 곳:
| 장 | 내용 | 자료 |
|---|---|---|
| 1. 주제와 필요성 | "여러 권을 한 도서관에서 빌리기" | README 첫 문단 |
| 2. 사용한 API | 도서 검색, 도서 소장 도서관 조회, 소장여부·대출 가능여부 | PLAN.md 2장 |
| 3. 설계 | 테이블 7개, 요청 흐름 R1–R7, 집계 기준 | PLAN.md 5–7장 |
| 4. 구현 | 화면별 기능 + 캡처 | 아래 캡처 목록 |
| 5. 검증 | 실제 데이터 검증 결과 (숫자) | VERIFY.md "실제 데이터 검증 요약" |
| 6. 생성형 AI 활용 | AI가 한 것 / 내가 확인한 것 / 틀렸다가 고친 것 | REPORT_NOTES.md |
| 7. 한계와 개선 | 가정, 못 한 것 | README "가정과 한계", REPORT_NOTES 4절 |

캡처할 화면 (Eclipse로 띄운 앱에서):
- [ ] 검색 첫 화면 (①②③ 안내)
- [ ] "소년이 온다" 검색 결과 (판본 구별)
- [ ] 관심 목록 + 지역 선택
- [ ] 비교 결과 (수집 현황 + 도서관 목록)
- [ ] 대출 상태 펼침
- [ ] 서비스 상태 `/health` (버전·비밀값 없이 상태만 보이는 것)
- [ ] 4-2의 Workbench 결과 (335 rows)

## 8. 제출 전 점검·시연 준비

- [ ] 제출할 것만 고른다. 탐색기에서 아래를 선택 → 우클릭 → *압축(ZIP) 폴더*.
  - 넣을 것: `src`, `sql`, `scripts`, `docker`, `Dockerfile`, `docker-compose.yml`, `.dockerignore`, `render.yaml`, `pom.xml`, `README.md`, `DEPLOY.md`, `PLAN.md`, `VERIFY.md`, `REPORT_NOTES.md`, `ASSIGNMENT.md`, `.gitignore`
  - 뺄 것:
    - `target`(빌드 결과), `.dev-tomcat`(실행 폴더·로그)
    - `.claude`(개발 도구 설정)
    - `.metadata`, `.settings`, `.project`, `.classpath`(Eclipse가 만든 파일)
    - `TODO.md`(이 파일), `REPORT_OUTLINE.md`, `REPORT_CH3.md`, `REPORT_CH4.md`, `REPORT_CH5.md`, `REPORT_CH6.md`, `REPORT_CH7.md`, `REPORT_CH8.md`, `REPORT_SHORT.md`(보고서 작업용)
- [ ] zip을 푼 폴더에서 4-1 비밀값 검사를 한 번 더 한다.
- [ ] WAR를 내야 하면 2-4의 Maven build로 만든 `target/library-finder.war`를 낸다.
- [ ] 시연 전날 확인:
  - Eclipse 실행 → 상태 점검 정상.
  - 결과 화면은 DB만 읽으므로, 미리 수집해 두면 시연 중 인터넷이 끊겨도 보인다.
  - 수집 데이터가 7일이 지났으면 [모두 다시 수집]으로 새로 받아 둔다.
