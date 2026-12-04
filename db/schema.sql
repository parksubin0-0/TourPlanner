-- =========================================================
-- TourPlanner 데이터베이스 스키마 (MySQL 8.x)
-- MySQL Workbench에서 이 파일 전체를 실행하세요.
-- =========================================================
CREATE DATABASE IF NOT EXISTS tourplanner DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE tourplanner;

-- 회원
CREATE TABLE IF NOT EXISTS member (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    password    CHAR(64)     NOT NULL,          -- SHA-256 해시(16진수 64자)
    name        VARCHAR(50)  NOT NULL,
    role        VARCHAR(10)  NOT NULL DEFAULT 'USER',  -- USER: 일반 회원, ADMIN: 관리자(데이터 수집 가능)
    created_at  TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

-- 기본 관리자 계정 (아이디 admin / 비밀번호 admin1234)
INSERT IGNORE INTO member (username, password, name, role)
VALUES ('admin', 'ac9689e2272427085e35b9d3e3e8bed88cb3434828b43b86fc0596cad4c6e270', '관리자', 'ADMIN');

-- 관광지 (TourAPI에서 수집한 데이터)
CREATE TABLE IF NOT EXISTS attraction (
    content_id       VARCHAR(20)  PRIMARY KEY,  -- TourAPI contentid
    content_type_id  INT          NOT NULL,     -- 12 관광지, 14 문화시설, 39 음식점 ...
    title            VARCHAR(200) NOT NULL,
    addr1            VARCHAR(255),
    addr2            VARCHAR(255),
    area_code        INT          DEFAULT 0,    -- 1 서울, 6 부산, 39 제주 ...
    sigungu_code     INT          DEFAULT 0,
    cat1             VARCHAR(20),
    cat2             VARCHAR(20),
    cat3             VARCHAR(20),
    first_image      VARCHAR(500),
    first_image2     VARCHAR(500),
    mapx             DOUBLE,                    -- 경도
    mapy             DOUBLE,                    -- 위도
    tel              VARCHAR(200),
    overview         TEXT,                      -- 상세조회(detailCommon2) 시 채워짐
    homepage         VARCHAR(500),
    intro_json       TEXT,                      -- 소개정보(detailIntro2): 이용시간·휴무일·주차 등 [["항목","값"],...]
    detail_fetched_at DATETIME NULL,            -- 상세 API를 이미 호출했는지 (NULL이면 아직 안 부름)
    event_start_date DATE NULL,                 -- 축제/행사(searchFestival2) 시작일
    event_end_date   DATE NULL,                 -- 축제/행사 종료일
    modified_time    VARCHAR(14),               -- yyyyMMddHHmmss
    collected_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_area_type (area_code, content_type_id),
    INDEX idx_area_sigungu (area_code, sigungu_code),
    INDEX idx_type (content_type_id),
    INDEX idx_cat (cat1, cat2),
    INDEX idx_title (title),
    INDEX idx_modified (modified_time),
    INDEX idx_location (mapy, mapx),
    INDEX idx_event (event_end_date, event_start_date)
);

-- 시군구 코드표 (areaCode2 API로 받아 캐시)
CREATE TABLE IF NOT EXISTS sigungu (
    area_code     INT          NOT NULL,
    sigungu_code  INT          NOT NULL,
    name          VARCHAR(50)  NOT NULL,
    PRIMARY KEY (area_code, sigungu_code)
);

-- 즐겨찾기 (회원 N : 관광지 M)
CREATE TABLE IF NOT EXISTS favorite (
    member_id   INT          NOT NULL,
    content_id  VARCHAR(20)  NOT NULL,
    created_at  TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (member_id, content_id),
    FOREIGN KEY (member_id)  REFERENCES member(id)             ON DELETE CASCADE,
    FOREIGN KEY (content_id) REFERENCES attraction(content_id) ON DELETE CASCADE
);

-- 여행 일정
CREATE TABLE IF NOT EXISTS schedule (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    member_id   INT          NOT NULL,
    title       VARCHAR(100) NOT NULL,
    area_code   INT          DEFAULT 0,         -- 0 = 지역 미지정
    start_date  DATE         NOT NULL,
    end_date    DATE         NOT NULL,
    memo        TEXT,
    created_at  TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (member_id) REFERENCES member(id) ON DELETE CASCADE
);

-- 일정에 포함된 방문지
CREATE TABLE IF NOT EXISTS schedule_item (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    schedule_id  INT          NOT NULL,
    content_id   VARCHAR(20)  NOT NULL,
    visit_date   DATE         NOT NULL,
    visit_order  INT          NOT NULL DEFAULT 1,
    memo         VARCHAR(255),
    UNIQUE KEY uq_item_day (schedule_id, visit_date, content_id),  -- 같은 날 같은 관광지 중복 방지
    FOREIGN KEY (schedule_id) REFERENCES schedule(id)          ON DELETE CASCADE,
    FOREIGN KEY (content_id)  REFERENCES attraction(content_id) ON DELETE CASCADE
);
