# 시스템 구성과 사용자 흐름

```mermaid
flowchart LR
  U[사용자] --> R[React / Vite · Vercel]
  R -->|동일 origin 프록시| C[Spring Boot REST Controller]
  C --> S[Service · Transaction]
  S --> J[User / Project · Spring Data JPA]
  S --> Q[분석 / 메모 / 이미지 · Spring JDBC]
  J --> DB[(MariaDB)]
  Q --> DB
  S --> GH[GitHub OAuth / REST API]
  W[분석 Worker] --> GH
  W --> AI[AI Chat Completions API]
  W --> Q
```

User와 Project를 JPA로 전환하고, 분석·메모·이미지는 기존 JDBC 구현을 유지합니다. Flyway가 스키마를 관리하고 Hibernate의 `ddl-auto=validate`가 매핑을 검사합니다. 기존 테이블·UUID·마이그레이션 이력을 유지하며 JPA가 테이블을 재생성하지 않습니다.

| 화면 동작 | Backend API |
|---|---|
| GitHub 로그인 | /oauth2/authorization/github |
| 프로필 조회·수정 | GET /api/me, PATCH /api/me |
| GitHub 저장소 선택 | GET /api/github/repositories |
| 선택 저장소 일괄 등록·분석 | POST /api/projects/import |
| 목록·이름 검색 | GET /api/projects?keyword=… |
| 설명 편집 시작 | GET /api/projects/{id} |
| 설명 저장 | PUT /api/projects/{id} |
| 프로젝트 삭제 | DELETE /api/projects/{id} |
| 분석 상세 | GET /api/projects/{id}/overview |
| 이미지 업로드 | POST /api/images |
| 정리본 다운로드 | GET /api/projects/{id}/overview.md |

```mermaid
sequenceDiagram
  actor U as 사용자
  participant R as React
  participant C as ProjectController
  participant S as ProjectService
  participant D as MariaDB / JPA
  U->>R: 설명 수정 버튼
  R->>C: GET /api/projects/{id} + 세션
  C->>S: 사용자 ID와 프로젝트 ID
  S->>D: 소유자 조건 조회
  C-->>R: ProjectResponse
  U->>R: 설명 편집 후 저장
  R->>C: PUT + JSON + 세션 + CSRF
  C->>C: DTO Validation
  C->>S: 수정 요청
  S->>D: 소유자 조건으로 행 잠금
  S->>S: Entity의 description 변경
  S->>D: 커밋 시 dirty checking
  C-->>R: 200 ProjectResponse
  R->>C: 목록 갱신
```

GitHub 소유자·저장소명·기본 브랜치는 수집의 식별 정보이므로 임의 변경하지 않고, 로컬 프로젝트 설명만 수정합니다. 없는 ID와 타인 프로젝트는 모두 404입니다.

삭제와 재분석 시작은 같은 프로젝트 행을 잠급니다. 활성 작업이 있으면 PROJECT_BUSY/409이며, 없으면 종속 이미지·메모·분석·작업을 FK 순서대로 정리하고 Project를 삭제합니다. JDBC 정리는 같은 JPA 트랜잭션에 참여합니다. 프로필 이미지·다른 프로젝트·사용자는 유지합니다.

기존 기능별 패키지를 유지하고 `user/entity`, `project/entity`, Project DTO, ProjectDeletionRepository, `test/.../project`를 추가했습니다. 기존 분석·OAuth의 Map 계약은 Entity의 내부 호환 메서드로 유지하며 HTTP에는 사용자 Entity나 토큰을 반환하지 않습니다.
