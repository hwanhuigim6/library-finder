# PLAN — 한 번에 몇 권? (관심 도서 목록으로 도서관 찾기)

> 상태 (2026-11-22): **0단계 완료** (DB 포함) · **1단계 코드 완성 — 인증키 승인 대기** · **2단계 코드 완성 — 가짜 서버로 화면 확인, 실제 데이터 확인은 키 승인 후** · **3단계 완료 — 관심 목록·지역 선택·검증** · **4단계 완료 — 여러 권 수집 + 비교 결과** · **5단계 완료 — 도서관 펼치기 + 대출 가능 여부** · **6단계 완료 — 오류 문구·메뉴·README·보고서 기록** · **2026-11-23 인증키 승인 → 실제 데이터로 1–5단계 검증 완료** · **개발용 화면 삭제 (2026-11-27)** · **공개 배포 준비 (2026-11-27: 방문자별 목록, 하루 호출 상한, Docker — DEPLOY.md)** — 본인 확인 항목만 남음 (README "남은 일") · 검증 기록: [VERIFY.md](VERIFY.md) · 과제 원문: [ASSIGNMENT.md](ASSIGNMENT.md)
>
> 설계에서 바뀐 점: 테이블 확정본은 [sql/01_schema.sql](sql/01_schema.sql) (긴 문자열 칸을 넓히고 휴관일·운영시간은 TEXT) · 실제 응답 샘플은 `src/test/resources/samples/real/`에 둔다 (테스트가 자동 검사) · JUnit 5.14.4 · `jakarta.el-api`와 `protobuf-java`는 WAR에서 제외 · **정보나루 요청에 `Accept` 헤더를 보내지 않는다** (보내면 HTTP 406, VERIFY.md) · R2는 `back` 주소 대신 검색어·페이지를 받아 서버가 돌아갈 주소를 만든다 · 첫 화면(`/`)은 `/search` · **세부지역은 264개** (매뉴얼 266행 중 "코드삭제" 2행 제외, 부록은 62–70쪽) · [빼기]는 관심 목록 폼 안의 버튼(`formaction`)이라 고르던 체크·지역이 유지된다 · `/compare`도 `/collect`와 같은 규칙(Selection)으로 주소를 검증한다 (관심 목록에 있는 책만) · [다시 수집]은 `force=ISBN`(그 책만) 또는 `force=all` · 결과 도서관마다 "없음: …"(수집됐지만 그 도서관에 없는 책)도 보여 준다 — 확인 불가 책은 넣지 않는다 · 대출 조회는 "오늘 **성공한** 조회가 있으면 생략" (마지막 시도가 실패면 다시 부름), 실패해도 예전 성공 값은 남긴다 · bookExist 값이 Y/N(true/false)이 아니면 추측하지 않고 조회 실패로 본다 · 도서관 코드는 영문·숫자만 받고, 이 조건의 소장 도서관이 아니면 부르지 않는다 · **정보나루 기본 주소는 https** (2026-11-23 실제 호출로 지원 확인, 인증키가 든 요청 주소 암호화)
>
> 표기: **[확인]** = 이 PC, 수업 자료, 공식 문서에서 직접 확인한 값 · **[가정]** = 확인하지 못해 임시로 정한 값 (바뀔 수 있음)

---

## 0. 목표와 전체 흐름

읽고 싶은 책 여러 권을 고르고 지역을 정하면, 그 책들을 **가장 많이 함께 소장한 도서관**부터 보여 준다.
한 도서관에 가서 여러 권을 한 번에 빌리기 위한 서비스다.

```
[화면1 검색]  제목 입력 + Enter → 정보나루 srchBooks → 저자·출판사 보고 판본 담기 → MySQL(book, wish_item)
[화면2 관심 목록]  비교할 책 체크 + 지역 선택 → [도서관 찾기]
        └ 책마다 정보나루 libSrchByBook (마지막 페이지까지) → MySQL(library, holding_fetch, holding)
[화면3 결과]  MySQL만 읽고 SQL로 도서관별 소장 권수 집계 → "선택한 4권 중 3권 소장" + 책 제목
        └ 도서관 상세 펼치기 → 정보나루 bookExist (책별) → MySQL(loan_check) → 대출 가능 여부 + 기준일
```

원칙: **API를 부르는 일(수집)과 화면을 그리는 일(집계·표시)을 나눈다.** 결과 화면은 항상 DB에서 읽는다.

---

## 1. 개발 환경과 버전

조사한 곳: 이 PC의 설치 상태, Eclipse 작업공간(`eclipse-workspace/mid_term`), 중간고사 정리 자료(`JSP_자바_종합정리.docx`), Maven Central.
**수업용 pom.xml은 찾지 못했다.** mid_term은 Maven이 아닌 Eclipse Dynamic Web Project였다. 그래서 서버 쪽 버전은 확인됐지만 라이브러리 버전은 가정이다.

