package com.tour.api;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.tour.dto.Attraction;
import com.tour.util.CodeUtil;
import com.tour.util.Config;

/*
 * 한국관광공사 국문 관광정보 서비스(TourAPI 4.0, KorService2) 호출 클래스
 *
 * 1. 요청 파라미터로 API 요청 URL을 작성
 * 2. HttpClient로 HTTP GET 요청
 * 3. JSON 응답 문자열을 Gson JsonParser로 트리(JsonObject) 구조로 변환
 * 4. response > header > resultCode 로 성공 여부 확인
 * 5. response > body > items > item[] 를 Attraction 객체 목록으로 변환
 *
 * 응답 예)
 * {"response":{"header":{"resultCode":"0000","resultMsg":"OK"},
 *   "body":{"items":{"item":[{"contentid":"126508","title":"경복궁", ...}]},
 *           "numOfRows":10,"pageNo":1,"totalCount":123}}}
 */
public class TourApiService {
    private final String baseUrl;
    private final String serviceKey;
    private final HttpClient client;

    public TourApiService() {
        this.baseUrl = Config.get("tour.api.baseUrl", "https://apis.data.go.kr/B551011/KorService2");
        this.serviceKey = Config.get("tour.api.key");
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public static boolean isKeyConfigured() {
        return !Config.get("tour.api.key").isEmpty();
    }

    // ---------------------------------------------------------------
    // 지역기반 관광정보 조회 (areaBasedList2)
    // ---------------------------------------------------------------
    public ApiPage areaBasedList(int areaCode, int contentTypeId, int pageNo, int numOfRows) throws TourApiException {
        return areaBasedList(areaCode, contentTypeId, "C", pageNo, numOfRows);
    }

    // arrange: A 제목순, C 수정일순, D 생성일순 / O·Q·R 은 대표이미지가 있는 것만 (제목·수정일·생성일순)
    public ApiPage areaBasedList(int areaCode, int contentTypeId, String arrange, int pageNo, int numOfRows) throws TourApiException {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("numOfRows", String.valueOf(numOfRows));
        params.put("pageNo", String.valueOf(pageNo));
        params.put("arrange", safeArrange(arrange));
        if (areaCode > 0) params.put("areaCode", String.valueOf(areaCode));
        if (contentTypeId > 0) params.put("contentTypeId", String.valueOf(contentTypeId));

        JsonObject body = call("areaBasedList2", params);
        return toPage(body, areaCode);
    }

    // ---------------------------------------------------------------
    // 키워드 검색 조회 (searchKeyword2)
    // ---------------------------------------------------------------
    public ApiPage searchKeyword(String keyword, int areaCode, int contentTypeId, int pageNo, int numOfRows) throws TourApiException {
        return searchKeyword(keyword, areaCode, contentTypeId, "C", pageNo, numOfRows);
    }

    public ApiPage searchKeyword(String keyword, int areaCode, int contentTypeId, String arrange, int pageNo, int numOfRows) throws TourApiException {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("numOfRows", String.valueOf(numOfRows));
        params.put("pageNo", String.valueOf(pageNo));
        params.put("arrange", safeArrange(arrange));
        params.put("keyword", keyword);
        if (areaCode > 0) params.put("areaCode", String.valueOf(areaCode));
        if (contentTypeId > 0) params.put("contentTypeId", String.valueOf(contentTypeId));

        JsonObject body = call("searchKeyword2", params);
        return toPage(body, areaCode);
    }

    // ---------------------------------------------------------------
    // 공통정보 상세 조회 (detailCommon2) - 개요(overview), 홈페이지
    // ---------------------------------------------------------------
    public Attraction detailCommon(String contentId) throws TourApiException {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("contentId", contentId);

        JsonObject body = call("detailCommon2", params);
        List<JsonObject> items = extractItems(body);
        if (items.isEmpty()) return null;

        JsonObject item = items.get(0);
        Attraction a = toAttraction(item, 0);
        a.setOverview(cleanHtml(str(item, "overview")));
        a.setHomepage(extractUrl(str(item, "homepage")));
        return a;
    }

    // ---------------------------------------------------------------
    // 소개정보 조회 (detailIntro2) - 이용시간, 휴무일, 주차, 입장료 등
    // 관광 유형(contentTypeId)마다 응답 항목 이름이 달라서, 유형별 [JSON 키 → 화면 항목명] 표로 변환
    // (이 서비스가 다루는 관광지 · 축제 · 음식점 3가지)
    // 결과: [["이용시간","09:00~18:00"], ["쉬는 날","월요일"], ...] (값이 비어 있는 항목은 제외)
    // ---------------------------------------------------------------
    private static final Map<Integer, String[][]> INTRO_FIELDS = new LinkedHashMap<>();
    static {
        INTRO_FIELDS.put(12, new String[][] {   // 관광지
            {"usetime", "이용시간"}, {"restdate", "쉬는 날"}, {"useseason", "이용시기"}, {"infocenter", "문의 및 안내"},
            {"parking", "주차"}, {"chkbabycarriage", "유모차 대여"}, {"chkpet", "반려동물 동반"},
            {"chkcreditcard", "신용카드"}, {"expguide", "체험 안내"}, {"expagerange", "체험 가능 연령"}});
        INTRO_FIELDS.put(15, new String[][] {   // 축제/공연/행사
            {"eventplace", "행사 장소"}, {"playtime", "공연시간"}, {"usetimefestival", "이용요금"},
            {"spendtimefestival", "관람 소요시간"}, {"agelimit", "관람 가능 연령"}, {"program", "행사 프로그램"},
            {"subevent", "부대행사"}, {"sponsor1", "주최"}, {"sponsor1tel", "주최자 연락처"}, {"bookingplace", "예매처"}});
        INTRO_FIELDS.put(39, new String[][] {   // 음식점
            {"firstmenu", "대표 메뉴"}, {"treatmenu", "취급 메뉴"}, {"opentimefood", "영업시간"}, {"restdatefood", "쉬는 날"},
            {"infocenterfood", "문의 및 안내"}, {"reservationfood", "예약 안내"}, {"packing", "포장"},
            {"parkingfood", "주차"}, {"kidsfacility", "어린이 놀이방"}});
    }

    public List<String[]> detailIntro(String contentId, int contentTypeId) throws TourApiException {
        String[][] fields = INTRO_FIELDS.get(contentTypeId);
        List<String[]> rows = new ArrayList<>();
        if (fields == null) return rows;

        Map<String, String> params = new LinkedHashMap<>();
        params.put("contentId", contentId);
        params.put("contentTypeId", String.valueOf(contentTypeId));
        List<JsonObject> items = extractItems(call("detailIntro2", params));
        if (items.isEmpty()) return rows;

        JsonObject item = items.get(0);
        for (String[] f : fields) {
            String v = cleanHtml(str(item, f[0]));
            if (v.isEmpty() || "0".equals(v)) continue;   // 값이 없거나 0 이면 표시하지 않음
            if ("1".equals(v) && f[0].startsWith("chk")) v = "가능";
            rows.add(new String[] {f[1], v});
        }
        return rows;
    }

    // ---------------------------------------------------------------
    // 행사정보 조회 (searchFestival2) - 기간과 지역에 맞는 축제/행사
    // 주의: 이 API는 areaCode 대신 법정동 시도코드(lDongRegnCd)로 지역을 거름
    // ---------------------------------------------------------------
    public List<Attraction> searchFestival(int areaCode, LocalDate start, LocalDate end, int numOfRows) throws TourApiException {
        DateTimeFormatter ymd = DateTimeFormatter.BASIC_ISO_DATE;   // yyyyMMdd
        Map<String, String> params = new LinkedHashMap<>();
        params.put("numOfRows", String.valueOf(numOfRows));
        params.put("pageNo", "1");
        params.put("arrange", "A");
        params.put("eventStartDate", start.format(ymd));
        params.put("eventEndDate", end.format(ymd));
        String lDong = CodeUtil.toLDongCode(areaCode);
        if (!lDong.isEmpty()) params.put("lDongRegnCd", lDong);

        List<Attraction> list = new ArrayList<>();
        for (JsonObject item : extractItems(call("searchFestival2", params))) {
            Attraction a = toAttraction(item, areaCode);
            if (a.getAreaCode() == 0) a.setAreaCode(CodeUtil.fromLDongCode(str(item, "lDongRegnCd")));
            if (a.getContentTypeId() == 0) a.setContentTypeId(15);
            a.setEventStartDate(toDate(str(item, "eventstartdate")));
            a.setEventEndDate(toDate(str(item, "eventenddate")));
            if (a.getEventStartDate() != null && a.getEventEndDate() != null) list.add(a);
        }
        return list;
    }

    // ---------------------------------------------------------------
    // 지역코드 조회 (areaCode2) - 시도 안의 시군구 목록 {코드: 이름}
    // ---------------------------------------------------------------
    public Map<Integer, String> sigunguCodes(int areaCode) throws TourApiException {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("areaCode", String.valueOf(areaCode));
        params.put("numOfRows", "100");
        params.put("pageNo", "1");
        Map<Integer, String> map = new LinkedHashMap<>();
        for (JsonObject item : extractItems(call("areaCode2", params))) {
            int code = toInt(str(item, "code"));
            if (code > 0) map.put(code, str(item, "name"));
        }
        return map;
    }

    // ===============================================================
    // 내부 구현
    // ===============================================================

    // API 호출 후 response.body 부분을 반환
    private JsonObject call(String operation, Map<String, String> params) throws TourApiException {
        if (serviceKey.isEmpty()) {
            throw new TourApiException("config.properties 에 tour.api.key(서비스키)가 설정되지 않았습니다.");
        }

        // 1. 요청 URL 작성 (공통 파라미터 + 개별 파라미터)
        StringBuilder url = new StringBuilder(baseUrl).append('/').append(operation);
        url.append("?serviceKey=").append(encodedKey());
        url.append("&MobileOS=ETC&MobileApp=TourPlanner&_type=json");
        for (Map.Entry<String, String> e : params.entrySet()) {
            url.append('&').append(e.getKey()).append('=')
               .append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
        }

        // 2. HTTP GET 요청
        String responseBody;
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url.toString()))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new TourApiException("API 호출 실패 (HTTP " + response.statusCode() + ")");
            }
            responseBody = response.body().trim();
        } catch (TourApiException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TourApiException("API 호출이 중단되었습니다.", e);
        } catch (Exception e) {
            throw new TourApiException("API 서버에 연결할 수 없습니다: " + e.getMessage(), e);
        }

        // 인증키 오류 등은 JSON이 아니라 XML로 응답이 오는 경우가 있음
        if (responseBody.startsWith("<")) {
            throw new TourApiException("API 오류 응답: " + extractXmlMessage(responseBody));
        }

        // 3. JSON 파싱
        JsonObject root;
        try {
            root = JsonParser.parseString(responseBody).getAsJsonObject();
        } catch (JsonSyntaxException | IllegalStateException e) {
            throw new TourApiException("JSON 파싱 실패: " + abbreviate(responseBody), e);
        }

        // 4. 결과 코드 확인
        if (!root.has("response")) {
            // 예) {"resultCode":"10","resultMsg":"INVALID_REQUEST_PARAMETER_ERROR(numOfRows)"}
            throw new TourApiException("API 오류: " + str(root, "resultCode") + " " + str(root, "resultMsg"));
        }
        JsonObject response = root.getAsJsonObject("response");
        JsonObject header = response.getAsJsonObject("header");
        String resultCode = str(header, "resultCode");
        if (!"0000".equals(resultCode)) {
            throw new TourApiException("API 오류: " + resultCode + " " + str(header, "resultMsg"));
        }
        return response.getAsJsonObject("body");
    }

    // 공공데이터포털의 Decoding 키는 URL 인코딩이 필요하고, Encoding 키(%가 포함됨)는 그대로 사용
    private String encodedKey() {
        return serviceKey.contains("%") ? serviceKey : URLEncoder.encode(serviceKey, StandardCharsets.UTF_8);
    }

    private ApiPage toPage(JsonObject body, int requestedAreaCode) {
        int total = (body != null && body.has("totalCount")) ? body.get("totalCount").getAsInt() : 0;
        List<Attraction> list = new ArrayList<>();
        for (JsonObject item : extractItems(body)) {
            list.add(toAttraction(item, requestedAreaCode));
        }
        return new ApiPage(list, total);
    }

    // body.items.item 추출 (결과가 없으면 items 가 "" 문자열로 오므로 처리 필요)
    private List<JsonObject> extractItems(JsonObject body) {
        List<JsonObject> result = new ArrayList<>();
        if (body == null) return result;
        JsonElement itemsEl = body.get("items");
        if (itemsEl == null || !itemsEl.isJsonObject()) return result;

        JsonElement itemEl = itemsEl.getAsJsonObject().get("item");
        if (itemEl == null) return result;
        if (itemEl.isJsonArray()) {
            for (JsonElement e : itemEl.getAsJsonArray()) {
                if (e.isJsonObject()) result.add(e.getAsJsonObject());
            }
        } else if (itemEl.isJsonObject()) {   // 결과가 1건이면 배열이 아닌 객체로 오는 경우 대비
            result.add(itemEl.getAsJsonObject());
        }
        return result;
    }

    // 5. JSON item -> Attraction 객체 변환
    private Attraction toAttraction(JsonObject item, int requestedAreaCode) {
        Attraction a = new Attraction();
        a.setContentId(str(item, "contentid"));
        a.setContentTypeId(toInt(str(item, "contenttypeid")));
        a.setTitle(str(item, "title"));
        a.setAddr1(str(item, "addr1"));
        a.setAddr2(str(item, "addr2"));
        int area = toInt(str(item, "areacode"));
        a.setAreaCode(area > 0 ? area : requestedAreaCode);
        a.setSigunguCode(toInt(str(item, "sigungucode")));
        a.setCat1(str(item, "cat1"));
        a.setCat2(str(item, "cat2"));
        a.setCat3(str(item, "cat3"));
        a.setFirstImage(str(item, "firstimage"));
        a.setFirstImage2(str(item, "firstimage2"));
        a.setMapx(toDouble(str(item, "mapx")));
        a.setMapy(toDouble(str(item, "mapy")));
        a.setTel(str(item, "tel"));
        a.setModifiedTime(str(item, "modifiedtime"));
        return a;
    }

    // ---------- 작은 도우미 메소드 ----------
    private static String str(JsonObject obj, String key) {
        if (obj == null) return "";
        JsonElement e = obj.get(key);
        return (e == null || e.isJsonNull()) ? "" : e.getAsString().trim();
    }

    private static int toInt(String s) {
        try { return s.isEmpty() ? 0 : Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
    }

    private static String safeArrange(String arrange) {
        return arrange != null && CodeUtil.ARRANGES.containsKey(arrange) ? arrange : "C";
    }

    private static LocalDate toDate(String yyyymmdd) {
        try {
            return yyyymmdd.length() == 8 ? LocalDate.parse(yyyymmdd, DateTimeFormatter.BASIC_ISO_DATE) : null;
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static double toDouble(String s) {
        try { return s.isEmpty() ? 0 : Double.parseDouble(s); } catch (NumberFormatException e) { return 0; }
    }

    // 개요에 섞여 있는 <br> 등 HTML 태그 정리
    private static String cleanHtml(String html) {
        if (html == null) return "";
        return html.replaceAll("(?i)<br\\s*/?>", "\n")
                   .replaceAll("<[^>]+>", "")
                   .replace("&nbsp;", " ")
                   .replace("&amp;", "&")
                   .replace("&lt;", "<")
                   .replace("&gt;", ">")
                   .trim();
    }

    // 홈페이지 필드는 <a href="http://...">...</a> 형태로 오므로 URL만 추출
    private static String extractUrl(String html) {
        if (html == null || html.isEmpty()) return "";
        Matcher m = Pattern.compile("href=[\"']([^\"']+)[\"']").matcher(html);
        if (m.find()) return m.group(1);
        Matcher m2 = Pattern.compile("(https?://[^\\s\"'<>]+)").matcher(html);
        return m2.find() ? m2.group(1) : "";
    }

    private static String extractXmlMessage(String xml) {
        Matcher m = Pattern.compile("<returnAuthMsg>(.*?)</returnAuthMsg>").matcher(xml);
        if (m.find()) return m.group(1) + " (서비스키를 확인하세요)";
        return abbreviate(xml);
    }

    private static String abbreviate(String s) {
        return s.length() > 200 ? s.substring(0, 200) + "..." : s;
    }
}
