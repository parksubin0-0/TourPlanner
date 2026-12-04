package com.tour.dto;

import java.time.LocalDate;

import com.tour.util.CodeUtil;
import com.tour.util.GeoUtil;

// 일정에 포함된 방문지 1건 (+ 화면 표시용 관광지 정보)
public class ScheduleItem {
    private int id;
    private int scheduleId;
    private String contentId;
    private LocalDate visitDate;
    private int visitOrder;
    private String memo;

    // attraction 테이블 JOIN 결과
    private String title;
    private String addr1;
    private String firstImage;
    private int contentTypeId;
    private double mapx;   // 경도
    private double mapy;   // 위도

    // 같은 날 바로 앞 방문지에서 이곳까지 직선거리(km), 첫 방문지나 좌표가 없으면 -1
    private double legKm = -1;

    public String getTypeName() { return CodeUtil.typeName(contentTypeId); }
    public boolean isHasLocation() { return GeoUtil.isValid(mapy, mapx); }   // 좌표가 있고 범위 안일 때만

    // "이전 장소에서 3.2km · 약 6분"
    public String getLegText() {
        if (legKm < 0) return "";
        String km = legKm < 1 ? Math.round(legKm * 1000) + "m" : String.format("%.1fkm", legKm);
        return km + " · 약 " + GeoUtil.formatMinutes(GeoUtil.estimateMinutes(legKm));
    }

    public double getMapx() { return mapx; }
    public void setMapx(double mapx) { this.mapx = mapx; }
    public double getMapy() { return mapy; }
    public void setMapy(double mapy) { this.mapy = mapy; }
    public double getLegKm() { return legKm; }
    public void setLegKm(double legKm) { this.legKm = legKm; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getScheduleId() { return scheduleId; }
    public void setScheduleId(int scheduleId) { this.scheduleId = scheduleId; }
    public String getContentId() { return contentId; }
    public void setContentId(String contentId) { this.contentId = contentId; }
    public LocalDate getVisitDate() { return visitDate; }
    public void setVisitDate(LocalDate visitDate) { this.visitDate = visitDate; }
    public int getVisitOrder() { return visitOrder; }
    public void setVisitOrder(int visitOrder) { this.visitOrder = visitOrder; }
    public String getMemo() { return memo; }
    public void setMemo(String memo) { this.memo = memo; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAddr1() { return addr1; }
    public void setAddr1(String addr1) { this.addr1 = addr1; }
    public String getFirstImage() { return firstImage; }
    public void setFirstImage(String firstImage) { this.firstImage = firstImage; }
    public int getContentTypeId() { return contentTypeId; }
    public void setContentTypeId(int contentTypeId) { this.contentTypeId = contentTypeId; }
}