| 항목 | 정한 값 | 근거 |
|---|---|---|
| JDK | 25 (Temurin 25.0.3) | [확인] `java -version`, mid_term의 Java facet 25 |
| Tomcat | 11.0.27 | [확인] `C:\apache-tomcat-11.0.27` 설치, 수업 정리 자료가 이 경로 기준. ※ Eclipse 서버 런타임은 아직 `apache-tomcat-11.0.4`로 등록되어 있으니 11.0.27로 맞춘다 |
| Servlet | 6.1 (`jakarta.servlet.*`) | [확인] Tomcat 11 = Servlet 6.1, mid_term의 Dynamic Web Module 6.1, 수업 자료가 `jakarta.servlet.http.HttpServlet` 사용 |
| JSP / EL | 4.0 / 6.0 | [확인] Tomcat 11 내장 |
| JSTL | Jakarta Standard Tag Library 3.0 — API `jakarta.servlet.jsp.jstl:jakarta.servlet.jsp.jstl-api:3.0.2` + 구현 `org.glassfish.web:jakarta.servlet.jsp.jstl:3.0.1`, taglib URI `jakarta.tags.core` | [가정] 수업 자료에 JSTL 사용 흔적이 없음. [확인] Tomcat 11 `lib`에 JSTL이 없으므로 WAR에 넣어야 함. 옛 `javax` JSTL 1.2와 URI `http://java.sun.com/jsp/jstl/core`는 Tomcat 11에서 쓰지 않는다 |
| MySQL 서버 | 8.0.44 | [확인] `mysqld --version` |
| JDBC 드라이버 | `com.mysql:mysql-connector-j:9.7.0` | [가정] 수업 지정 버전 미확인. 9.x 계열은 MySQL 8.0 지원 |
| JSON 파싱 | `com.fasterxml.jackson.core:jackson-databind:2.22.4` (JsonNode 트리 → DTO 변환) | [가정] 수업 지정 라이브러리 미확인. Gson으로 바꿔도 설계는 같다 |
| HTTP 호출 | JDK 내장 `java.net.http.HttpClient` | 추가 라이브러리 없음 |
| Maven | Eclipse 내장 m2e (Maven 3.9.16) | [확인] `mvn` 명령이 PATH에 없음 → Eclipse의 *Run As → Maven build* 사용, 또는 Maven CLI 설치 |
| Bootstrap | 5.3.x (CDN) | [가정] 구현할 때 정확한 버전을 고정 |
| 테스트 | JUnit 5 | [가정] JSON 파서 단위 테스트용 |

라이브러리 버전은 2026-11-22 기준 Maven Central에 **존재하는 것만** 확인했다. 교수님이 버전을 지정하면 그 값으로 바꾼다.

pom.xml 핵심 설정 (구현 단계에서 작성):
- `<packaging>war</packaging>`, `maven.compiler.release=25`, `project.build.sourceEncoding=UTF-8`
- `jakarta.servlet-api:6.1.0`은 `provided` (Tomcat이 이미 가지고 있음). JSTL·Connector/J·Jackson은 기본 scope (WAR의 `WEB-INF/lib`에 들어감)

---

## 2. 정보나루 Open API 정리

출처: 도서관 정보나루 「Open API 활용방법」 페이지와 공식 매뉴얼 `도서관정보나루_API_Manual.pdf` (**v20260620**, 70쪽, 2026-11-22 내려받음).

공통 사항 [확인]
- 베이스 URL `http://data4library.kr/api/`, 인증은 `authKey` 변수
- **`format=json`을 빼면 XML로 응답한다** (모든 API에 명시)

### 2.1 도서 검색 `srchBooks` (매뉴얼 16장, 49–51쪽) → 화면 1

| 변수 | 필수 | 설명 | 우리 사용 |
|---|---|---|---|
| authKey | 필수 | 인증키 | 환경변수 |
| title | 선택 | 도서명 | 입력한 제목 |
| author / publisher / keyword | 선택 | 저자 / 출판사 / 키워드(`;`로 여러 개) | 1차 범위에서는 안 씀 |
| isbn13 | 선택 | 13자리 ISBN | 담을 때 정본 정보 재조회 |
| sort | 선택 | `title, author, pub, pubYear, isbn, loan` 중 하나. 없으면 대출건수순 | 기본값 |
| order | 선택 | `asc` / `desc`. 없으면 내림차순 | 기본값 |
| exactMatch | 선택 | `true` / `false`. 없으면 일치검색 아님 | 기본값 |
| pageNo | 선택 | 없으면 1페이지 | 화면 페이지 번호 |
| pageSize | 선택 | 없으면 20 | 20 |
| format | 선택 | `xml` / `json` | `json` |

- 조건을 2개 이상 넣으면 AND 검색이다.
- 응답 필드: `numFound`(전체 건수), `docs` > `doc` > `bookname, authors, publisher, publication_year, isbn13, addition_symbol(부가기호), vol(권), class_no, class_nm, bookImageURL, bookDtlUrl, loan_count`
- 페이지: 응답 명세에 pageNo·pageSize가 없고 `numFound`만 있다 → 전체 페이지 = ⌈numFound ÷ 요청한 pageSize⌉ 로 계산한다.
- **주의:** `bookImageURL`은 *비영리 서비스의 화면 표시에 한하여* 이용 가능하고 복사·저장·재배포·AI 학습은 금지다 → 이미지 파일은 저장하지 않고 URL 문자열만 저장해 `<img src>`로 표시만 한다.

### 2.2 도서 소장 도서관 조회 `libSrchByBook` (13장, 38–39쪽) → 수집 단계

| 변수 | 필수 | 설명 |
|---|---|---|
| authKey | 필수 | 인증키 |
| isbn | 필수 | 13자리 ISBN (변수명이 `isbn13`이 아니라 **`isbn`**) |
| region | **필수** | 광역 지역코드 2자리 (11 서울 … 39 제주) |
| dtl_region | 선택 | 세부지역 5자리 (예: 11230 강남구) |
| pageNo / pageSize | 선택 | 기본값·최대값이 **문서에 없음** |
| format | 선택 | `json` |

