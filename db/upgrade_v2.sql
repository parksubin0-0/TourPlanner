-- =========================================================
-- 기능 추가(v2)용 DB 변경 스크립트
-- 이미 schema.sql로 DB를 만든 경우에만 한 번 실행하세요.
-- (새로 만드는 경우에는 schema.sql에 이미 반영되어 있음)
-- =========================================================
USE tourplanner;

-- 1) 상세 API 중복 호출 방지 + 소개정보(detailIntro2) + 축제 기간(searchFestival2)
ALTER TABLE attraction
    ADD COLUMN intro_json        TEXT     NULL AFTER homepage,
    ADD COLUMN detail_fetched_at DATETIME NULL AFTER intro_json,
    ADD COLUMN event_start_date  DATE     NULL AFTER detail_fetched_at,
    ADD COLUMN event_end_date    DATE     NULL AFTER event_start_date;

-- 2) 조회 성능용 인덱스
ALTER TABLE attraction
    DROP INDEX idx_area,
    ADD INDEX idx_area_type (area_code, content_type_id),
    ADD INDEX idx_area_sigungu (area_code, sigungu_code),
    ADD INDEX idx_cat (cat1, cat2),
    ADD INDEX idx_modified (modified_time),
    ADD INDEX idx_location (mapy, mapx),
    ADD INDEX idx_event (event_end_date, event_start_date);

-- 3) 시군구 코드표
CREATE TABLE IF NOT EXISTS sigungu (
    area_code     INT          NOT NULL,
    sigungu_code  INT          NOT NULL,
    name          VARCHAR(50)  NOT NULL,
    PRIMARY KEY (area_code, sigungu_code)
);

-- 4) 같은 일정 · 같은 날 · 같은 관광지 중복 방지
ALTER TABLE schedule_item
    ADD UNIQUE KEY uq_item_day (schedule_id, visit_date, content_id);
