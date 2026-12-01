-- 01_schema.sql — 테이블 확정본 (PLAN.md 5장의 설계를 옮김)
-- root로 실행한다. 여러 번 실행해도 이미 있는 테이블은 건드리지 않는다.
-- 처음부터 다시 만들려면: DROP DATABASE library_finder; 후 00, 01을 다시 실행.

-- 파일이 UTF-8이므로 어떤 클라이언트로 실행해도 한글이 깨지지 않게 연결 문자셋을 정한다
-- (2026-11-27: Docker MySQL 첫 실행 때 이 줄이 없어 지역 이름이 깨져 저장된 것을 확인하고 추가)
SET NAMES utf8mb4;

USE library_finder;

-- 책(판본) 정보: 정보나루 srchBooks에서 받은 값
CREATE TABLE IF NOT EXISTS book (
  isbn13      CHAR(13)       NOT NULL,
  title       VARCHAR(1000)  NOT NULL,
  authors     VARCHAR(1000),
  publisher   VARCHAR(300),
  pub_year    VARCHAR(10),
  vol         VARCHAR(100),
  image_url   VARCHAR(1000),             -- URL만 저장. 이미지 파일은 저장하지 않는다 (매뉴얼 이용 조건)
  updated_at  DATETIME       NOT NULL,
  PRIMARY KEY (isbn13)
) ENGINE = InnoDB;

-- 관심 도서 목록: 방문자(브라우저)마다 따로. owner_id = 쿠키의 무작위 ID (web.Visitor)
-- (처음에는 사용자 1명 전제로 PK가 isbn13뿐이었다. 이미 만든 DB는 03_multi_visitor.sql로 바꾼다)
CREATE TABLE IF NOT EXISTS wish_item (
  owner_id  CHAR(32)  NOT NULL,
  isbn13    CHAR(13)  NOT NULL,
  added_at  DATETIME  NOT NULL,
  PRIMARY KEY (owner_id, isbn13),
  KEY idx_wish_isbn (isbn13),
  CONSTRAINT fk_wish_book FOREIGN KEY (isbn13) REFERENCES book (isbn13)
) ENGINE = InnoDB;

-- 도서관 정보: libSrchByBook 응답으로 갱신
CREATE TABLE IF NOT EXISTS library (
  lib_code        VARCHAR(20)    NOT NULL,
  lib_name        VARCHAR(300)   NOT NULL,
  address         VARCHAR(500),
  tel             VARCHAR(100),
  homepage        VARCHAR(1000),
  closed          TEXT,                  -- 휴관일: 길이 제한이 문서에 없어 TEXT
  operating_time  TEXT,                  -- 운영시간: 위와 같은 이유
  latitude        VARCHAR(30),
  longitude       VARCHAR(30),
  updated_at      DATETIME       NOT NULL,
  PRIMARY KEY (lib_code)
) ENGINE = InnoDB;

-- 수집 기록: "이 책을 이 지역 범위로 조회한 결과" (책 × 지역 범위마다 1행)
--   succeeded_at IS NULL            → 한 번도 성공 못 함 = 확인 불가
--   succeeded_at 있음, last_error 없음 → 정상 (0곳도 정상)
--   succeeded_at 있음, last_error 있음 → 최신 시도 실패, 예전 데이터 사용 중
CREATE TABLE IF NOT EXISTS holding_fetch (
  fetch_id         BIGINT        NOT NULL AUTO_INCREMENT,
  isbn13           CHAR(13)      NOT NULL,
  region           CHAR(2)       NOT NULL,
  dtl_region       VARCHAR(5)    NOT NULL DEFAULT '',   -- '' = 광역 전체. NULL은 UNIQUE에서 중복을 못 막아서 쓰지 않음
  succeeded_at     DATETIME      NULL,
  num_found        INT           NULL,
  last_attempt_at  DATETIME      NOT NULL,
  last_error       VARCHAR(500)  NULL,
  PRIMARY KEY (fetch_id),
  UNIQUE KEY uk_fetch_scope (isbn13, region, dtl_region),
  CONSTRAINT fk_fetch_book FOREIGN KEY (isbn13) REFERENCES book (isbn13)
) ENGINE = InnoDB;

-- 소장: 마지막 성공 수집에서 나온 도서관 목록
CREATE TABLE IF NOT EXISTS holding (
  fetch_id  BIGINT       NOT NULL,
  lib_code  VARCHAR(20)  NOT NULL,
  PRIMARY KEY (fetch_id, lib_code),
  CONSTRAINT fk_holding_fetch   FOREIGN KEY (fetch_id) REFERENCES holding_fetch (fetch_id) ON DELETE CASCADE,
  CONSTRAINT fk_holding_library FOREIGN KEY (lib_code) REFERENCES library (lib_code)
) ENGINE = InnoDB;

-- 대출 가능 여부 (도서관 상세를 펼쳤을 때만) — 5단계에서 사용
CREATE TABLE IF NOT EXISTS loan_check (
  lib_code         VARCHAR(20)   NOT NULL,
  isbn13           CHAR(13)      NOT NULL,
  has_book         CHAR(1)       NULL,
  loan_available   CHAR(1)       NULL,
  basis_date       DATE          NULL,      -- 조회일 - 1일 (매뉴얼: 조회일 전날의 대출 상태)
  checked_at       DATETIME      NULL,
  last_attempt_at  DATETIME      NOT NULL,
  last_error       VARCHAR(500)  NULL,
  PRIMARY KEY (lib_code, isbn13),
  CONSTRAINT fk_loan_library FOREIGN KEY (lib_code) REFERENCES library (lib_code),
  CONSTRAINT fk_loan_book    FOREIGN KEY (isbn13)   REFERENCES book (isbn13)
) ENGINE = InnoDB;

-- 지역 코드: 매뉴얼 부록 표 (데이터는 02_region_seed.sql — 광역 17 + 세부지역 264)
CREATE TABLE IF NOT EXISTS region (
  code         VARCHAR(5)   NOT NULL,
  name         VARCHAR(50)  NOT NULL,
  parent_code  CHAR(2)      NULL,
  PRIMARY KEY (code)
) ENGINE = InnoDB;

-- 정보나루 호출 수 (하루 1행). 공개 서버에서 누구나 버튼을 눌러 인증키 호출량을 다 쓰지 못하게
-- 하루 상한(환경변수 D4L_DAILY_CAP, 기본 500)을 넘으면 앱이 호출하지 않는다 (api.DailyCapBudget, dao.ApiUsageDao)
CREATE TABLE IF NOT EXISTS api_usage (
  day    DATE  NOT NULL,
  calls  INT   NOT NULL,
  PRIMARY KEY (day)
) ENGINE = InnoDB;