- 응답 필드: `pageNo, pageSize, numFound`(전체 건수), `resultNum`(이번 응답 건수), `libs` > `lib` > `libCode, libName, address, tel, fax, latitude, longitude, homepage, closed(휴관일), operatingTime`
- 근거 데이터: "빅데이터 분석 플랫폼에서 수집된 장서정보". **갱신 주기는 문서에 없다.**
- 페이지 처리: pageSize=100 [가정]으로 pageNo를 1부터 올린다. 모은 도서관 수가 numFound 이상이 되거나 resultNum이 0이면 멈춘다. 안전장치로 최대 50페이지.
- 응답에 도서관의 지역코드가 없다 → **어느 지역으로 수집했는지는 우리가 따로 기록해야 한다** (5장 `holding_fetch`).

### 2.3 도서관별 도서 소장여부 및 대출 가능여부 `bookExist` (11장, 34–35쪽) → 상세 펼치기

| 변수 | 필수 | 설명 |
|---|---|---|
| authKey | 필수 | 인증키 |
| libCode | 필수 | 도서관코드 |
| isbn13 | 필수 | 13자리 ISBN |
| format | 선택 | `json` |

- 응답 필드: `result` > `hasBook`(소장여부), `loanAvailable`(대출 가능여부). 페이지 없음 — **도서관 1곳 × 책 1권 = 호출 1번**.
- **대출 가능여부는 "조회일 기준 전날의 대출 상태"** [확인] → 화면에 조회일 − 1일을 "2026-11-21 기준"처럼 표시한다.
- 소장여부는 ISBN 기준.

### 2.4 지역 코드 (20장 부록, 62–70쪽)

- 광역 17개 [확인]: 11 서울, 21 부산, 22 대구, 23 인천, 24 광주, 25 대전, 26 울산, 29 세종, 31 경기, 32 강원, 33 충북, 34 충남, 35 전북, 36 전남, 37 경북, 38 경남, 39 제주
- 세부지역 표 266행 [확인]: 5자리, 앞 2자리가 광역코드 (예: 11010 종로구 … 11250 강동구). 이 중 2행은 "(코드삭제)" 표시(23030 인천 남구, 37310 경북 군위군)
- → `sql/02_region_seed.sql`: 광역 17 + 세부지역 **264** (코드삭제 2행 제외). 옮긴 방법과 대조 결과는 VERIFY.md 3단계.

### 2.5 공식 문서에 없어서 첫 구현 단위에서 직접 확인할 것

1. **JSON 중첩 모양** — 매뉴얼은 XML 항목명만 보여 준다. `docs`가 `[{"doc":{…}}]` 꼴인지, 숫자가 문자열로 오는지 → 실제 응답을 파일로 저장해 확인하고 파서 테스트에 쓴다. **[확인 2026-11-23] `[{"doc":{…}}]` 꼴, 일부 숫자는 문자열**
2. **오류 응답 형식** — 잘못된 키, 호출 한도 초과 때 무엇이 오는지.
3. **일일 호출 한도** — 매뉴얼에 없다. 정보나루 마이페이지(인증키 화면)에서 확인.
4. `hasBook` / `loanAvailable` 값 형태 — **[확인 2026-11-23] "Y"/"N"**
5. `libSrchByBook`의 pageSize 최대값. — **[확인 2026-11-23] 1000도 받음 (앱은 100 유지)**
6. https 주소 지원 여부 — 문서 예시는 모두 http. **[확인 2026-11-23] 지원 → 기본 주소 https**

---

## 3. 비밀값 관리 (서버 환경변수)

| 이름 | 예시 | 용도 |
|---|---|---|
| `D4L_AUTH_KEY` | (발급받은 키) | 정보나루 authKey |
| `DB_URL` | `jdbc:mysql://localhost:3306/library_finder?serverTimezone=Asia/Seoul&characterEncoding=UTF-8` | DB 주소 |
| `DB_USER` | `libfinder` | 이 앱 전용 계정 (root를 쓰지 않음) |
| `DB_PASSWORD` | — | DB 비밀번호 |

- 코드: `AppConfig`가 `System.getenv()`로 읽는다. 앱 시작 리스너(`@WebListener`)가 빠진 변수의 **이름만** 로그에 남기고, 값은 절대 출력하지 않는다.
- 설정 위치
  - Eclipse 개발 중: Servers 탭에서 Tomcat 더블클릭 → *Open launch configuration* → **Environment** 탭
  - 단독 Tomcat: `C:\apache-tomcat-11.0.27\bin\setenv.bat` (프로젝트 폴더 밖)
- 소스, JSP, 설정 파일, 로그, 샘플 응답 파일 어디에도 키를 두지 않는다. 요청 URL을 로그에 남길 때는 `authKey=****`로 가린다.
- 키가 없을 때: 검색·수집 버튼은 "API 키가 설정되지 않음" 오류를 보여 주고, DB만 읽는 화면은 정상 동작한다.

---

## 4. 화면 3개

공통: Bootstrap 5, 상단 메뉴 [검색] [관심 목록]. JSP는 `WEB-INF/views/` 아래에 두어 주소창으로 직접 열 수 없게 한다 (반드시 서블릿을 거침 = MVC). API에서 온 글자는 모두 `<c:out>`으로 출력한다 (제목에 `<` 같은 문자가 있어도 화면이 깨지지 않음).

