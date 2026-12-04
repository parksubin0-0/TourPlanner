package com.tour.dto;

// 통계 1행 (예: "서울", 120건, 막대그래프 비율 80%)
public class CountStat {
    private final String label;
    private final int count;
    private int percent;

    public CountStat(String label, int count) {
        this.label = label;
        this.count = count;
    }

    public String getLabel() { return label; }
    public int getCount() { return count; }
    public int getPercent() { return percent; }
    public void setPercent(int percent) { this.percent = percent; }
}
