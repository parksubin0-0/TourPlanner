package com.tour.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.tour.util.GeoUtil;

// 일정 상세 화면에서 "N일차" 단위로 방문지를 묶어서 보여주기 위한 객체
public class DayPlan {
    private final int dayNo;
    private final LocalDate date;
    private final List<ScheduleItem> items = new ArrayList<>();
    private double totalKm;     // 이 날 방문 순서대로 이동한 직선거리 합계

    public DayPlan(int dayNo, LocalDate date) {
        this.dayNo = dayNo;
        this.date = date;
    }

    // 방문 순서대로 장소 간 거리를 계산 (좌표가 없는 장소는 건너뛰고 다음 장소와 연결)
    public void calculateRoute() {
        totalKm = 0;
        ScheduleItem prev = null;
        for (ScheduleItem it : items) {
            if (!it.isHasLocation()) continue;
            if (prev != null) {
                double km = GeoUtil.distanceKm(prev.getMapy(), prev.getMapx(), it.getMapy(), it.getMapx());
                it.setLegKm(km);
                totalKm += km;
            }
            prev = it;
        }
    }

    public String getDayOfWeek() {
        return switch (date.getDayOfWeek()) {
            case MONDAY -> "월"; case TUESDAY -> "화"; case WEDNESDAY -> "수";
            case THURSDAY -> "목"; case FRIDAY -> "금"; case SATURDAY -> "토";
            case SUNDAY -> "일";
        };
    }

    // "총 12.4km · 약 24분"
    public String getRouteSummary() {
        if (totalKm <= 0) return "";
        return String.format("%.1fkm", totalKm) + " · 약 " + GeoUtil.formatMinutes(GeoUtil.estimateMinutes(totalKm));
    }

    public double getTotalKm() { return totalKm; }
    public int getDayNo() { return dayNo; }
    public LocalDate getDate() { return date; }
    public List<ScheduleItem> getItems() { return items; }
}