### 화면 1 — 책 검색 `GET /search?title=…&page=…`
- 제목 입력창 하나. `<form method="get">`이라 Enter를 누르면 바로 검색된다.
- 결과 목록: 표지, 제목, **저자, 출판사, 출판년도, 권(vol)**, ISBN13, [담기] 버튼 → 같은 제목이라도 판본을 구별해서 고른다.
- 이미 담은 ISBN은 [담김]으로 표시하고 버튼을 끈다.
- 페이지: [이전] [다음] + "총 N건 중 21–40".
- 0건과 API 실패는 다른 메시지 (8장).

### 화면 2 — 관심 도서와 비교 설정 `GET /wishlist`
- 담은 책 목록(MySQL): 체크박스, 제목·저자·출판사, 담은 날, [빼기]. 처음 열 때 10권 이하면 모두 체크, 넘으면 모두 해제.
- 지역 선택: 광역(필수) + 세부지역(선택, "전체" 포함, 광역별 `optgroup`). JS가 고른 광역의 세부지역만 고르게 한다 (없어도 서버가 같은 규칙으로 거부).
- [이 책들로 도서관 찾기] → `POST /collect`. 1–10권 선택 [가정: 10권 상한 — 상세를 펼칠 때 bookExist 호출 수를 제한하려고]. 검증에 걸리면 이유를 보여 주고 고르던 상태 그대로 돌아온다.
- 정렬: 담은 순(최근 먼저) / 제목순.

### 화면 3 — 비교 결과 `GET /compare?isbn=…&isbn=…&region=11&dtl=11230&min=1`
- 상단 "수집 현황": 책마다 상태 배지(8장의 4가지) + 수집 시각 + [다시 수집].
- 도서관 목록(집계 결과)
  - "**○○도서관 — 선택한 4권 중 3권 소장**" + 소장한 책 제목 배지 + 주소·휴관일
  - 확인 불가 책이 있으면 "· 1권 확인 불가"를 덧붙인다.
  - 정렬: 소장 권수 많은 순 → 도서관명. 필터: "최소 N권 이상 소장".
- 도서관 상세 펼치기: [대출 상태 보기] → `POST /loan-check` → 같은 화면으로 돌아와(`open=도서관코드`) 펼친 상태로 표시
  - 책별 상태: 대출 가능 / 대출 중 / 소장 정보 불일치(hasBook=N) / 조회 실패
  - "대출 가능 여부: 2026-11-21 기준 (정보나루, 조회일 전날 상태) · 조회 2026-11-22 14:03"
  - "소장 정보: 2026-11-22 10:15 수집"
  - 펼친 도서관 1곳에 대해서만 bookExist를 부른다.

---

## 5. 테이블과 고유 키

DB `library_finder`, InnoDB, `utf8mb4`. 사용자는 1명(본인) [가정] — 로그인과 user_id는 없다.
> **2026-11-27 변경:** 공개 배포를 위해 `wish_item`에 `owner_id`(방문자 쿠키 ID)를 넣어 PK를 `(owner_id, isbn13)`으로 바꾸고, 호출 수 테이블 `api_usage(day, calls)`를 추가했다. 확정본은 `sql/01_schema.sql`, 옛 DB 변경은 `sql/03_multi_visitor.sql`.

```sql
-- 책(판본) 정보: 담을 때 정보나루에서 받은 값
CREATE TABLE book (
  isbn13      CHAR(13)      NOT NULL,
  title       VARCHAR(500)  NOT NULL,
  authors     VARCHAR(500),
  publisher   VARCHAR(200),
  pub_year    VARCHAR(10),
  vol         VARCHAR(50),
  image_url   VARCHAR(1000),            -- URL만 저장, 이미지 파일은 저장 안 함
  updated_at  DATETIME      NOT NULL,
  PRIMARY KEY (isbn13)
);

-- 내 관심 도서 목록
CREATE TABLE wish_item (
  isbn13    CHAR(13) NOT NULL,
  added_at  DATETIME NOT NULL,
  PRIMARY KEY (isbn13),
  FOREIGN KEY (isbn13) REFERENCES book(isbn13)
);

-- 도서관 정보: libSrchByBook 응답으로 갱신
CREATE TABLE library (
  lib_code        VARCHAR(20)   NOT NULL,
  lib_name        VARCHAR(200)  NOT NULL,
  address         VARCHAR(500),
  tel             VARCHAR(50),
  homepage        VARCHAR(500),
  closed          VARCHAR(500),
  operating_time  VARCHAR(500),
  latitude        VARCHAR(30),
  longitude       VARCHAR(30),
  updated_at      DATETIME      NOT NULL,
  PRIMARY KEY (lib_code)
);

-- 수집 기록: "이 책을 이 지역 범위로 조회한 결과" (책 × 지역 범위마다 1행)
CREATE TABLE holding_fetch (
  fetch_id         BIGINT        NOT NULL AUTO_INCREMENT,
  isbn13           CHAR(13)      NOT NULL,
  region           CHAR(2)       NOT NULL,
  dtl_region       VARCHAR(5)    NOT NULL DEFAULT '',  -- '' = 광역 전체 (NULL 쓰지 않음)
  succeeded_at     DATETIME      NULL,      -- 마지막 성공 수집 시각 (NULL = 한 번도 성공 못 함)
  num_found        INT           NULL,      -- 마지막 성공 때의 numFound
  last_attempt_at  DATETIME      NOT NULL,
  last_error       VARCHAR(500)  NULL,      -- 마지막 시도가 실패면 사유, 성공이면 NULL
  PRIMARY KEY (fetch_id),
  UNIQUE KEY uk_fetch_scope (isbn13, region, dtl_region),
  FOREIGN KEY (isbn13) REFERENCES book(isbn13)
);

-- 소장: 마지막 성공 수집에서 나온 도서관 목록
CREATE TABLE holding (
  fetch_id  BIGINT       NOT NULL,
  lib_code  VARCHAR(20)  NOT NULL,
  PRIMARY KEY (fetch_id, lib_code),
  FOREIGN KEY (fetch_id) REFERENCES holding_fetch(fetch_id) ON DELETE CASCADE,
  FOREIGN KEY (lib_code) REFERENCES library(lib_code)
);

-- 대출 가능 여부 (펼친 도서관만)
CREATE TABLE loan_check (
  lib_code         VARCHAR(20)   NOT NULL,
  isbn13           CHAR(13)      NOT NULL,
  has_book         CHAR(1)       NULL,      -- 'Y'/'N' [가정: 값 형식은 5단계에서 확인]
  loan_available   CHAR(1)       NULL,
  basis_date       DATE          NULL,      -- checked_at 날짜 - 1일 (매뉴얼: 조회일 전날 상태)
  checked_at       DATETIME      NULL,      -- 마지막 성공 조회 시각
  last_attempt_at  DATETIME      NOT NULL,
  last_error       VARCHAR(500)  NULL,
  PRIMARY KEY (lib_code, isbn13),
  FOREIGN KEY (lib_code) REFERENCES library(lib_code),
  FOREIGN KEY (isbn13)   REFERENCES book(isbn13)
);

-- 지역 코드: 매뉴얼 부록을 옮긴 seed
CREATE TABLE region (
  code         VARCHAR(5)   NOT NULL,  -- 광역 2자리 또는 세부 5자리
  name         VARCHAR(50)  NOT NULL,
  parent_code  CHAR(2)      NULL,      -- 세부지역이면 소속 광역코드
  PRIMARY KEY (code)
);
```

