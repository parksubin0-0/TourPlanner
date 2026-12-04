package com.tour.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.google.gson.Gson;
import com.tour.util.CodeUtil;
import com.tour.util.GeoUtil;

// 관광지 정보 (TourAPI 응답 item 1개 = 객체 1개 = attraction 테이블 행 1개)
public class Attraction {
    private String contentId;
    private int contentTypeId;
    private String title;
    private String addr1;
    private String addr2;
    private int areaCode;
    private int sigunguCode;
    private String cat1;
    private String cat2;
    private String cat3;
    private String firstImage;
    private String firstImage2;
    private double mapx;   // 경도
    private double mapy;   // 위도
    private String tel;
    private String overview;
    private String homepage;
    private String modifiedTime;
    private int favCount;  // 즐겨찾기 수 (조회 시 계산)

    private String introJson;        // 소개정보(detailIntro2) [["이용시간","09:00~18:00"], ...]
    private boolean detailFetched;   // 상세 API를 이미 호출했는지 (빈 소개글이어도 다시 부르지 않기 위함)
    private LocalDate eventStartDate; // 축제 시작일
    private LocalDate eventEndDate;   // 축제 종료일
    private double distanceKm = -1;   // 기준 지점과의 거리 (주변 추천에서만 사용)
    private int usedCount;            // 일정에 들어간 횟수 (관리자 데이터 관리 화면에서만 사용)

    // ===== JSP 화면 표시용 계산 속성 =====
    public String getAreaName() { return CodeUtil.areaName(areaCode); }
    public String getTypeName() { return CodeUtil.typeName(contentTypeId); }

    // 중분류(cat2) 이름이 있으면 중분류, 없으면 대분류(cat1)
    public String getCatName() {
        String n = CodeUtil.catName(cat2);
        return n.isEmpty() ? CodeUtil.catName(cat1) : n;
    }

    // 소개정보 JSON → 화면 표에 쓸 [항목, 값] 목록
    public List<String[]> getIntroRows() {
        if (introJson == null || introJson.isBlank()) return Collections.emptyList();
        try {
            String[][] rows = new Gson().fromJson(introJson, String[][].class);
            return rows == null ? Collections.emptyList() : Arrays.asList(rows);
        } catch (RuntimeException e) {
            return Collections.emptyList();
        }
    }

    // 축제 기간 "2026.12.11 ~ 2027.01.10"
    public String getEventPeriod() {
        if (eventStartDate == null) return "";
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy.MM.dd");
        return eventStartDate.format(f) + (eventEndDate == null ? "" : " ~ " + eventEndDate.format(f));
    }

    // 거리 표시 "850m" / "3.2km"
    public String getDistanceText() {
        if (distanceKm < 0) return "";
        return distanceKm < 1 ? Math.round(distanceKm * 1000) + "m" : String.format("%.1fkm", distanceKm);
    }

    public String getFullAddress() {
        String a = addr1 == null ? "" : addr1;
        if (addr2 != null && !addr2.isBlank()) a += " " + addr2;
        return a.trim();
    }

    // 20250101123000 -> 2025.01.01
    public String getModifiedDate() {
        if (modifiedTime == null || modifiedTime.length() < 8) return "";
        return modifiedTime.substring(0, 4) + "." + modifiedTime.substring(4, 6) + "." + modifiedTime.substring(6, 8);
    }

    public boolean isHasLocation() { return GeoUtil.isValid(mapy, mapx); }   // 좌표가 있고 범위 안일 때만

    // ===== getter / setter =====
    public String getContentId() { return contentId; }
    public void setContentId(String contentId) { this.contentId = contentId; }
    public int getContentTypeId() { return contentTypeId; }
    public void setContentTypeId(int contentTypeId) { this.contentTypeId = contentTypeId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAddr1() { return addr1; }
    public void setAddr1(String addr1) { this.addr1 = addr1; }
    public String getAddr2() { return addr2; }
    public void setAddr2(String addr2) { this.addr2 = addr2; }
    public int getAreaCode() { return areaCode; }
    public void setAreaCode(int areaCode) { this.areaCode = areaCode; }
    public int getSigunguCode() { return sigunguCode; }
    public void setSigunguCode(int sigunguCode) { this.sigunguCode = sigunguCode; }
    public String getCat1() { return cat1; }
    public void setCat1(String cat1) { this.cat1 = cat1; }
    public String getCat2() { return cat2; }
    public void setCat2(String cat2) { this.cat2 = cat2; }
    public String getCat3() { return cat3; }
    public void setCat3(String cat3) { this.cat3 = cat3; }
    public String getFirstImage() { return firstImage; }
    public void setFirstImage(String firstImage) { this.firstImage = firstImage; }
    public String getFirstImage2() { return firstImage2; }
    public void setFirstImage2(String firstImage2) { this.firstImage2 = firstImage2; }
    public double getMapx() { return mapx; }
    public void setMapx(double mapx) { this.mapx = mapx; }
    public double getMapy() { return mapy; }
    public void setMapy(double mapy) { this.mapy = mapy; }
    public String getTel() { return tel; }
    public void setTel(String tel) { this.tel = tel; }
    public String getOverview() { return overview; }
    public void setOverview(String overview) { this.overview = overview; }
    public String getHomepage() { return homepage; }
    public void setHomepage(String homepage) { this.homepage = homepage; }
    public String getModifiedTime() { return modifiedTime; }
    public void setModifiedTime(String modifiedTime) { this.modifiedTime = modifiedTime; }
    public int getFavCount() { return favCount; }
    public void setFavCount(int favCount) { this.favCount = favCount; }
    public String getIntroJson() { return introJson; }
    public void setIntroJson(String introJson) { this.introJson = introJson; }
    public boolean isDetailFetched() { return detailFetched; }
    public void setDetailFetched(boolean detailFetched) { this.detailFetched = detailFetched; }
    public LocalDate getEventStartDate() { return eventStartDate; }
    public void setEventStartDate(LocalDate eventStartDate) { this.eventStartDate = eventStartDate; }
    public LocalDate getEventEndDate() { return eventEndDate; }
    public void setEventEndDate(LocalDate eventEndDate) { this.eventEndDate = eventEndDate; }
    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }
    public int getUsedCount() { return usedCount; }
    public void setUsedCount(int usedCount) { this.usedCount = usedCount; }
}
