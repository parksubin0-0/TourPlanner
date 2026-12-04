-- =========================================================
-- 이미 schema.sql로 DB를 만든 경우에만 실행 (관리자 권한 추가)
-- =========================================================
USE tourplanner;

ALTER TABLE member ADD COLUMN role VARCHAR(10) NOT NULL DEFAULT 'USER' AFTER name;

-- 기본 관리자 계정 (아이디 admin / 비밀번호 admin1234)
INSERT IGNORE INTO member (username, password, name, role)
VALUES ('admin', 'ac9689e2272427085e35b9d3e3e8bed88cb3434828b43b86fc0596cad4c6e270', '관리자', 'ADMIN');
UPDATE member SET role = 'ADMIN' WHERE username = 'admin';
