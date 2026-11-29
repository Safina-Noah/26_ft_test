# RepoNote

GitHub 프로젝트의 코드·커밋과 내 기여를 근거로 학습·면접 준비 자료를 만드는 서비스입니다.

## 구성

- `frontend/`: React + Vite, 프로젝트 목록·검색·설명 편집·삭제, 분석·메모 화면.
- `backend/`: Java 21 + Spring Boot 3.5, 전체 도메인 JPA, MariaDB, Spring Security, Swagger.
- `docs/`: 시스템 구성, ERD, API 명세, 검증 결과, 협업·AI 활용 기록과 보고서 초안.

## 실행

Java 21, Node.js 22 이상, MariaDB를 준비하고 `backend/.env.example`을 `backend/.env`로 복사해 DB·GitHub OAuth·토큰 암호화 키·AI 설정을 채웁니다. [상세 설정](docs/setup.md)을 참고하세요.

```powershell
cd backend
.\run.ps1
```

다른 터미널에서 실행합니다.

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

프론트에서 GitHub 로그인 후 저장소를 등록합니다. 프로젝트 설명 수정과 삭제는 목록 카드에서 수행합니다. 분석 대기·진행 중인 프로젝트는 삭제할 수 없습니다.

## URL

- 로컬 Frontend: http://localhost:5173
- Backend: 기본 http://localhost:8080, 이 PC의 기존 로컬 설정은 http://localhost:18080
- Swagger: 로그인한 Frontend와 같은 origin의 `/swagger-ui/index.html`. 먼저 `/api/csrf`를 열어 CSRF 쿠키를 발급합니다.
- 배포 Backend 설정 주소: https://two6-ft-test.onrender.com — 이번 변경 후 배포 성공 여부는 별도 확인 필요.
- Vercel Frontend: https://26-ft-test-dv8k.vercel.app (현재 GitHub 로그인 콜백 기준 도메인).

## 검증

```powershell
cd backend
.\gradlew.bat test bootJar
cd ../frontend
npm.cmd run build
```

23개 테스트 및 프론트 빌드 통과. 자동 DB 테스트는 H2 호환 모드입니다. 실제 MariaDB·Swagger·배포 결과는 [검증 기록](docs/test-results.md)에 추가해야 합니다.

## 담당 기능과 설계

전체 도메인의 Entity·잠금·삭제 정책과 남겨둔 인프라는 [JPA 저장 계층 안내](docs/persistence.md)에 정리했습니다.

기능별 실제 담당자·PR·리뷰는 [협업 기록](docs/collaboration.md)에 기입합니다. [시스템 구성](docs/architecture.md), [ERD](docs/erd.md), [API 명세](docs/api-spec.md), [설계보고서 초안](docs/design-report.md)을 참고하세요.
