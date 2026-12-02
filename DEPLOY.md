# 배포 가이드 — 실제 주소(https://…)로 서비스하기

이 앱을 인터넷 주소로 열어 두는 방법이다. 코드와 Docker 이미지는 준비되어 있고, **계정 만들기·비밀값 넣기·버튼 누르기는 본인이 한다.**

---

## 0. 공개 배포를 위해 바꾼 것 (2026-11-27)

| 바꾼 것 | 이유 |
|---|---|
| **관심 목록을 방문자(브라우저)마다 따로** — 처음 온 브라우저에 무작위 ID 쿠키(`lf_id`)를 주고 그 ID로 목록을 나눈다 | 사용자 1명 전제였다. 주소를 공개하면 모든 방문자가 한 목록을 함께 고치게 된다 |
| **정보나루 하루 호출 상한** (`D4L_DAILY_CAP`, 기본 500회) — 넘으면 부르지 않고 저장된 결과만 보여 준다 | 로그인이 없어 누구나 내 인증키 호출량을 쓸 수 있다. 정보나루의 실제 한도는 공개되어 있지 않다 |
| DB 오류 원문을 화면에 내지 않음, 404·405·500은 앱 오류 화면, Tomcat 버전 숨김 | 공개 서버에서 내부 정보(테이블·서버) 노출 방지 |
| `robots.txt`로 검색 로봇 차단 | 로봇이 검색 주소를 돌면 호출량을 써 버린다 |
| `Dockerfile` (Tomcat 11 + JDK 25, 앱을 ROOT로), `docker-compose.yml` (앱 + MySQL) | 어느 호스팅에서도 같은 방식으로 올리기 위해 |
| SQL 파일 맨 앞에 `SET NAMES utf8mb4;` | Docker MySQL 첫 실행 때 지역 이름 한글이 깨져 저장되는 것을 확인하고 추가 |
| DAO의 upsert를 `VALUES … AS new … new.col` → `VALUES(col)`로 | 배포 DB인 TiDB가 MySQL 8의 행 별칭 문법을 지원하지 않는다 (로컬 TiDB 8.5.8에서 확인). MySQL 8.0에서도 그대로 동작 |
| `render.yaml` | Render가 이 파일대로 서비스를 만든다 (무료·싱가포르·Docker, 비밀값은 화면에서 입력) |

내 PC에서 컨테이너로 띄워 확인한 결과는 VERIFY.md "공개 배포 준비".

---

## 1. 먼저: 내 PC의 DB를 새 모양으로 바꾸기 (Eclipse로 계속 개발하려면 필수)

관심 목록 테이블에 `owner_id` 칸이 생겼다. 내 PC DB를 바꾸지 않으면 Eclipse로 실행한 앱의 관심 목록·검색 화면에서 DB 오류가 난다.

1. MySQL Workbench에 **root**로 접속.
2. `sql/03_multi_visitor.sql`을 열어 실행 (⚡ 버튼).
3. 앱 주소 뒤에 `/health`를 붙여 열고 "정상 운영 중입니다", 테이블 "8개 모두 있음", 오늘 정보나루 호출 "0 / 500회"를 확인한다. 빨간 "옛 구조" 표시가 없어야 한다.
4. 지금까지 담아 둔 4권은 새 쿠키를 받은 브라우저에는 보이지 않는다. 검색에서 다시 [담기]만 하면 된다. 책 정보·수집 결과는 그대로 있어서 담기에는 정보나루 호출이 들지 않는다.

---

## 2. 구성 — Render 무료 + TiDB Cloud 무료 + 자동 접속(핑)

```
방문자 ──https──> Render (Docker: Tomcat 11 + 앱, 싱가포르, 무료)
                    │  TLS
                    ▼
                  TiDB Cloud Starter (MySQL 호환 DB, 싱가포르, 무료)
UptimeRobot ── 5분마다 /robots.txt 접속 → Render가 잠들지 않게
```

| 서비스 | 무료 조건 (2026-11 조사) | 카드 |
|---|---|---|
| Render 웹 서비스 | 15분 접속이 없으면 잠듦 (깨는 데 약 1분), 계정당 월 750시간 | 불필요 |
| TiDB Cloud Starter | 인스턴스마다 매달 저장 5GiB·요청 5천만 RU 평생 무료, 넘으면 그달 말까지 느려짐 | 5개까지 불필요 |
| UptimeRobot | 무료 모니터 (5분 간격) | 불필요 |

