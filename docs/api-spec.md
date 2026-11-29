# Project REST API

기본 경로 `/api`. GitHub 로그인 세션이 필요하며 POST/PUT/DELETE에는 CSRF 토큰이 필요합니다.

| Method | Endpoint | Request | Response | 상태 |
|---|---|---|---|---|
| POST | /projects | ProjectCreateRequest | ProjectResponse + Location | 201 |
| POST | /projects/import | RegisterProjectsRequest | RegisterProjectsResponse | 200 |
| GET | /projects | 선택 query keyword | ProjectCardResponse[] | 200 |
| GET | /projects/{id} | UUID 문자열 | ProjectResponse | 200 |
| PUT | /projects/{id} | ProjectUpdateRequest | ProjectResponse | 200 |
| DELETE | /projects/{id} | UUID 문자열 | 본문 없음 | 204 |

단건 등록은 GitHub 접근 확인 후 분석을 예약합니다. 이미 등록된 저장소는 기존 ID를 재사용하고 201을 반환합니다. 일괄 등록은 저장소별로 독립 커밋하고 재시도 시 성공한 등록을 재사용합니다.

**API 변경:** 기존 POST /projects의 repositories 입력은 POST /projects/import로 이동했습니다. React도 함께 수정했습니다. 외부 클라이언트는 경로 변경이 필요합니다.

## DTO

```json
{"owner":"Safina-Noah","name":"26_ft_test"}
```

ProjectCreateRequest: owner(공백 불가, 최대 100자), name(공백 불가, 최대 200자). 영문·숫자·밑줄·점·하이픈을 허용합니다.

```json
{"description":"프로젝트와 기여 내역을 정리하는 서비스"}
```

ProjectUpdateRequest: description(null 불가, 최대 2000자). 수정 가능한 로컬 필드 전체를 받으며 빈 문자열로 설명을 지울 수 있습니다. GitHub 식별 정보는 변경하지 않습니다.

```json
{"repositories":[{"owner":"Safina-Noah","name":"26_ft_test"}]}
```

RegisterProjectsRequest: 1~10개, 각 항목 검증. RegisterProjectsResponse: projectIds 배열.

- ProjectResponse: id, owner, title, description, branch, type, repositoryUrl, createdAt.
- ProjectCardResponse: 기존 카드의 id/owner/title/description/type/full/color/art/tags/job/complete/imageUrl/analysisId.

검색 Query Method는 `findByUserIdAndRepoNameContainingIgnoreCaseOrderByCreatedAtDescIdAsc`입니다. 로그인 사용자 조건을 포함하며 keyword 생략·공백은 전체 목록, 일치 없음은 []입니다.

## 오류

| 상태 | 상황 | code |
|---|---|---|
| 400 | DTO 검증 / 잘못된 JSON | INVALID_INPUT |
| 401 | 로그인 세션 없음 | UNAUTHENTICATED |
| 403 | CSRF 누락 / GitHub 접근 불가 | 보안 처리 / REPO_ACCESS |
| 404 | 없는 ID / 타 사용자 프로젝트 | NOT_FOUND |
| 409 | 활성 분석 때문에 삭제 불가 | PROJECT_BUSY |
| 409 | DB 연관 데이터 충돌 | DATA_CONFLICT |

```json
{"code":"INVALID_INPUT","message":"입력값을 확인해주세요.","fieldErrors":{"description":"null이어서는 안됩니다"}}
```

Validation 문구는 locale에 따라 달라집니다. CSRF 오류는 Spring Security가 처리하므로 응답 형식이 다를 수 있습니다. GitHub 오류는 기존 클라이언트 정책을 따릅니다.

## Swagger 수동 검증

1. 프론트에서 GitHub 로그인합니다.
2. 같은 프론트 origin의 `/api/csrf`를 열어 XSRF-TOKEN 쿠키를 발급받습니다.
3. 같은 origin의 `/swagger-ui/index.html`을 엽니다. Vite/Vercel 프록시 경로를 추가했습니다.
4. Swagger는 같은 origin의 세션 쿠키와 XSRF-TOKEN → X-XSRF-TOKEN 설정을 사용합니다. Bearer 방식이 아닙니다.

OpenApiConfig의 서버 URL은 `/`로 지정합니다. 프록시 뒤에서 Render 도메인이 생성되면 로그인한 Vercel origin의 쿠키가 전달되지 않기 때문입니다.
5. POST → GET → PUT → GET으로 수정 확인 → 분석 종료 후 DELETE → GET 404를 실행합니다.
6. MariaDB SELECT로 실제 변경을 확인하고 오류 시나리오를 기록합니다.

백엔드 origin을 직접 열면 프론트 쿠키를 공유하지 못할 수 있으므로 로그인한 프론트 origin을 사용하세요. 실제 OAuth·프록시·MariaDB 동작은 환경에서 별도로 검증해야 합니다.
