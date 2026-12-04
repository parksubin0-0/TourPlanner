package com.tour.util;

import java.util.ArrayDeque;
import java.util.Deque;

// 사용자 화면에서 자동으로 일어나는 TourAPI 호출(검색 보충, 상세 정보, 축제, 시군구)의 서버 전체 상한
// 공공데이터포털 개발계정은 하루 호출 횟수에 제한이 있으므로,
// 검색어를 계속 바꿔 가며 요청해도 키의 하루 한도를 다 써 버리지 않게 막음
// (관리자가 직접 누르는 "데이터 수집"은 여기에 포함하지 않음)
public class ApiQuota {
    public static final int PER_MINUTE = 20;
    public static final int PER_DAY = 500;

    private static final long MINUTE = 60_000L;
    private static final long DAY = 24 * 60 * MINUTE;
    private static final Deque<Long> calls = new ArrayDeque<>();   // 최근 24시간 호출 시각

    // n번 호출해도 되면 기록하고 true, 한도를 넘으면 false
    public static synchronized boolean tryAcquire(int n) {
        long now = System.currentTimeMillis();
        while (!calls.isEmpty() && now - calls.peekFirst() > DAY) calls.pollFirst();   // 24시간 지난 기록 삭제

        int lastMinute = 0;
        for (var it = calls.descendingIterator(); it.hasNext(); ) {
            if (now - it.next() > MINUTE) break;
            lastMinute++;
        }
        if (lastMinute + n > PER_MINUTE || calls.size() + n > PER_DAY) return false;

        for (int i = 0; i < n; i++) calls.addLast(now);
        return true;
    }

    public static boolean tryAcquire() {
        return tryAcquire(1);
    }
}
