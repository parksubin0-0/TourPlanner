package com.tour.api;

import java.util.List;

import com.tour.dto.Attraction;

// 목록형 API 응답 한 페이지: 관광지 목록 + 전체 건수
public class ApiPage {
    private final List<Attraction> items;
    private final int totalCount;

    public ApiPage(List<Attraction> items, int totalCount) {
        this.items = items;
        this.totalCount = totalCount;
    }

    public List<Attraction> getItems() { return items; }
    public int getTotalCount() { return totalCount; }
}
