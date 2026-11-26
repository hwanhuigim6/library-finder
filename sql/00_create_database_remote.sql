-- 00_create_database_remote.sql — 배포용 DB(TiDB Cloud 등 호스팅 MySQL)에 처음 한 번, 관리자 계정으로 실행
-- 내 PC용 00_create_database.sql과 다른 점: 앱이 다른 서버에서 접속하므로 계정 호스트가 'localhost'가 아니라 '%'.
--
-- ※ 바꿔서 실행할 곳 2개 (Workbench·TiDB SQL 편집기에서만 바꾸고, 바꾼 내용은 이 파일에 저장하지 않는다)
--    1) '접두어.libfinder' — TiDB Cloud는 사용자 이름 앞에 클러스터 접두어가 붙는다 (예: 2abcDEF.libfinder).
--       접두어는 TiDB 콘솔의 Connect 화면에서 root 사용자 이름(예: 2abcDEF.root)의 점 앞부분이다.
--       TiDB가 아닌 일반 MySQL이면 그냥 'libfinder'.
--    2) '여기에_비밀번호' — 새로 정한 길고 무작위인 비밀번호 (내 PC DB 비밀번호와 다르게).
--    같은 사용자 이름을 앱 환경변수 DB_USER에, 비밀번호를 DB_PASSWORD에 넣는다.
-- 이어서 01_schema.sql, 02_region_seed.sql을 실행한다. (03_multi_visitor.sql은 필요 없음 — 01이 이미 새 모양)
-- 2026-11-27: TiDB 8.5.8(로컬 Docker)에서 이 세 파일이 그대로 실행되는 것을 확인했다.

-- 파일이 UTF-8이므로 어떤 클라이언트로 실행해도 한글이 깨지지 않게 연결 문자셋을 정한다
-- (2026-11-27: Docker MySQL 첫 실행 때 이 줄이 없어 지역 이름이 깨져 저장된 것을 확인하고 추가)
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS library_finder
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS '접두어.libfinder'@'%' IDENTIFIED BY '여기에_비밀번호';

-- 앱은 데이터 읽기·쓰기만 한다
GRANT SELECT, INSERT, UPDATE, DELETE ON library_finder.* TO '접두어.libfinder'@'%';