고유 키가 막아 주는 문제

| 키 | 막는 문제 |
|---|---|
| `book` PK `isbn13` | 같은 판본이 두 번 저장됨 |
| `wish_item` PK `isbn13` | 같은 책을 두 번 담음 → 중복이면 "이미 담은 책" 안내 |
| `holding_fetch` UK `(isbn13, region, dtl_region)` | 같은 범위의 수집 결과가 여러 벌 생겨 집계가 부풀려짐 |
| `holding` PK `(fetch_id, lib_code)` | API가 같은 도서관을 두 번 줘도(페이지 경계 등) 한 번만 셈 |
| `loan_check` PK `(lib_code, isbn13)` | 대출 상태가 쌓이지 않고 최신 1건만 유지 |

설계 이유 두 가지
- `dtl_region`에 NULL 대신 `''`를 쓰는 이유: MySQL의 UNIQUE는 NULL끼리 서로 다르다고 본다. NULL을 쓰면 "서울 전체" 수집 행이 중복으로 생길 수 있다.
- `holding`이 지역 대신 `fetch_id`에 묶이는 이유: 응답에 도서관의 지역코드가 없어서, "서울 전체로 모은 결과"와 "강남구로 모은 결과"를 도서관만 보고는 구별할 수 없다.

---

## 6. 요청별 데이터 흐름

규칙
- **GET = DB만 읽고 화면을 그린다.** 예외: 검색(R1)은 결과를 저장하지 않으므로 API를 직접 부른다.
- **POST = API 호출·DB 쓰기 후 redirect** (PRG 패턴: 새로고침해도 수집이 다시 실행되지 않음).
- 계층: Servlet(입력 검증·흐름) → Service(수집 규칙·캐시 판단) → `Data4LibClient`(HTTP + JSON → DTO) / DAO(JDBC, PreparedStatement) → JSP(JSTL로 출력만).

| # | 요청 | 서블릿 | 정보나루 호출 | DB | 다음 |
|---|---|---|---|---|---|
| R1 | `GET /search?title=&page=` | SearchServlet | srchBooks(title, pageNo, pageSize=20) | 읽기: wish_item (담김 표시) | search.jsp |
| R2 | `POST /wishlist/add` (isbn13, title, page) | WishAddServlet | srchBooks(isbn13=…) 1번 — 정본 정보 | 쓰기: book upsert, wish_item insert | redirect → 검색 화면 + 메시지 |
| R3 | `GET /wishlist` | WishlistServlet | 없음 | 읽기: wish_item ⋈ book, region | wishlist.jsp |
| R4 | `POST /wishlist/remove` (isbn13 + 화면의 정렬·지역·체크) | WishRemoveServlet | 없음 | 삭제: wish_item만 (book·수집 기록은 남김) | redirect → /wishlist (고르던 상태 유지) |
| R5 | `POST /collect` (isbn[], region, dtl, force[]=ISBN 또는 all, min) | CollectServlet | 책마다 libSrchByBook 전 페이지 (신선하면 생략) | 쓰기: library upsert, holding 교체, holding_fetch 갱신 | redirect → /compare?… |
| R6 | `GET /compare?isbn…&region&dtl&min&open` | CompareServlet | 없음 | 읽기: 수집 상태, 집계 SQL, 제목 목록, loan_check(open 도서관) | compare.jsp |
| R7 | `POST /loan-check` (libCode, isbn[], region, dtl, min) | LoanCheckServlet | 그 도서관이 소장한 선택 책마다 bookExist (오늘 조회분이 있으면 생략) | 쓰기: loan_check upsert | redirect → /compare?…&open=libCode#lib-… |

