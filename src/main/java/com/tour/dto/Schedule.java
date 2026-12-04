package com.tour.dto;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import com.tour.util.CodeUtil;

// 여행 일정
public class Schedule {
    private int id;
    private int memberId;
    private String title;
    private int areaCode;      // 0 = 지역 미지정
    private LocalDate startDate;
    private LocalDate endDate;
    private String memo;
    private int itemCount;     // 등록된 방문지 수 (목록 조회 시 계산)

    public String getAreaName() { return areaCode == 0 ? "지역 미지정" : CodeUtil.areaName(areaCode); }

    // 여행 일수 (1박 2일 -> 2)
    public long getDays() { return ChronoUnit.DAYS.between(startDate, endDate) + 1; }

    // 진행 상태
    public String getStatus() {
        LocalDate today = LocalDate.now();
        if (today.isBefore(startDate)) return "예정";
        if (today.isAfter(endDate)) return "완료";
        return "여행중";
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getMemberId() { return memberId; }
    public void setMemberId(int memberId) { this.memberId = memberId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getAreaCode() { return areaCode; }
    public void setAreaCode(int areaCode) { this.areaCode = areaCode; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getMemo() { return memo; }
    public void setMemo(String memo) { this.memo = memo; }
    public int getItemCount() { return itemCount; }
    public void setItemCount(int itemCount) { this.itemCount = itemCount; }
}
