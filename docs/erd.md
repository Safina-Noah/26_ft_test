# 데이터베이스 설계

```mermaid
erDiagram
  USERS ||--o{ PROJECTS : owns
  USERS ||--o{ IMAGES : uploads
  PROJECTS ||--o{ ANALYSIS_JOBS : schedules
  PROJECTS ||--o{ PROJECT_ANALYSES : versions
  PROJECTS |o--o{ IMAGES : illustrates
  ANALYSIS_JOBS ||--o{ ANALYSIS_SECTIONS : contains
  PROJECT_ANALYSES ||--o{ FEATURE_WRITINGS : annotates
  IMAGES ||--|| IMAGE_CONTENTS : stores
  USERS {
    BIGINT id PK
    BIGINT github_id UK
    VARCHAR login
    VARCHAR nickname
    BOOLEAN profile_ready
    TEXT access_token "암호화된 토큰"
  }
  PROJECTS {
    VARCHAR_36 id PK
    BIGINT user_id FK
    BIGINT github_id "사용자별 UNIQUE"
    VARCHAR owner_login
    VARCHAR repo_name
    TEXT description
    VARCHAR branch_name
    VARCHAR repo_type
    TIMESTAMP created_at
  }
  ANALYSIS_JOBS {
    VARCHAR_36 id PK
    VARCHAR_36 project_id FK
    VARCHAR status
    VARCHAR active_project UK
    VARCHAR claim_token
    LONGTEXT snapshot
  }
  ANALYSIS_SECTIONS {
    VARCHAR_36 job_id PK,FK
    VARCHAR section_key PK
    VARCHAR status
    LONGTEXT payload
  }
  PROJECT_ANALYSES {
    VARCHAR_36 id PK
    VARCHAR_36 project_id FK
    VARCHAR_36 job_id UK
    LONGTEXT payload
    BOOLEAN complete
  }
  FEATURE_WRITINGS {
    VARCHAR_36 analysis_id PK,FK
    VARCHAR feature_id PK
    LONGTEXT body
    LONGTEXT note
    BIGINT revision
  }
  IMAGES {
    VARCHAR_36 id PK
    BIGINT user_id FK
    VARCHAR_36 project_id FK "프로필은 NULL"
    VARCHAR content_type
  }
  IMAGE_CONTENTS {
    VARCHAR_36 image_id PK,FK
    LONGBLOB bytes
  }
```

주요 필드만 표시했습니다. 전체 DDL은 `backend/src/main/resources/db/migration/V1__workspace.sql`, `V2__analysis_sections.sql`이 기준입니다. project_analyses.job_id는 현재 UNIQUE이며 FK는 아닙니다.

| JPA Entity | 테이블 / PK | 관계 |
|---|---|---|
| User | users / Long, IDENTITY | Project의 소유자 |
| Project | projects / String UUID | @ManyToOne(LAZY), user_id FK |

한 사용자는 여러 프로젝트를 가질 수 있고 같은 저장소도 사용자별로 등록할 수 있습니다. `(user_id, github_id)` 유일 제약으로 사용자별 중복을 막습니다. JPA 관계는 Project→User 단방향으로 충분하며 사용자 삭제 cascade는 설정하지 않았습니다.

분석·메모·이미지까지 모두 Entity·JpaRepository로 전환했습니다. 복합키는 @EmbeddedId로 매핑합니다. UserRepository는 JpaRepository이며 OAuth 원자적 upsert만 MariaDB native query, 프로필 수정은 JPQL입니다. Flyway 이력은 변경하지 않고 Hibernate로 전체 Entity 매핑을 검증합니다.

프로젝트 삭제 시 활성 분석을 먼저 확인하고 Entity의 REMOVE cascade로 분석·메모·작업·항목·이미지·본문을 정리합니다. User와 다른 프로젝트는 삭제하지 않습니다.


## 전체 Entity 매핑

| Entity | 테이블 | 주요 관계 |
|---|---|---|
| AnalysisJob | analysis_jobs | Project, 분석 항목 REMOVE cascade |
| AnalysisSectionState | analysis_sections | AnalysisJob, AnalysisSectionId 복합키 |
| ProjectAnalysis | project_analyses | Project, FeatureWriting REMOVE cascade |
| FeatureWriting | feature_writings | ProjectAnalysis, FeatureWritingId 복합키 |
| Image | images | User, 선택 Project, ImageContent REMOVE cascade |
| ImageContent | image_contents | Image, PK=image_id |

기존 AnalysisSection enum과 구분하기 위해 DB Entity 이름은 AnalysisSectionState로 정했습니다. 기존 스키마에 없는 job_id FK는 추가하지 않았습니다.
