# JPA 저장 계층

모든 애플리케이션 도메인 테이블을 Entity와 JpaRepository로 관리합니다. `backend/src/main/java`에 직접 사용하는 JdbcTemplate은 없습니다. 기존 API 응답과 워커의 Map 계약은 Repository 내부의 변환 메서드로 유지합니다.

## Entity와 관계

| Entity | 테이블 | 관계 / 키 |
|---|---|---|
| User | users | Long IDENTITY |
| Project | projects | User ManyToOne, UUID |
| AnalysisJob | analysis_jobs | Project ManyToOne, UUID |
| AnalysisSectionState | analysis_sections | AnalysisJob ManyToOne, AnalysisSectionId 복합키 |
| ProjectAnalysis | project_analyses | Project ManyToOne, UUID |
| FeatureWriting | feature_writings | ProjectAnalysis ManyToOne, FeatureWritingId 복합키 |
| Image | images | User 및 선택 Project ManyToOne, UUID |
| ImageContent | image_contents | Image OneToOne, image_id가 PK |

새 Entity의 FK는 기존 입력 형식과 호환되도록 ID 필드를 저장하고, 같은 컬럼을 읽기 전용 연관관계로 매핑했습니다. 관계 탐색·소유권 검색·삭제 cascade는 이 연관관계를 사용합니다. 기존 스키마·FK·UUID와 Flyway V1/V2는 바꾸지 않습니다.

기존 `analysis.model.AnalysisSection`은 항목의 종류를 정의한 enum입니다. DB 행 Entity는 `analysis.entity.AnalysisSectionState`로 구분했습니다.

## 작업 큐와 동시성

- 작업 선점은 `status='QUEUED'` 조건의 JPQL UPDATE이고, 변경 행 수가 1인 워커만 성공합니다.
- 진행 상태와 실패 기록은 RUNNING·claimToken 조건을 함께 검사합니다.
- 분석 결과 발행은 PESSIMISTIC_WRITE로 작업 행을 잠근 뒤 소유권을 확인합니다.
- 프로젝트의 새 분석 시작·재시도·삭제는 동일 프로젝트 행 잠금을 사용합니다.
- 임대 만료 시 실행 중인 항목과 작업 상태를 같은 트랜잭션에서 변경합니다.
- bulk UPDATE는 flushAutomatically/clearAutomatically로 관리 상태와 DB의 불일치를 방지합니다.

## 메모 수정 충돌

분석 버전을 잠근 상태에서 요청 revision과 DB revision을 비교합니다. 불일치는 기존 EDIT_CONFLICT/409입니다. FeatureWriting의 revision은 기존 API 계약을 유지하기 위해 명시적으로 증가시키며 @Version으로 바꾸지 않았습니다. 신규 메모의 첫 수정도 revision=1입니다.

## 조회 비용

- 카드의 작업 상태는 projection으로 조회하여 저장소 snapshot을 읽지 않습니다.
- 분석 버전 목록은 ID·SHA·생성 시각·완료 여부만 조회합니다.
- 이미지의 최신 ID는 scalar projection으로 조회하며 바이너리를 읽지 않습니다.
- 이미지 본문은 별도 Entity와 Repository로 요청 시 조회합니다.

## 삭제

Project의 REMOVE cascade가 분석 버전→메모, 작업→항목, 이미지→본문을 정리합니다. 활성 분석이면 409입니다. `ProjectDeletionRepository`는 제거했습니다. 프로필 이미지는 project_id가 NULL이므로 프로젝트 삭제 대상이 아닙니다. 실제 SQL 삭제 후 트랜잭션에 오류를 발생시켜 전체 롤백도 검증합니다.

## 남겨둔 인프라

Spring Session JDBC는 인증 세션의 DB 저장을 위한 프레임워크 기능입니다. 도메인의 직접 JDBC 구현과 구분하며 로그인 세션 보존을 위해 유지합니다. Flyway DDL과 OAuth의 원자적 MariaDB upsert(native @Query)도 유지합니다. 이는 JpaRepository 사용과 양립합니다.

실제 MariaDB와 OAuth·배포 환경 검증은 H2 통합 테스트와 별개입니다.
