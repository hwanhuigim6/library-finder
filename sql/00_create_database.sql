-- 00_create_database.sql
-- MySQL Workbench에서 root로 한 번 실행한다.
--
-- ※ 비밀번호: 아래 '여기에_비밀번호' 부분을 Workbench 편집기에서만 바꿔 실행하고,
--    바꾼 내용은 이 파일에 저장하지 않는다. 같은 비밀번호를 환경변수 DB_PASSWORD에 넣는다.

-- 파일이 UTF-8이므로 어떤 클라이언트로 실행해도 한글이 깨지지 않게 연결 문자셋을 정한다
-- (2026-11-27: Docker MySQL 첫 실행 때 이 줄이 없어 지역 이름이 깨져 저장된 것을 확인하고 추가)
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS library_finder
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

-- 이 앱 전용 계정 (root를 앱에서 쓰지 않는다)
CREATE USER IF NOT EXISTS 'libfinder'@'localhost' IDENTIFIED BY '여기에_비밀번호';

-- 앱은 데이터 읽기·쓰기만 한다. 테이블 생성(01_schema.sql)은 root로 실행한다.
GRANT SELECT, INSERT, UPDATE, DELETE ON library_finder.* TO 'libfinder'@'localhost';