R2 보충
- 화면의 hidden 값을 그대로 믿지 않고, 서버가 ISBN으로 다시 조회해 실제로 존재하는 책 정보만 저장한다.
- 돌아갈 주소는 화면에서 받지 않는다. 검색어(title)와 page로 서버가 `/search?title=…&page=…#book-ISBN`을 다시 만든다 (검색어는 URL 인코딩 → 다른 사이트로 튀는 redirect가 생길 수 없음).
- 같은 ISBN을 두 번 담으면 PK 중복(MySQL 1062)을 "이미 있음"으로 처리한다. `INSERT IGNORE`는 외래 키 위반까지 삼키므로 쓰지 않는다.

R5 보충 (책 1권 기준)
1. `holding_fetch`에서 (isbn, region, dtl) 행을 찾는다. `force`가 아니고 `succeeded_at`이 7일 이내 [가정]이면 API를 부르지 않는다.
2. pageNo=1부터 libSrchByBook을 불러 JSON을 파싱하고 `List<LibraryDto>`에 모은다. **한 페이지라도 실패하면 전체 실패.**
3. 성공: 트랜잭션 하나로 { library upsert → holding_fetch upsert(succeeded_at=지금, num_found, last_error=NULL) → 그 fetch_id의 holding 전부 삭제 → 새로 insert } 후 commit.
4. 실패: holding_fetch의 `last_attempt_at`, `last_error`만 갱신한다 (행이 없으면 `succeeded_at=NULL`로 새로 만든다). **기존 holding은 건드리지 않는다.**
5. 책마다 독립: 한 권이 실패해도 나머지 책 수집은 계속한다.

---

## 7. 집계 기준

입력: 선택한 ISBN 집합 S (n권), 지역 범위 R = (region, dtl_region)

| 용어 | 정의 |
|---|---|
| 분모 | n = 사용자가 선택한 권수. 실패한 책이 있어도 **분모는 바꾸지 않는다** |
| 소장 | 책 b의 범위 R 수집이 성공(`succeeded_at IS NOT NULL`)했고, 그 수집의 holding에 도서관 L이 있다 |
| 소장 권수 | 도서관 L에 대해 위 조건을 만족하는 서로 다른 ISBN 수 |
| 확인 불가 | S 중 범위 R의 수집 기록이 없거나 한 번도 성공하지 못한 책. 어느 도서관에서도 "미소장"으로 세지 않고 따로 표시 |
| 대출 가능 여부 | 집계에 넣지 않는다. 상세에서만 표시 (전날 기준이고 자주 바뀜) |

집계 SQL 초안

```sql
SELECT l.lib_code, l.lib_name, l.address,
       COUNT(DISTINCT f.isbn13) AS held_count
FROM holding h
JOIN holding_fetch f ON f.fetch_id = h.fetch_id
JOIN library l       ON l.lib_code = h.lib_code
WHERE f.isbn13 IN (?, ?, ?, ?)            -- 선택한 책 수만큼 ? 생성
  AND f.region = ? AND f.dtl_region = ?
  AND f.succeeded_at IS NOT NULL
GROUP BY l.lib_code, l.lib_name, l.address
HAVING COUNT(DISTINCT f.isbn13) >= ?      -- 최소 N권 필터 (기본 1)
ORDER BY held_count DESC, l.lib_name ASC;
```

- 소장 책 제목은 같은 조건으로 `(lib_code, isbn13, title)` 행을 한 번 더 조회해 Java에서 `Map<libCode, List<Book>>`으로 묶는다 (`GROUP_CONCAT` 기본 길이 1024자 제한을 피함).
- 표시: `선택한 {n}권 중 {held_count}권 소장` + (확인 불가 k > 0이면) `· {k}권 확인 불가`

정해 둔 경계
- 소장 0권인 도서관은 목록에 나오지 않는다. 소장 도서관 API로만 도서관을 알게 되기 때문이다.
- 같은 책의 다른 판본은 ISBN이 다르므로 별개의 책으로 센다.
- 상세에서 bookExist가 `hasBook=N`이라고 해도 집계 숫자는 바꾸지 않고 "소장 정보 불일치"로 표시한다. 집계는 저장된 수집 데이터 기준이라는 요구를 지킨다.

---

## 8. API 실패와 정상 결과 0건의 차이

핵심: **"0곳"은 확인된 사실이고, "실패"는 모르는 상태다.**
둘을 똑같이 빈 목록으로 저장하면, 실패한 책이 모든 도서관에서 "미소장"으로 세어져 순위가 틀어진다.

판정은 `Data4LibClient` 한 곳에서 한다.

| 상황 | 판정 |
|---|---|
| 네트워크 오류·타임아웃 (연결 5초, 응답 10초 [가정]) | 실패 |
| HTTP 상태 ≠ 200 | 실패 |
| 본문이 JSON이 아님 (`format=json`을 빠뜨리면 XML이 옴) | 실패 |
| `response` 객체가 없음 / `error` 필드가 있음 [가정: 오류 형식 미확인] | 실패 |
| 기대한 필드가 없음 (`numFound`, `result`) | 실패 |
| 여러 페이지 중 일부 실패, 또는 끝까지 돌았는데 모은 수 < numFound | 실패 (부분 결과는 저장하지 않음) |
| 위를 모두 통과하고 numFound = 0 | **정상 0건** |

기능별 처리

