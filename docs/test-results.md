# 검증 결과

검증일: 2026-11-29 (Asia/Seoul).

## 실제 실행 결과

- Java 21, `backend/gradlew.bat test bootJar --console=plain`: 성공.
- JUnit 총 23개: 실패 0, 오류 0. 신규 ProjectCrudIntegrationTest 9개 포함.
- `frontend/npm.cmd run build`: 성공.
- `git diff --check`: 통과.

| 검증 | 예상 결과 | 자동 테스트 결과 |
|---|---|---|
| 인증된 단건 등록 | 201, Location, 저장·분석 예약 | 일치 |
| 단건·이름 검색 | 200, 소유자 데이터만, 대소문자 무시 | 일치 |
| 설명 수정 | 200, 실제 DB description 변경 | 일치 |
| 활성 분석 중 삭제 | 409 PROJECT_BUSY | 일치 |
| 분석 종료 후 삭제 | 204, 연관 데이터 정리 | 일치 |
| 삭제 중 오류 | JPA cascade 삭제 전체 롤백 | 일치 |
| 타 사용자 조회·수정·삭제 | 404 | 일치 |
| 로그인 없음 / CSRF 없음 | 401 / 403 | 일치 |
| 잘못된 등록·수정 입력 | 400, DB 변경 없음 | 일치 |
| Swagger 문서·UI | 200, CRUD 경로·201/204 명세 | 일치 |
| 동시 작업 선점 8회 | 승자 1개, 오래된 claim 토큰 거부 | 일치 |
| 이미지 ID 조회 | SQL 1회, Entity·바이너리 로딩 0회 | 일치 |
| 프로젝트 삭제 후 프로필 이미지 | 원본 바이트와 사용자 유지 | 일치 |
| 기존 일괄 등록·OAuth 갱신 | 기존 ID·프로필 유지 | 일치 |
| 기존 인증·분석·마이그레이션 회귀 | 이전 테스트 유지 | 일치 |

자동 통합 테스트 DB는 H2 MySQL 호환 모드이고 GitHub·Worker를 대체합니다. 실제 MariaDB/GitHub/AI와 브라우저 테스트 완료를 의미하지 않습니다.

## 실제 환경에서 추가할 증거

2026-11-30 배포 사이트 점검: https://26-ft-test-dv8k.vercel.app 의 초기 로그인 화면, GitHub OAuth 로그인 페이지 전환, /api/health의 UP·githubConfigured=true·aiConfigured=true, Swagger UI의 Project CRUD 명세 로드를 직접 확인했습니다. 인증 이후 프로젝트·분석·메모·파일 기능은 GitHub 로그인 후 추가 점검이 필요합니다. Swagger가 Render 주소를 서버 URL로 생성하는 문제를 발견해 현재 origin을 쓰도록 OpenApiConfig를 추가하고 회귀 테스트에 포함했습니다.

| 확인 항목 | 현재 상태 | 담당자 / 결과·증거 |
|---|---|---|
| MariaDB 저장·수정·삭제 및 FK | 이 변경에서 미검증 | |
| Swagger Try it out + 실제 OAuth/CSRF | 미검증 | |
| 새 검색·편집·삭제 화면 브라우저 조작 | 빌드만 확인 | |
| 파일 Upload/Download | 기존 코드 유지, 환경 검증 필요 | |
| Frontend/Backend 배포·URL | 설정 유지·Swagger rewrite 추가, 배포 결과 미확인 | |
| main 자동 배포 성공 | 원격 호스팅에서 확인 필요 | |
| 팀원별 PR·상호 리뷰 | 별도 수행 필요 | |
