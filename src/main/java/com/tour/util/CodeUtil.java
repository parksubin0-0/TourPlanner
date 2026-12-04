package com.tour.util;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

// TourAPI 지역코드 / 관광타입 / 분류 / 정렬 코드표
public class CodeUtil {
    public static final Map<Integer, String> AREAS;
    public static final Map<Integer, String> TYPES;
    public static final Map<String, String> CATS;       // 서비스 분류(cat1 대분류, cat2 중분류)
    public static final Map<String, String> ARRANGES;   // 수집 정렬 옵션(arrange)
    private static final Map<Integer, String> AREA_TO_LDONG;  // areaCode → 법정동 시도코드(lDongRegnCd)

    static {
        Map<Integer, String> a = new LinkedHashMap<>();
        a.put(1, "서울");  a.put(2, "인천");  a.put(3, "대전");  a.put(4, "대구");
        a.put(5, "광주");  a.put(6, "부산");  a.put(7, "울산");  a.put(8, "세종");
        a.put(31, "경기"); a.put(32, "강원"); a.put(33, "충북"); a.put(34, "충남");
        a.put(35, "경북"); a.put(36, "경남"); a.put(37, "전북"); a.put(38, "전남");
        a.put(39, "제주");
        AREAS = Collections.unmodifiableMap(a);

        // 이 서비스에서 다루는 관광 유형 (검색 필터 · 데이터 수집 · 저장 모두 이 3가지만)
        //   관광지: 기본 데이터 / 음식점: 주변 맛집 추천 / 축제: 여행 기간 축제 추천
        Map<Integer, String> t = new LinkedHashMap<>();
        t.put(12, "관광지"); t.put(39, "음식점"); t.put(15, "축제/공연/행사");
        TYPES = Collections.unmodifiableMap(t);

        // 3자리 = 대분류(cat1), 5자리 = 중분류(cat2) - 위 유형에서 실제로 나오는 분류만
        Map<String, String> c = new LinkedHashMap<>();
        c.put("A01", "자연");          c.put("A0101", "└ 자연관광지");   c.put("A0102", "└ 관광자원");
        c.put("A02", "인문(문화/역사)"); c.put("A0201", "└ 역사관광지");   c.put("A0202", "└ 휴양관광지");
        c.put("A0203", "└ 체험관광지");  c.put("A0204", "└ 산업관광지");   c.put("A0205", "└ 건축/조형물");
        c.put("A05", "음식");
        CATS = Collections.unmodifiableMap(c);

        Map<String, String> r = new LinkedHashMap<>();
        r.put("C", "최근 수정순");
        r.put("D", "최근 등록순");
        r.put("A", "제목순");
        r.put("Q", "사진 있는 곳만 · 최근 수정순");
        r.put("R", "사진 있는 곳만 · 최근 등록순");
        r.put("O", "사진 있는 곳만 · 제목순");
        ARRANGES = Collections.unmodifiableMap(r);

        Map<Integer, String> l = new LinkedHashMap<>();
        l.put(1, "11");  l.put(2, "28");  l.put(3, "30");  l.put(4, "27");
        l.put(5, "29");  l.put(6, "26");  l.put(7, "31");  l.put(8, "36");
        l.put(31, "41"); l.put(32, "51"); l.put(33, "43"); l.put(34, "44");
        l.put(35, "47"); l.put(36, "48"); l.put(37, "52"); l.put(38, "46");
        l.put(39, "50");
        AREA_TO_LDONG = Collections.unmodifiableMap(l);
    }

    public static String areaName(int code) {
        return AREAS.getOrDefault(code, "기타");
    }

    public static String typeName(int code) {
        return TYPES.getOrDefault(code, "기타");
    }

    public static String catName(String code) {
        if (code == null) return "";
        String name = CATS.get(code);
        return name == null ? "" : name.replace("└ ", "");
    }

    // 축제 API(searchFestival2)는 areaCode 대신 법정동 시도코드(lDongRegnCd)로 지역을 구분함
    public static String toLDongCode(int areaCode) {
        return AREA_TO_LDONG.getOrDefault(areaCode, "");
    }

    public static int fromLDongCode(String lDong) {
        for (Map.Entry<Integer, String> e : AREA_TO_LDONG.entrySet()) {
            if (e.getValue().equals(lDong)) return e.getKey();
        }
        // 옛 코드(강원 42, 전북 45)도 인식
        if ("42".equals(lDong)) return 32;
        if ("45".equals(lDong)) return 37;
        return 0;
    }
}