| 기능 | 정상 0건 | 실패 |
|---|---|---|
| 검색 R1 | 회색 안내 "‘…’ 검색 결과가 없습니다. 제목을 줄여 보세요" | 빨간 경고 "정보나루에 연결하지 못했습니다(사유). 다시 시도" + 입력값 유지 |
| 담기 R2 | (ISBN 재조회 0건) "이 ISBN을 찾을 수 없어 담지 않았습니다" | "담지 못했습니다(사유)" — 아무것도 저장 안 함 |
| 수집 R5 | holding_fetch 성공(num_found=0), holding 0행 → "이 지역 소장 도서관 0곳" | last_error 기록, 기존 데이터 유지 → "확인 불가" 또는 "예전 데이터 사용 중" |
| 집계 R6 | 그 책은 모든 도서관에서 미소장 (분모에 포함) | 그 책은 집계에서 빼고 "k권 확인 불가" 표시 |
| 대출 R7 | `hasBook=N` → "소장 정보 불일치" | 그 칸만 "대출 상태 조회 실패" |

수집 상태 4가지 (`holding_fetch`로 판단)

| 상태 | 조건 | 배지 |
|---|---|---|
| 미수집 | 행 없음 | 회색 "아직 수집 안 함" |
| 정상 | succeeded_at 있음, last_error 없음 | 초록 "n곳" 또는 "0곳" |
| 예전 데이터 | succeeded_at 있음, last_error 있음 | 노랑 "최신 수집 실패 · 11-15 데이터" |
| 확인 불가 | succeeded_at 없음 | 빨강 "확인 불가" |

로그: 실패마다 ISBN·지역·사유·HTTP 상태를 서버 로그에 남긴다 (authKey는 가림).

---

## 9. 구현 순서와 단계별 검증

각 단계는 검증 표를 모두 통과해야 다음 단계로 간다.

### 0단계 — 뼈대
- Maven WAR 프로젝트, Tomcat 11.0.27, 확인용 JSP 하나에서 `<c:out>`(JSTL) 출력 + DB `SELECT 1`.
- 검증
  1. Maven package로 `target/*.war`가 생긴다. WAR 안 `WEB-INF/lib`에 JSTL·Connector/J·Jackson이 있고, servlet-api는 **없다**.
  2. 화면에 JSTL 출력이 보인다 (taglib URI 오류 없음).
  3. 환경변수 하나를 지우고 재시작 → 로그에 변수 **이름만** 경고되고 값은 보이지 않는다.

### 1단계 — 첫 구현 단위: 실제 책 한 권 → 소장 도서관 수집 → DB 저장 → JSP 재조회
범위: 검색·관심 목록 화면 없이, ISBN 하나와 지역 하나로 처음부터 끝까지 관통한다.

1. 실제 책 하나를 정한다. 페이지 처리까지 확인하려면 많이 소장된 책(예: 한강 『소년이 온다』 같은 책)이 좋다. ISBN13은 `srchBooks?isbn13=` 응답의 `bookname`으로 맞는지 확인하고 book 행으로 저장한다.
2. libSrchByBook을 1번 불러 원본 JSON을 `src/test/resources/samples/real/`에 저장한다 → 2.5절의 미확인 항목(중첩 모양, 숫자 형식)을 확정한다. 파일에 키가 없는지 확인한다.
3. `Data4LibClient.libSrchByBook()`과 파서를 만든다. 저장한 샘플 JSON으로 파서 단위 테스트를 한다 (네트워크 없이).
4. `schema.sql`을 실행하고, `HoldingCollector`가 R5의 3·4번 규칙대로 저장한다.
5. 개발용 화면: `POST /dev/collect` (isbn, region) → redirect → `GET /dev/holdings?isbn&region`. JSP는 **DB만 읽어** 도서관 목록, numFound, 수집 시각을 보여 준다. (2–4단계에서 정식 화면으로 바꾸고 지운다. → 실제 데이터 검증까지 쓰고 2026-11-27에 지웠다.)

| # | 확인할 것 | 방법 | 통과 기준 |
|---|---|---|---|
| 1 | 수집 건수 | 로그의 numFound와 `SELECT COUNT(*) FROM holding WHERE fetch_id = ?` 비교 | 같다 |
| 2 | 페이지 처리 | numFound가 100보다 큰 책·지역 조합(인기 도서 + 서울)으로 실행 | 2페이지 이상 호출하고 건수 일치 |
| 3 | 다시 실행 | 같은 수집을 force로 두 번 | 행 수 그대로, holding_fetch는 1행 |
| 4 | 화면이 DB에서 읽는지 | 환경변수에서 API 키를 지우고 재시작 → 재조회 화면 | 목록이 그대로 보인다 |
| 5 | 정상 0건 | 소장 0곳인 조합(드문 책 + 작은 지역) | succeeded_at 있음, num_found=0, 화면 "0곳" |
| 6 | 실패 | 틀린 키 / format 빼기 / 네트워크 끊기 | last_error 기록, 기존 holding 행 수 그대로, 화면 "확인 불가" 또는 "예전 데이터" |
| 7 | 실제와 맞는지 | 목록 중 도서관 2곳을 정보나루 사이트나 도서관 홈페이지에서 검색 | 실제로 소장 |
| 8 | 한글 | 도서관명·주소가 DB와 화면에서 모두 정상 | 깨짐 없음 |

### 2단계 — 화면 1: 검색 + 담기
- 같은 제목의 여러 판본이 저자·출판사로 구별된다.
- 2페이지로 가면 21번째 결과부터 나온다.
- 같은 책을 두 번 담아도 wish_item은 1행.
- 결과 0건 검색어와 API 실패(틀린 키)가 서로 다른 메시지를 낸다.
- 제목에 `<b>` 같은 문자를 넣어도 화면이 깨지지 않는다.

