# Team Project Design Report I — 설계자료 초안

팀원이 실제 논의·기여·실측 결과를 반영해 4~6페이지 보고서로 완성해야 하는 초안입니다.

## Project Overview & Requirements

RepoNote는 GitHub 코드·커밋과 본인 기여를 근거로 학습·면접 준비 자료를 만드는 서비스입니다. 대상은 프로젝트 경험과 구현 원리를 설명하려는 학생·개발자입니다.

최종 MVP 제안은 GitHub 로그인 → 저장소 등록 → 코드·기여 분석 확인 → 설명·기능별 메모 정리입니다. Project CRUD는 이 흐름의 관리 기능입니다. 확장 기능 후보는 분석 버전·항목별 재시도와 이미지·Markdown 내보내기입니다. 이번 변경에서 GitHub 저장소 자체 수정·삭제와 GitHub 외부 저장소의 데이터 변경은 제외했습니다.

| 기능 | 사용자 동작 | Backend 처리 | 담당자 |
|---|---|---|---|
| 등록 | 저장소 선택 | GitHub 접근 검사, JPA 저장, 분석 예약 | 직접 기입 |
| 검색 | 이름 입력 | 사용자별 Query Method | 직접 기입 |
| 조회 | 설명 편집 시작 | 소유자 조회, DTO 응답 | 직접 기입 |
| 수정 | 설명 저장 | 검증, 행 잠금, dirty checking | 직접 기입 |
| 삭제 | 삭제 확인 | 작업 검사, 종속 데이터 삭제 | 직접 기입 |
| 분석·메모 | 결과 조회·메모 기록 | 기존 분석·버전·수정 충돌 처리 | 직접 기입 |

후보 2개 비교·선정 근거·역할·일정은 실제 팀 논의를 추가하세요.

## System Architecture & User Flow

[구성도와 수정 흐름](architecture.md). React → Spring Boot → MariaDB이며 GitHub·AI는 외부 연동입니다. Controller는 HTTP, Service는 처리 순서·트랜잭션, Repository는 영속성을 담당합니다.

## Database Design

[ERD와 JPA 매핑](erd.md). User/Project와 ManyToOne 관계를 추가하고 기존 UUID·유일 제약·Flyway 이력을 유지합니다. 분석·메모·이미지까지 모두 JPA로 관리합니다. 복합키·조건부 JPQL UPDATE·행 잠금·삭제 cascade를 적용했습니다.

## REST API Design

[API·DTO·상태·Swagger 안내](api-spec.md). Project 전체 CRUD·이름 검색을 구현하고 일괄 등록은 /projects/import로 구분했습니다. GitHub 식별 정보는 유지하며 로컬 설명만 수정합니다.

## Implementation & Testing

[실제 자동 검증 결과 및 수동 확인 항목](test-results.md). 화면 캡처, 실제 MariaDB/Swagger의 예상·실제 비교는 팀원이 추가해야 합니다.

## Collaboration, AI Usage & Development Plan

[AI 활용·협업 기록](collaboration.md)에 실제 PR·Review·담당자를 입력하세요. 14주차에는 실제 DB·OAuth·파일·React 흐름을 검증하고, 15주차에는 확장 기능·배포 통합 검증과 발표를 마무리합니다. 외부 API 제한, OAuth 쿠키·프록시, 분석과 삭제의 충돌, AI 응답 오류를 예상 문제로 관리합니다.
