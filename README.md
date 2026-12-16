# HonJob (혼잡) - Backend

위치 기반 출퇴근 시간 검색 및 AI 맞춤 취업 추천 서비스

## 프로젝트 소개

HonJob은 사용자의 거주 지역, 희망 직무, 보유 자격증 및 출퇴근 가능 시간을 고려하여 현실적인 취업 정보를 제공하는 개인 풀스택 프로젝트입니다.

기존 채용 서비스의 지역 및 직무 중심 검색에서 나아가 실제 대중교통 이동시간과 사용자 정보를 활용한 맞춤형 채용공고 추천을 제공하는 것을 목표로 합니다.

- 개발 인원: 1인
- 개발 형태: 개인 풀스택 프로젝트
- 프론트엔드: [honjob-frontend](https://github.com/HanYooJa/honjob-frontend)
- 서비스 배포: 준비 중

## 주요 기능

| 구분        | 주요 기능                            |
|-----------|----------------------------------|
| 회원 관리     | 회원가입, 로그인, 회원정보 수정, 회원탈퇴         |
| 인증        | JWT 인증, Google·카카오·네이버 소셜 로그인    |
| 비밀번호 관리   | 이메일 인증 기반 비밀번호 재설정               |
| 채용공고      | 키워드 및 조건별 검색, 상세 조회, 즐겨찾기        |
| 출퇴근 시간 검색 | 주소 좌표 변환 및 대중교통 이동시간 기반 필터링      |
| AI 맞춤 추천  | 희망 직무, 자격증, 이력서, 검색 기록 등을 활용한 추천 |
| AI 채팅     | 자연어 기반 채용공고 및 청년정책 검색, 일반 질의응답   |
| 청년정책      | 지역 및 조건별 정책 검색, 상세 조회            |
| 마이페이지     | 회원정보, 이력서, 자격증, 즐겨찾기 관리          |

## 기술 스택

| 구분             | 기술                                          |
|----------------|---------------------------------------------|
| Language       | Java 21 LTS                                 |
| Framework      | Spring Boot 4.1.1                           |
| Web            | Spring MVC, REST API                        |
| Security       | Spring Security, JWT, BCrypt                |
| Authentication | Google ID Token, OAuth 2.0, JJWT 0.12.6     |
| ORM            | Spring Data JPA, Hibernate                  |
| Database       | MySQL 8.4                                   |
| Build          | Maven 3.9.16, Maven Wrapper                 |
| Test           | JUnit 6.0.3, Mockito, Spring Boot Test      |
| External API   | Gemini API, Naver Maps API, ODsay API       |
| Mail           | Spring Boot Mail, SMTP                      |
| Tools          | IntelliJ IDEA, MySQL Workbench, Git, GitHub |

## 시스템 아키텍처

```mermaid
flowchart TD
    U[사용자 브라우저] --> F[React / TypeScript]
    F <-->|REST API / JSON / JWT| B[Spring Boot]
    B --> C[Controller]
    C --> S[Service]
    S --> R[Repository]
    R --> DB[(MySQL)]
    S --> AI[Gemini API]
    S --> MAP[Naver Maps API]
    S --> TRANSIT[ODsay API]
    S --> AUTH[Google / Kakao / Naver]
    S --> MAIL[SMTP Mail]
```

프론트엔드와 백엔드를 독립적인 프로젝트로 구성하고 REST API를 통해 통신하도록 설계하였습니다.

백엔드는 Controller, Service, Repository 계층을 분리하여 요청 처리, 비즈니스 로직 및 데이터 접근의 책임을 구분하였습니다.

## 주요 패키지 구조

```text
src/
├── main/
│   ├── java/com/honjob/
│   │   ├── config/       # 애플리케이션 및 보안 설정
│   │   ├── controller/   # REST API 요청 처리
│   │   ├── dto/          # 요청 및 응답 데이터
│   │   ├── entity/       # JPA 엔티티
│   │   ├── exception/    # 공통 예외 처리
│   │   ├── jwt/          # JWT 생성 및 인증 처리
│   │   ├── repository/   # 데이터 접근
│   │   ├── response/     # 공통 응답 구조
│   │   ├── service/      # 비즈니스 로직
│   │   └── util/         # 공통 유틸리티
│   └── resources/
│       ├── application.properties
│       ├── application-dev.properties
│       └── application-prod.properties
└── test/
    ├── java/com/honjob/
    └── resources/
        └── application-test.properties
```

## 주요 데이터베이스 테이블

| 테이블                   | 설명              |
|-----------------------|-----------------|
| users                 | 회원정보 및 사용자 설정   |
| jobs                  | 채용공고 정보         |
| favorites             | 관심 채용공고         |
| search_history        | 사용자 검색 기록       |
| certificates          | 사용자 보유 자격증      |
| policies              | 청년정책 정보         |
| resumes               | 사용자 이력서         |
| password_reset_tokens | 비밀번호 재설정 토큰     |
| social_accounts       | 소셜 로그인 계정 연동 정보 |

## 주요 API

| 기능        | API                                             |
|-----------|-------------------------------------------------|
| 회원가입      | POST /users                                     |
| 이메일 중복 확인 | /users/check-email                              |
| 로그인       | POST /login                                     |
| 회원정보 관리   | /users/me                                       |
| 비밀번호 재설정  | /users/password/**                              |
| 채용공고 목록   | GET /jobs                                       |
| 채용공고 상세   | GET /jobs/{id}                                  |
| 즐겨찾기      | /favorites                                      |
| 검색 기록     | /search-history                                 |
| 자격증 관리    | /certificates                                   |
| 청년정책      | /policies                                       |
| 이력서 관리    | /resumes/me                                     |
| AI 채팅     | POST /ai/chat                                   |
| AI 맞춤 추천  | /recommendations                                |
| 소셜 인증     | /auth/google/**, /auth/kakao/**, /auth/naver/** |

## 핵심 구현 및 기술적 문제 해결

### 1. 위치 기반 출퇴근 시간 검색

단순 지역 검색만으로는 사용자가 실제로 통근할 수 있는 채용공고인지 판단하기 어렵다는 문제를 해결하고자 하였습니다.

- Naver Maps Geocoding API를 활용한 출발지 주소의 좌표 변환
- ODsay API를 활용한 대중교통 이동시간 조회
- 복수 이동 경로 중 유효한 최단 이동시간 선택
- 사용자 희망 출퇴근 시간에 따른 채용공고 필터링
- 일일 외부 API 호출 한도 관리
- 경로가 없는 경우와 외부 API 장애의 구분 처리

### 2. AI 기반 자연어 검색 및 맞춤 추천

Gemini API를 활용하여 사용자의 자연어 요청을 분석하고 서비스 내 채용공고 및 청년정책 검색과 연결하였습니다.

- 채용공고 검색, 청년정책 검색, 일반 질의응답 의도 분류
- 자연어 요청에서 검색 조건 추출
- 이력서 및 사용자 정보 기반 맞춤 추천
- 유효기간이 만료된 자격증 및 중복 정보 제외
- 희망 근무 지역과 거주 지역, 희망 출퇴근 시간과 실제 이동시간 구분
- AI 응답 형식 검증 및 비정상 응답 예외 처리

### 3. JWT 인증 및 데이터 접근 제어

- Spring Security 기반 인증 및 접근 권한 설정
- JWT 기반 무상태 인증 구조
- BCrypt를 활용한 비밀번호 단방향 해시 처리
- 인증된 사용자 ID를 기준으로 개인 데이터 접근
- 즐겨찾기, 검색 기록, 자격증 등 사용자 데이터의 소유권 검증

### 4. 안전한 비밀번호 재설정

비밀번호 재설정 토큰의 노출 및 중복 사용 위험을 줄이기 위해 다음과 같이 구현하였습니다.

- SecureRandom 기반 무작위 토큰 생성
- SHA-256 해시값만 데이터베이스에 저장
- 30분 유효기간 및 일회성 사용 제한
- 재발급 시 기존 토큰 무효화
- 비관적 쓰기 잠금을 활용한 동시 요청 및 토큰 중복 사용 방지
- 회원가입과 동일한 비밀번호 유효성 검증 정책 적용

### 5. 소셜 로그인 공통 처리 구조

Google, 카카오, 네이버의 인증 방식 차이를 고려하면서 회원 관리 로직의 중복을 줄이도록 설계하였습니다.

- 제공자별 인증 처리 서비스 분리
- Google ID Token의 서명, 발급자, 대상 및 주요 인증 정보 검증
- Google nonce 및 카카오·네이버 state 검증
- 공통 소셜 회원 조회 및 신규 회원가입 처리
- 제한된 유효기간을 가진 소셜 회원가입 토큰 사용
- 기존 회원과의 이메일 중복 검증

### 6. 외부 API 안정성 및 예외 처리

외부 서비스 장애가 정상적인 검색 결과 없음이나 잘못된 사용자 입력으로 처리되지 않도록 개선하였습니다.

- 외부 API 연결 및 응답 시간 제한 설정
- HTTP 오류, 통신 실패, 비정상 응답 형식 구분
- AI 및 위치·교통 API 응답 데이터 검증
- 소셜 인증 서비스 오류 처리
- 공통 오류 코드 및 사용자 안내 메시지 제공

## 자동화 테스트

JUnit 및 Mockito를 활용하여 주요 비즈니스 로직과 예외 상황을 검증하였습니다.

| 항목        |   결과 |
|-----------|-----:|
| 테스트 결과 파일 |  35개 |
| 전체 테스트    | 298개 |
| 통과        | 289개 |
| 실패        |   0개 |
| 오류        |   0개 |
| 건너뜀       |   9개 |

2026년 12월 16일 로컬 Surefire 테스트 결과 기준입니다.

### 주요 검증 항목

- 회원가입 및 로그인 유효성 검증
- JWT 인증 및 사용자 접근 권한
- 비밀번호 재설정 토큰 유효성 및 중복 사용 방지
- 소셜 로그인 및 인증 오류 처리
- 사용자 정보 및 이력서 관리
- 출퇴근 시간 기반 채용공고 필터링
- 외부 API 호출 한도 관리
- AI, 좌표 및 대중교통 응답 파싱
- 잘못된 입력 및 비정상 응답 예외 처리

실제 외부 API를 호출하는 일부 테스트는 일반 자동화 테스트와 분리하여 관리합니다.

## 환경변수 설정

민감정보는 소스코드에 직접 작성하지 않고 환경변수를 통해 관리합니다.

| 환경변수                     | 용도                       |
|--------------------------|--------------------------|
| DB_PASSWORD              | 데이터베이스 비밀번호              |
| DB_URL                   | 운영 데이터베이스 연결 주소          |
| DB_USERNAME              | 운영 데이터베이스 사용자            |
| JWT_SECRET               | JWT 서명 키                 |
| GEMINI_API_KEY           | Gemini API 인증 키          |
| NAVER_MAPS_CLIENT_ID     | Naver Maps API Client ID |
| NAVER_MAPS_CLIENT_SECRET | Naver Maps API 인증 정보     |
| ODSAY_API_KEY            | ODsay API 인증 키           |
| ODSAY_DAILY_CALL_LIMIT   | 일일 대중교통 API 호출 한도        |
| MAIL_USERNAME            | SMTP 이메일 계정              |
| MAIL_PASSWORD            | SMTP 인증 정보               |
| GOOGLE_CLIENT_ID         | Google 소셜 로그인 Client ID  |
| KAKAO_CLIENT_ID          | 카카오 소셜 로그인 Client ID     |
| KAKAO_CLIENT_SECRET      | 카카오 소셜 로그인 인증 정보         |
| NAVER_CLIENT_ID          | 네이버 소셜 로그인 Client ID     |
| NAVER_CLIENT_SECRET      | 네이버 소셜 로그인 인증 정보         |
| NAVER_REDIRECT_URI       | 네이버 소셜 로그인 콜백 주소         |
| FRONTEND_URL             | 운영 프론트엔드 주소              |
| TEST_DB_PASSWORD         | 테스트 데이터베이스 비밀번호          |

실제 API 키, 비밀번호 및 JWT 서명 키는 저장소에 포함하지 않습니다.

## 실행 방법

### 사전 준비

- Java 21
- MySQL 8.4
- Git
- 외부 API 및 소셜 로그인 인증 정보

### 1. 저장소 복제

```bash
git clone https://github.com/HanYooJa/honjob-backend.git
cd honjob-backend
```

### 2. 데이터베이스 및 환경변수 설정

MySQL 데이터베이스를 준비하고 개발 환경 설정 파일인 `application-dev.properties`에 맞춰 데이터베이스 연결 환경을 구성합니다.

필요한 환경변수를 설정한 후 애플리케이션을 실행합니다.

### 3. 백엔드 실행

Windows PowerShell:

```powershell
.\mvnw.cmd "-Dspring-boot.run.profiles=dev" spring-boot:run
```

기본 개발 서버 주소: `http://localhost:8080`

### 4. 자동화 테스트 실행

테스트용 MySQL 데이터베이스 및 사용자 계정을 준비하고 `TEST_DB_PASSWORD` 환경변수를 설정합니다.

```powershell
.\mvnw.cmd "-Dspring.profiles.active=test" test
```

실제 외부 API 호출 테스트는 필요한 인증 정보를 설정한 후 별도로 활성화할 수 있습니다.

```powershell
.\mvnw.cmd "-Dspring.profiles.active=test" "-Dexternal.api.test=true" test
```

외부 API 호출 시 서비스별 사용량 제한에 유의해야 합니다.

## 환경별 설정 관리

- `dev`: 로컬 개발 환경
- `test`: 자동화 테스트 환경
- `prod`: 운영 배포 환경

환경별 설정을 분리하여 개발 및 테스트 환경의 설정이 운영 환경에 영향을 주지 않도록 구성하였습니다.

## 관련 저장소

- [HonJob Backend](https://github.com/HanYooJa/honjob-backend)
- [HonJob Frontend](https://github.com/HanYooJa/honjob-frontend)
