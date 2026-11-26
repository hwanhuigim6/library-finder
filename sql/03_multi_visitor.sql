-- 03_multi_visitor.sql — 이미 만든 DB(01_schema.sql 옛 버전)를 공개 배포용으로 바꾼다 (2026-11-27)
-- root로 한 번 실행한다 (ALTER·CREATE 권한 필요). 새로 만드는 DB는 01_schema.sql만 실행하면 되고 이 파일은 필요 없다.
--
-- 1) wish_item: 방문자(브라우저)마다 목록을 나누려고 owner_id를 추가하고 PK를 (owner_id, isbn13)으로 바꾼다.
--    지금까지 담아 둔 행은 owner_id = 'legacy'가 되어 새 쿠키를 받은 브라우저에는 보이지 않는다.
--    (책 정보·수집 결과는 그대로 남으므로, 검색에서 다시 [담기]만 하면 된다.)
-- 2) api_usage: 정보나루 하루 호출 수.

-- 파일이 UTF-8이므로 어떤 클라이언트로 실행해도 한글이 깨지지 않게 연결 문자셋을 정한다
-- (2026-11-27: Docker MySQL 첫 실행 때 이 줄이 없어 지역 이름이 깨져 저장된 것을 확인하고 추가)
SET NAMES utf8mb4;

USE library_finder;

ALTER TABLE wish_item
  ADD COLUMN owner_id CHAR(32) NOT NULL DEFAULT 'legacy' FIRST,
  ADD KEY idx_wish_isbn (isbn13),          -- 외래 키(isbn13)가 쓸 인덱스. PK의 첫 칸이 owner_id로 바뀌므로 따로 둔다
  DROP PRIMARY KEY,
  ADD PRIMARY KEY (owner_id, isbn13);

ALTER TABLE wish_item ALTER COLUMN owner_id DROP DEFAULT;

CREATE TABLE IF NOT EXISTS api_usage (
  day    DATE  NOT NULL,
  calls  INT   NOT NULL,
  PRIMARY KEY (day)
) ENGINE = InnoDB;