알아 둘 점
- 핑은 **내가 사이트를 열어 두는 것이 아니다.** UptimeRobot 서버가 5분마다 자동으로 접속한다.
- 핑 주소는 반드시 `/robots.txt`. DB와 정보나루를 건드리지 않는다. 검색 주소로 하면 호출량을 쓴다.
- 핑으로도 Render가 재배포·점검으로 다시 시작할 때는 첫 접속이 느리다. 무료라 가동 보장(SLA)은 없다.
- 월 750시간은 서비스 1개를 24시간 켜 두면 거의 다 쓰는 양이다. **Render에 다른 무료 서비스를 같이 두지 않는다.**
- TiDB는 MySQL "호환"이다. 이 앱의 SQL은 로컬 TiDB 8.5.8에서 확인하고 고쳤다 (VERIFY.md).
- TiDB는 인터넷에 열린 주소에 TLS로 접속한다. Render 무료는 나가는 IP가 고정되지 않아 IP 제한을 못 쓴다 → **DB 비밀번호를 길고 무작위로.**
- 서버 로그는 Render 재시작 때 지워진다. 문제가 생기면 그때 Render 로그 화면에서 본다.

---

## 3. 순서

### 3-1. 가입 (본인) — 4곳
- [ ] GitHub (github.com) — 코드를 올릴 곳
- [ ] TiDB Cloud (tidbcloud.com) — GitHub·Google 계정으로 가입 가능
- [ ] Render (render.com) — **GitHub 계정으로 가입**하면 저장소 연결이 쉽다
- [ ] UptimeRobot (uptimerobot.com)

비밀번호·인증 코드는 직접 넣는다. 채팅에 붙여 넣지 않는다.

### 3-2. TiDB Cloud — DB 만들기 (본인)
1. [ ] **Create Cluster → Starter(무료)**
   - Cloud: AWS, Region: **Singapore (ap-southeast-1)**
   - 이름: `library-finder`
2. [ ] 클러스터 → **Connect** → 연결 방식 Public → **Generate Password**
   - 화면에 Host(예: `gateway01.ap-southeast-1.prod.aws.tidbcloud.com`), Port `4000`, User(예: `2abcDEF.root`)가 나온다.
   - **점 앞부분(`2abcDEF`)이 접두어**다.
   - root 비밀번호는 한 번만 보이니 비밀번호 관리자 등에 보관한다.
3. [ ] SQL 3개를 실행한다. 둘 중 편한 방법으로.
   - **TiDB 콘솔의 SQL Editor**: 파일 내용을 붙여 넣고 실행.
   - **MySQL Workbench**: 새 연결 → Hostname·Port 4000·Username(`접두어.root`) → **SSL 탭 Use SSL: Require** → Test Connection.
   1. `sql/00_create_database_remote.sql` — `'접두어.libfinder'`의 접두어와 `'여기에_비밀번호'`를 바꿔서 실행한다.
      - 새 비밀번호는 **길고 무작위로**, 내 PC DB와 다르게 정한다.
      - 바꾼 내용은 파일에 저장하지 않는다.
   2. `sql/01_schema.sql`
   3. `sql/02_region_seed.sql`
4. [ ] 확인
   - `SELECT COUNT(*) FROM library_finder.region;` → **281**
   - `SELECT name FROM library_finder.region WHERE code='11230';` → **강남구**
5. [ ] Render에 넣을 값 정리 (메모장에 잠깐, 끝나면 지운다)
   - `DB_URL` = `jdbc:mysql://<Host>:4000/library_finder?sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3&serverTimezone=Asia/Seoul&characterEncoding=UTF-8`
   - `DB_USER` = `접두어.libfinder`
   - `DB_PASSWORD` = 1)에서 정한 비밀번호

### 3-3. GitHub에 코드 올리기 (같이 — 커밋·푸시 전에 확인)
1. [ ] GitHub에서 **New repository**
   - 이름 `library-finder`, **Private**
   - README·.gitignore는 만들지 않는다 (빈 저장소).
2. [x] 프로젝트 폴더만의 Git 저장소 만들기와 첫 커밋 — **완료 (2026-11-27, `6384b68`, 파일 110개)**.
   - 홈 폴더를 덮는 다른 저장소와 분리했다.
   - 커밋 전에 확인한 것:
     - 실제 인증키·DB 비밀번호가 든 파일: 0개
     - `target`·`.dev-tomcat`·`.metadata`·`.settings`·`.claude`: 제외됨
     - 1MB 넘는 파일: 없음
3. [ ] 프로젝트 폴더에서 PowerShell을 열고, 1)에서 만든 저장소 주소로 연결해 올린다. `<내아이디>`만 바꾼다.
   ```powershell
   git remote add origin https://github.com/<내아이디>/library-finder.git
   ```
   ```powershell
   git push -u origin main
   ```
   - GitHub 로그인 창(Git Credential Manager)이 뜨면 직접 로그인한다.
   - GitHub 저장소 화면에서 파일이 보이면 끝.
   - 이후 코드를 고치면 `git add .` → `git commit -m "…"` → `git push`. Render가 자동으로 다시 배포한다.

