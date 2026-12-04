# 여행노트 (TourPlanner)

한국관광공사 TourAPI 4.0을 활용한 **국내 여행 정보 및 일정 관리 서비스**
(Maven · JSP/Servlet · JSTL · JDBC · MySQL · Bootstrap 5 · Tomcat 11)

## 1. 실행 준비

### ① API 키 발급
1. [공공데이터포털](https://www.data.go.kr) 로그인 → **"한국관광공사_국문 관광정보 서비스_GW"** 검색 → 활용신청 (자동승인)
2. 마이페이지 > 개발계정에서 **일반 인증키(Decoding)** 복사

### ② 비밀 값 설정 (API 키, DB 비밀번호)
`src/main/resources/config-local.properties.example` 을 복사해 **`config-local.properties`** 로 이름을 바꾼 뒤 값을 채웁니다.

```properties
tour.api.key=발급받은_일반_인증키(Decoding)
db.password=내_MySQL_비밀번호
```

> `config-local.properties` 는 `.gitignore` 에 들어 있어 **GitHub에 올라가지 않습니다.**
> 공통 설정은 `config.properties` 에 있고, 같은 항목은 `config-local.properties` 값이 우선합니다.

### ③ DB 생성
MySQL Workbench에서 **`db/tourplanner_full.sql`** 하나만 실행하면 됩니다.
- `tourplanner` DB와 테이블 6개 생성 (기본 관리자 계정 포함)
- 미리 수집해 둔 관광지 · 음식점 · 축제 데이터와 시군구 코드까지 들어가서 **바로 검색 · 일정 만들기 가능**
- 빈 DB로 시작하려면 대신 `db/schema.sql`만 실행한 뒤 관리자 메뉴의 데이터 수집을 이용하세요.

### ④ Eclipse에서 열기
1. File > Import > Maven > **Existing Maven Projects** → 프로젝트 폴더 선택
2. 프로젝트 우클릭 > Maven > Update Project
3. 프로젝트 우클릭 > Run As > Run on Server (Tomcat 11)
4. 브라우저: http://localhost:8080/TourPlanner/

### ⑤ 처음 사용 순서
**관리자 계정(admin / admin1234)으로 로그인** → **데이터 수집** 메뉴에서 지역/유형 선택 후 수집 → 일반 회원으로 가입해 관광지 검색/즐겨찾기/일정 만들기

> 관리자 메뉴(데이터 수집 · 데이터 관리)는 `member.role = 'ADMIN'`인 회원에게만 보이고, 일반 회원이 `/admin/*` 주소로 직접 접근하면 `LoginFilter`가 막습니다.
> 기본 관리자 비밀번호(`admin1234`)는 시연용입니다. 실제로 운영한다면 바꿔야 합니다.
> 예전 schema.sql로 만든 DB라면 `db/add_admin_role.sql`, `db/upgrade_v2.sql`을 차례로 한 번 실행하세요.

## 2. 구조 (MVC)

```
com.tour
├─ api         TourApiService  : HttpClient로 TourAPI 호출, Gson JsonParser로 JSON → Attraction 변환
├─ controller  @WebServlet 컨트롤러 (요청 처리 → DAO 호출 → JSP로 forward)
├─ dao         JDBC + PreparedStatement 로 MySQL 접근
├─ dto         데이터 객체 (Attraction, Schedule, ScheduleItem, Member, DayPlan, CountStat)
├─ filter      EncodingFilter(UTF-8), LoginFilter(로그인 · 관리자 권한 검사)
└─ util        Config, DBUtil, PasswordUtil(SHA-256), CodeUtil(코드표), GeoUtil(거리 계산), ApiQuota(API 호출 상한), WebUtil
webapp/WEB-INF/views   JSP 화면 (JSTL + Bootstrap), 직접 URL 접근 불가
```

| URL | 기능 |
|---|---|
| `/home` | 메인: 지역 바로가기, 인기 관광지 |
| `/attraction/list` | 키워드 검색 · 지역/시군구/유형/분류 필터 · 정렬(정확도/최신/이름/인기) · 페이징 · 결과가 적으면 TourAPI에서 보충 |
| `/attraction/detail?id=` | 상세: 소개글·이용 안내(API 1회 조회 후 DB 캐시), 주변 5km 관광지·맛집, 즐겨찾기, 일정에 추가 |
| `/schedule/list`, `/schedule/detail?id=` | 일정 CRUD · 수정, 날짜별 방문지와 이동 거리, 방문지 날짜·메모 수정, 가까운 순 추천, 기간 내 축제 |
| `/favorite/list` | 내 즐겨찾기 (지역 필터) |
| `/stats` | 지역별/유형별 분포, 지역별 사진 보유율, 즐겨찾기 TOP 10 |
| `/admin/collect` | (관리자) TourAPI 수집 → DB 저장(UPSERT) |
| `/admin/attractions` | (관리자) 데이터 관리: 조건 검색 후 골라서 삭제 |

## 3. 사용 API (KorService2)
- `areaBasedList2` 지역기반 관광정보 조회
- `searchKeyword2` 키워드 검색 조회
- `detailCommon2` 공통정보(개요, 홈페이지) 조회
- `detailIntro2` 소개정보(이용시간, 쉬는 날, 주차 등) 조회
- `searchFestival2` 행사정보 조회
- `areaCode2` 지역(시군구) 코드 조회
