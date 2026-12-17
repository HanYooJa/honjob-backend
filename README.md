# HonJob (혼잡) - Backend

위치 기반 출퇴근 시간 검색 및 맞춤형 취업 추천 서비스

## 프로젝트 소개

HonJob은 사용자의 거주 지역, 희망 직무, 보유 자격증 및 출퇴근 가능 시간을 고려하여 현실적인 취업 정보를 제공하는 개인 풀스택 프로젝트입니다.

기존 채용 서비스의 지역 및 직무 중심 검색에서 나아가 실제 대중교통 이동시간과 사용자 정보를 활용한 맞춤형 채용공고 추천을 제공합니다.

- 개발 인원: 1인
- 개발 형태: 개인 풀스택 프로젝트
- 서비스 배포: 완료
- 운영 사이트: [HonJob 바로가기](https://honjob-frontend.onrender.com)
- 프론트엔드: [honjob-frontend](https://github.com/HanYooJa/honjob-frontend)

## 주요 기능

| 구분        | 주요 기능                                  |
|-----------|----------------------------------------|
| 회원 관리     | 회원가입, 로그인, 회원정보 수정, 회원탈퇴               |
| 인증        | JWT 인증, Google·카카오·네이버 소셜 로그인          |
| 비밀번호 관리   | 이메일 인증 기반 비밀번호 재설정                     |
| 채용공고      | 키워드 및 조건별 검색, 상세 조회, 즐겨찾기              |
| 출퇴근 시간 검색 | 주소 좌표 변환 및 대중교통 이동시간 기반 필터링            |
| 맞춤 추천     | 희망 직무, 자격증, 이력서, 검색 기록 등을 활용한 점수 기반 추천 |
| AI 채팅     | 규칙 기반 자연어 검색 및 후속 질문의 검색 조건 유지         |
| 청년정책      | 지역, 나이 및 신청 유형별 정책 검색, 상세 조회           |
| 마이페이지     | 회원정보, 이력서, 자격증, 즐겨찾기 및 이용 기록 관리        |

## 기술 스택

| 구분             | 기술                                          |
|----------------|---------------------------------------------|
| Language       | Java 21 LTS                                 |
| Framework      | Spring Boot 4.1.1                           |
| Web            | Spring MVC, REST API                        |
| Security       | Spring Security, JWT, BCrypt                |
| Authentication | Google ID Token, OAuth 2.0, JJWT 0.12.6     |
| ORM            | Spring Data JPA, Hibernate                  |
| Database       | MySQL 8.4 (개발·테스트), TiDB Cloud (운영)         |
| Build          | Maven, Maven Wrapper                        |
| Test           | JUnit, Mockito, Spring Boot Test            |
| External API   | Naver Maps API, ODsay API                   |
| Mail           | Spring Boot Mail, SMTP (개발), Gmail API (운영) |
| Deployment     | Docker, Render, TiDB Cloud                  |
| Tools          | IntelliJ IDEA, MySQL Workbench, Git, GitHub |

## 시스템 아키텍처

### 운영 환경

```mermaid
flowchart TD
    U[사용자 브라우저] --> F[React / TypeScript]
    subgraph Render
        F
        B[Spring Boot]
        B --> C[Controller]
        C --> S[Service]
        S --> R[Repository]
    end
    F <-->|REST API / JSON / JWT| B
    R --> DB[(TiDB Cloud)]
    S --> MAP[Naver Maps API]
    S --> AUTH[Google / Kakao / Naver]
    S --> MAIL[Gmail API]
    F --> TRANSIT[ODsay Web API]
```

프론트엔드와 백엔드를 독립적인 프로젝트로 구성하고 REST API를 통해 통신하도록 설계하였습니다.

백엔드는 Controller, Service, Repository 계층을 분리하여 요청 처리, 비즈니스 로직 및 데이터 접근의 책임을 구분하였습니다.

운영 환경에서는 백엔드가 검색 조건에 맞는 채용공고와 출발지 좌표를 제공하고, 프론트엔드가 ODsay Web API를 호출하여 실제 이동시간을 계산하고 결과를 선별합니다.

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

| 기능                 | API                                             |
|--------------------|-------------------------------------------------|
| 회원가입               | POST /users                                     |
| 이메일 중복 확인          | /users/check-email                              |
| 로그인                | POST /login                                     |
| 회원정보 관리            | /users/me                                       |
| 비밀번호 재설정           | /users/password/**                              |
| 채용공고 목록            | GET /jobs                                       |
| 채용공고 상세            | GET /jobs/{id}                                  |
| 출퇴근 시간 계산용 채용공고 조회 | GET /jobs/commute-candidates                    |
| 즐겨찾기               | /favorites                                      |
| 검색 기록              | /search-history                                 |
| 자격증 관리             | /certificates                                   |
| 청년정책               | /policies                                       |
| 이력서 관리             | /resumes/me                                     |
| AI 채팅              | POST /ai/chat                                   |
| 맞춤 추천              | /recommendations                                |
| 맞춤 추천 후보 조회        | GET /recommendations/commute-candidates         |
| 소셜 인증              | /auth/google/**, /auth/kakao/**, /auth/naver/** |

## 핵심 구현

### 1. 위치 기반 출퇴근 시간 검색

단순 지역 검색만으로는 사용자가 실제로 통근할 수 있는 채용공고인지 판단하기 어렵다는 문제를 해결하고자 하였습니다.

- Naver Maps Geocoding API를 활용한 출발지 주소의 좌표 변환
- 사용자 인증 및 검색 조건을 기반으로 출퇴근 시간 계산 대상 조회
- ODsay API를 활용한 대중교통 이동시간 조회
- 복수 이동 경로 중 유효한 최단 이동시간 선택
- 사용자 희망 출퇴근 시간에 따른 채용공고 필터링
- 동일 좌표에 대한 중복 API 호출 방지
- 경로가 없는 경우와 외부 API 장애의 구분 처리

### 2. 자연어 검색 및 맞춤 추천

사용자의 자연어 요청을 분석하고 회원정보를 활용하여 서비스 내 채용공고 및 청년정책을 검색하고 추천하도록 구현하였습니다.

- Java 기반 규칙을 활용한 질문 유형 분류 및 검색 조건 추출
- 후속 질문에서 기존 검색 조건 유지 및 변경 조건 반영
- 희망 직무, 자격증, 이력서, 검색 기록 및 즐겨찾기 기반 추천 점수 계산
- 이력서에 등록된 희망 직무 우선 적용
- 유효기간이 만료된 등록 자격증 및 중복 정보 제외
- 추천 점수에 따른 채용공고 정렬
- 희망 출퇴근 시간 조건을 충족하는 추천 결과 선별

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

- 백엔드 외부 API 연결 및 응답 시간 제한 설정
- HTTP 오류, 통신 실패, 비정상 응답 형식 구분
- 좌표 및 대중교통 API 응답 데이터 검증
- 소셜 인증 서비스 오류 처리
- 공통 오류 코드 및 사용자 안내 메시지 제공

## 기술적 문제 해결 및 트러블슈팅

### 1. TiDB의 비관적 잠금 SQL 호환성 문제

**문제**

운영 환경에서 비밀번호 재설정 요청 시 Hibernate가 생성한 테이블 별칭 기반 FOR UPDATE SQL이 TiDB에서 정상적으로 실행되지 않는 문제가 발생하였습니다.

**해결**

- 오류 로그를 통해 Hibernate가 생성한 잠금 SQL 확인
- 기존 JPQL 기반 잠금 조회를 Native Query 기반 SELECT FOR UPDATE 방식으로 변경
- 사용자 및 비밀번호 재설정 토큰에 대한 잠금 순서 유지

**결과**

기존 비밀번호 재설정의 동시성 제어 구조를 유지하면서 운영 환경에서 이메일 발송, 비밀번호 변경 및 토큰 재사용 차단이 정상적으로 작동하는 것을 확인하였습니다.

### 2. 무료 운영 환경의 SMTP 이메일 발송 제한

**문제**

Render 무료 운영 환경의 SMTP 연결 제한으로 인해 기존 이메일 발송 방식을 그대로 사용할 수 없었습니다.

**해결**

- OAuth 2.0 기반 Gmail API 이메일 발송 서비스 구현
- Refresh Token을 활용한 Access Token 갱신
- HTTPS 기반 이메일 발송 구조 적용
- 개발 환경에서는 SMTP, 운영 환경에서는 Gmail API를 사용하도록 분리

**결과**

별도의 유료 이메일 발송 서비스 없이 운영 환경에서 비밀번호 재설정 이메일을 정상적으로 발송할 수 있도록 개선하였습니다.

### 3. ODsay 서버 인증 및 운영 환경 네트워크 제약

**문제**

로컬 환경에서는 정상적으로 작동하던 ODsay API가 운영 환경에서 인증 오류를 반환하였습니다. 서버 IP 등록 방식과 Render의 외부 통신 IP 구조 사이의 제약을 확인하였습니다.

**해결**

- 외부 API 오류 코드 로깅을 통한 문제 진단
- 허용 도메인 기반 ODsay Web Key 발급 및 브라우저 호출 검증
- 인증된 사용자에게 출퇴근 시간 계산용 후보를 제공하는 백엔드 API 구현
- 프론트엔드에서 실제 이동시간 계산 및 결과 필터링
- 일반 검색, 맞춤 추천, AI 채팅의 출퇴근 시간 처리 구조 변경
- 운영 환경의 기존 백엔드 ODsay 호출 차단
- 개인정보처리방침에 변경된 데이터 전달 방식 반영

**결과**

고정 IP를 위한 별도의 유료 인프라를 도입하지 않고 운영 환경에서 세 가지 출퇴근 시간 관련 기능의 정상 동작을 확인하였습니다.

### 4. 생성형 AI API의 개인정보 처리 정책 대응

**문제**

기존 Gemini API 기반 자연어 검색 및 맞춤 추천 구조에서 무료 API의 데이터 처리 정책을 고려할 필요가 있었습니다.

**해결**

- 운영 환경의 Gemini API 호출 비활성화
- 자연어 검색 조건 분석을 Java 기반 규칙 처리 방식으로 전환
- 사용자 정보 기반 맞춤 추천을 점수 계산 방식으로 재설계
- 후속 질문의 검색 조건 유지 로직 구현
- 관련 자동화 테스트 및 개인정보처리방침 수정

**결과**

사용자의 질문, 이력서 및 회원정보를 Gemini API에 전송하지 않으면서 기존 채용공고 검색, 청년정책 검색 및 맞춤 추천 기능을 유지하였습니다.

현재 서비스는 생성형 AI 기반 답변 대신 규칙 기반 검색 및 추천 방식을 사용합니다.

## 자동화 테스트

JUnit 및 Mockito를 활용하여 주요 비즈니스 로직과 예외 상황을 검증하였습니다.

| 항목        |   결과 |
|-----------|-----:|
| 테스트 결과 파일 |  32개 |
| 전체 테스트    | 283개 |
| 통과        | 279개 |
| 실패        |   0개 |
| 오류        |   0개 |
| 건너뜀       |   4개 |

2026년 12월 17일 로컬 Surefire 테스트 결과 파일 집계 기준입니다.

### 주요 검증 항목

- 회원가입 및 로그인 유효성 검증
- JWT 인증 및 사용자 접근 권한
- 비밀번호 재설정 토큰 유효성 및 중복 사용 방지
- 소셜 로그인 및 인증 오류 처리
- 사용자 정보 및 이력서 관리
- 출퇴근 시간 기반 채용공고 필터링
- 자연어 검색 조건 분석 및 후속 질문 처리
- 사용자 정보 기반 추천 점수 계산
- 외부 API 호출 한도 및 응답 파싱
- 잘못된 입력 및 비정상 응답 예외 처리

실제 외부 API를 호출하는 일부 테스트는 일반 자동화 테스트와 분리하여 관리합니다.

### 운영 환경 검증

배포 이후 회원가입, 로그인, 소셜 인증, 비밀번호 재설정, 채용공고 검색, 출퇴근 시간 조회, 맞춤 추천, AI 채팅, 청년정책, 회원정보 관리 및 회원탈퇴 등 주요 기능을 수동으로 검증하였습니다.

## 환경변수 설정

서버용 인증 정보는 소스코드에 직접 작성하지 않고 환경변수를 통해 관리합니다.

| 환경변수                     | 용도                        |
|--------------------------|---------------------------|
| DB_PASSWORD              | 데이터베이스 비밀번호               |
| DB_URL                   | 운영 데이터베이스 연결 주소           |
| DB_USERNAME              | 운영 데이터베이스 사용자             |
| JWT_SECRET               | JWT 서명 키                  |
| NAVER_MAPS_CLIENT_ID     | Naver Maps API Client ID  |
| NAVER_MAPS_CLIENT_SECRET | Naver Maps API 인증 정보      |
| ODSAY_API_KEY            | 개발 환경의 ODsay Server Key   |
| ODSAY_DAILY_CALL_LIMIT   | 백엔드 일일 대중교통 API 호출 한도     |
| MAIL_USERNAME            | 개발 환경 SMTP 이메일 계정         |
| MAIL_PASSWORD            | 개발 환경 SMTP 인증 정보          |
| GMAIL_CLIENT_ID          | 운영 환경 Gmail API Client ID |
| GMAIL_CLIENT_SECRET      | Gmail API 인증 정보           |
| GMAIL_REFRESH_TOKEN      | Gmail API 토큰 갱신 정보        |
| GMAIL_SENDER_EMAIL       | 운영 환경 발송용 이메일             |
| GOOGLE_CLIENT_ID         | Google 소셜 로그인 Client ID   |
| KAKAO_CLIENT_ID          | 카카오 소셜 로그인 Client ID      |
| KAKAO_CLIENT_SECRET      | 카카오 소셜 로그인 인증 정보          |
| NAVER_CLIENT_ID          | 네이버 소셜 로그인 Client ID      |
| NAVER_CLIENT_SECRET      | 네이버 소셜 로그인 인증 정보          |
| NAVER_REDIRECT_URI       | 네이버 소셜 로그인 콜백 주소          |
| FRONTEND_URL             | 프론트엔드 주소                  |
| TEST_DB_PASSWORD         | 테스트 데이터베이스 비밀번호           |
| GEMINI_API_KEY           | 기존 Gemini API 연동 설정       |
| GEMINI_API_DISABLED      | Gemini API 호출 비활성화 설정     |

운영 환경에서는 GEMINI_API_DISABLED를 true로 설정합니다.

프론트엔드의 ODsay Web Key는 별도의 환경변수와 허용 도메인 설정으로 관리합니다.

실제 서버용 API 키, 비밀번호 및 JWT 서명 키는 저장소에 포함하지 않습니다.

## 실행 방법

### 사전 준비

- Java 21
- MySQL 8.4
- Git
- 필요한 외부 API 및 소셜 로그인 인증 정보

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

| 환경   | 용도      | 데이터베이스       | 이메일       |
|------|---------|--------------|-----------|
| dev  | 로컬 개발   | MySQL        | SMTP      |
| test | 자동화 테스트 | 테스트 전용 MySQL | 테스트 설정    |
| prod | 운영 배포   | TiDB Cloud   | Gmail API |

환경별 설정과 테스트 데이터베이스를 분리하여 개발 및 테스트 환경의 설정이 운영 환경에 영향을 주지 않도록 구성하였습니다.

## 서비스 운영 및 제한사항

- Render 및 TiDB Cloud의 무료 환경을 이용하여 운영합니다.
- Render 무료 백엔드 서버의 특성상 장시간 미사용 후 최초 요청 시 응답이 지연될 수 있습니다.
- ODsay API의 일일 무료 호출 한도가 적용됩니다.
- 출퇴근 시간 관련 기능은 요청당 최대 5개의 서로 다른 근무지 좌표에 대해 이동시간을 조회하도록 제한합니다.
- 좌표 정보가 없는 채용공고는 출퇴근 시간 기반 검색에서 제외됩니다.
- 브라우저의 API 호출 제한은 요청 단위이며, 전체 서비스의 일일 사용량은 외부 API 제공자의 한도에 의존합니다.
- 현재 채용공고 및 청년정책 데이터의 범위에 따라 검색 결과가 제한될 수 있습니다.
- 자연어 검색은 규칙 기반으로 동작하므로 모든 표현을 이해하거나 일반적인 생성형 AI 답변을 제공하지는 않습니다.
- 장기 운영 안정성 및 대규모 트래픽에 대한 검증은 향후 개선 과제로 남겨두었습니다.

## 관련 링크

- [HonJob 운영 사이트](https://honjob-frontend.onrender.com)
- [HonJob Backend](https://github.com/HanYooJa/honjob-backend)
- [HonJob Frontend](https://github.com/HanYooJa/honjob-frontend)