### 3단계 — 화면 2: 관심 목록 + 지역 선택
- 지역 select가 region 표의 17 + 264개와 일치한다 (매뉴얼 266행 − 코드삭제 2행).
- 광역과 안 맞는 세부지역(예: region=11, dtl=31010)을 주소창으로 보내면 거부한다.
- 0권, 11권 선택은 거부한다.
- [빼기] 후에도 book과 수집 기록은 남는다.

### 4단계 — 여러 권 수집 + 화면 3 집계
- 책 3–4권으로 집계 SQL을 MySQL Workbench에서 직접 돌린 결과와 화면 숫자가 같다.
- 한 권만 일부러 실패시키면 "1권 확인 불가"가 붙고 다른 책 숫자는 그대로다.
- 7일 안에 다시 수집하면 API를 부르지 않고(로그 확인), [다시 수집]은 부른다.
- 결과 화면에서 새로고침해도 수집이 다시 실행되지 않는다 (PRG).
- "최소 N권" 필터가 HAVING 조건대로 동작한다.

### 5단계 — 상세 펼치기 + bookExist
- 펼친 도서관 1곳 × 그 도서관이 소장한 선택 책 수만큼만 호출한다 (로그).
- 같은 날 다시 펼치면 호출 0번.
- 표시된 기준일 = 조회일 − 1일.
- hasBook=N이면 "소장 정보 불일치"가 보인다.
- 한 권만 조회 실패하면 그 칸만 실패로 표시된다.

### 6단계 — 마무리
- Bootstrap 정리(휴대폰 폭 포함), 오류 문구 다듬기, README(실행 방법·환경변수 이름), 보고서용 "AI가 만든 코드 → 내가 확인한 것" 기록.
- 개발용 화면(`/dev/*`)은 실제 데이터 검증과 샘플 저장(`/dev/raw`)에 쓴 뒤 2026-11-27에 지웠다 (`web/dev/`, `views/dev/`, `Data4LibClient.getRaw`, 바닥글 링크).

---

## 10. 패키지 구조 (초안)

```
library-finder/
├─ pom.xml
├─ sql/            00_create_database.sql, 01_schema.sql, 02_region_seed.sql
├─ scripts/        dev-tomcat.ps1 (설치된 Tomcat 설정을 건드리지 않고 WAR 실행)
└─ src/
   ├─ main/java/com/libraryfinder/
   │  ├─ config/   AppConfig, StartupCheckListener
   │  ├─ api/      Data4LibClient, ApiException, dto/ (BookDto, LibraryDto, BookExistDto)
   │  ├─ dao/      Db, BookDao, WishDao, LibraryDao, HoldingDao, CompareDao(집계), LoanCheckDao, RegionDao
   │  ├─ service/  HoldingCollector, Selection(비교 조건 검증), RegionCatalog, CompareService, CompareView, LoanCheckService
   │  └─ web/      SearchServlet, WishAddServlet, WishlistServlet, WishRemoveServlet,
   │               CollectServlet, CompareServlet, LoanCheckServlet
   ├─ main/webapp/WEB-INF/
   │  ├─ web.xml   요청·응답 문자 인코딩 UTF-8
   │  └─ views/    search.jsp, wishlist.jsp, compare.jsp, 공통 조각
   ├─ test/java/   파서·페이지 처리·검증 단위 테스트
   └─ test/resources/samples/real/   정보나루 실제 응답 (키 없음, RealSampleTest가 검사)
```

DB 연결: `DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)`를 요청마다 열고 try-with-resources로 닫는다. 개인용이라 커넥션 풀은 쓰지 않는다 [가정].

---

## 11. 가정·미확인 목록 (바뀌면 여기부터 고친다)

| 항목 | 현재 가정 | 확인 방법 |
|---|---|---|
| 수업 지정 pom·라이브러리 버전 | **[확인]** 지정 없음 → 1장 표 그대로 | 2026-11-27 본인 확인 |
| 과제 원문 뒷부분(평가·제출) | 제출물·배점 비공개, 기한 2026-12-05 무렵 | ASSIGNMENT.md "본인이 확인한 내용" |
| 사용자 수 | 로그인 없음, **방문자(브라우저)별 관심 목록** (2026-11-27) | 공개 배포 |
| JSON 중첩·숫자 형식 | **[확인]** `docs[].doc`, `libs[].lib`, 일부 숫자는 문자열 | 실제 샘플 6개 + RealSampleTest (2026-11-23) |
| 오류 응답 형식 | **[확인]** HTTP 200 + `response.errCode`, `response.error` | 틀린 키·승인 대기 키로 확인 (VERIFY.md) |
| 일일 호출 한도 | 공개 수치 없음 (마이페이지·매뉴얼·웹 검색 모두) → 캐시로 아끼고, **앱이 하루 상한(`D4L_DAILY_CAP`, 기본 500 [가정])을 둔다** | 정보나루 마이페이지 |
| libSrchByBook pageSize | 100 유지 (**[확인]** 1000도 받음 — 321곳이 한 페이지) | 2026-11-23 |
| hasBook / loanAvailable 값 | **[확인]** Y / N | `bookExist_*.json` 샘플 + RealSampleTest (2026-11-23) |
| 소장 정보 재수집 주기 | 7일 | 장서 데이터 갱신 주기를 알게 되면 조정 |
| 선택 권수 상한 | 10권 | 써 보고 조정 |
| https 지원 | **[확인]** 지원 → 기본 주소 https | 2026-11-23 |

## 12. 이번 범위 밖

- 여러 판본을 "아무거나 하나면 됨"으로 묶기, 지도 표시(위도·경도는 저장만 함), 로그인·여러 사용자, 자동 재시도, 휴관일 계산.