### 3-4. Render — 배포 (본인)
1. [ ] Render 대시보드 → **New → Blueprint** → GitHub 저장소 `library-finder` 선택
   - 저장소의 `render.yaml`을 읽어 무료·싱가포르·Docker 서비스를 만든다.
2. [ ] 값을 물어보면 입력한다.
   - `D4L_AUTH_KEY`: 정보나루 인증키
   - `DB_URL`, `DB_USER`, `DB_PASSWORD`: 3-2의 5)
   - `D4L_DAILY_CAP`은 500으로 이미 들어 있다.
3. [ ] **Apply** → 빌드 (무료 빌드라 5–10분).
   - 로그 끝에 `Tests run: 84, Failures: 0`과 `Tomcat HTTP 포트: 10000`(Render가 정한 포트)이 보이면 된다.
4. [ ] 주소 확인: 서비스 화면 위쪽의 `https://library-finder-xxxx.onrender.com`. **이것이 제출할 주소**다.

### 3-5. UptimeRobot — 잠들지 않게 (본인)
- [ ] **Add New Monitor**
  - 종류 HTTP(s), URL `https://…onrender.com/robots.txt`
  - 간격 5분, 알림은 내 이메일
- [ ] 몇 분 뒤 상태가 Up(초록)인지 본다. 사이트가 죽으면 이메일이 온다.

### 3-6. 확인 (본인 + 같이)
- [ ] `https://주소/health`:
  - "정상 운영 중입니다", 필수 설정 "4개 모두 있음", 데이터베이스 "연결됨"
  - 테이블 8개, 지역 17·264
  - 오늘 호출 0 / 500
- [ ] 검색 "소년이 온다" → [담기] → 관심 목록 → 서울 → [이 책들로 도서관 찾기] → 비교 결과 → [대출 상태 보기].
- [ ] **시크릿 창**으로 열면 관심 목록이 비어 있어야 한다 (방문자별 목록).
- [ ] 다음 날 `/health`를 다시 열어 바로 뜨는지 본다 (핑이 동작 중인지).

---

## 4. 문제 해결

| 증상 | 확인할 것 |
|---|---|
| Render 빌드 실패 | 로그의 첫 `ERROR`. 테스트 실패면 그 테스트 이름 |
| 배포는 됐는데 접속 안 됨 | 로그에 `Tomcat HTTP 포트: …`가 있는지, Health Check 경로가 `/robots.txt`인지 |
| `/health` 데이터베이스 "연결 안 됨" | `DB_URL`의 Host·`:4000`·`sslMode=VERIFY_IDENTITY`, `DB_USER`에 접두어가 붙었는지, 00 스크립트의 GRANT를 실행했는지 |
| 지역 이름 한글이 깨짐 | 02 실행 때 맨 위 `SET NAMES utf8mb4;`가 같이 실행됐는지 → `DELETE FROM library_finder.region;` 후 02 다시 |
| "인증키가 맞지 않습니다" | `D4L_AUTH_KEY` 앞뒤 공백 |
| "오늘 … 조회량을 다 썼습니다" | 하루 상한에 닿음 → 다음 날 풀림. 필요하면 `D4L_DAILY_CAP` 조정 |
| 처음 열 때 1분쯤 걸림 | 잠들었다 깨는 중 → UptimeRobot 모니터가 Up인지 |
| 느리다 (화면마다 수 초) | Render와 TiDB가 같은 지역(싱가포르)인지 |
| 갑자기 DB가 느려짐 | TiDB 대시보드에서 이번 달 무료 RU를 다 썼는지 |

---

## 5. 보안 점검표

- [ ] 인증키·DB 비밀번호는 **Render 환경변수에만** 있다 (GitHub·소스·Dockerfile·이미지·채팅에 없음).
- [ ] GitHub 저장소는 Private이고, 올리기 전에 비밀값 검사를 했다.
- [ ] 서버 DB 비밀번호는 길고 무작위이며 내 PC DB 비밀번호와 다르다.
- [ ] 앱 DB 계정(`접두어.libfinder`)은 SELECT·INSERT·UPDATE·DELETE만 가능하다 (root를 앱에 쓰지 않음).
- [ ] TiDB root 비밀번호는 DB 초기화에만 쓰고 앱에 넣지 않았다.
- [ ] `D4L_DAILY_CAP`이 설정되어 있다.
