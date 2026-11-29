package team.ft.reponote.project.controller;

import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import team.ft.reponote.auth.service.CurrentUser;
import team.ft.reponote.project.dto.RegisterProjectsRequest;
import team.ft.reponote.project.service.ProjectService;
import team.ft.reponote.project.dto.*;
import java.net.URI;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

@RestController
@RequestMapping("/api/projects")
@Tag(name = "Project", description = "로그인 사용자의 프로젝트 CRUD·검색")
public class ProjectController {
  private final ProjectService projects;
  private final CurrentUser current;

  public ProjectController(ProjectService projects, CurrentUser current) {
    this.projects = projects;
    this.current = current;
  }

  @GetMapping
  @Operation(summary = "내 프로젝트 목록 및 이름 검색")
  public List<ProjectCardResponse> list(HttpSession session, @RequestParam(required = false) String keyword) {
    return projects.list(current.require(session), keyword);
  }

  @PostMapping("/import")
  @Operation(summary = "GitHub 프로젝트 일괄 등록 및 분석 시작")
  public RegisterProjectsResponse register(
      HttpSession session, @Valid @RequestBody RegisterProjectsRequest input) {
    return projects.register(current.require(session), input);
  }

  @PostMapping
  @Operation(summary = "GitHub 프로젝트 단건 등록 및 분석 시작")
  @ApiResponse(responseCode = "201", description = "등록 완료 (이미 등록된 저장소는 기존 ID 재사용)")
  public ResponseEntity<ProjectResponse> create(HttpSession session, @Valid @RequestBody ProjectCreateRequest input) {
    var result = projects.create(current.require(session), input);
    return ResponseEntity.created(URI.create("/api/projects/" + result.id())).body(result);
  }

  @GetMapping("/{id}")
  @Operation(summary = "내 프로젝트 단건 조회")
  public ProjectResponse get(HttpSession session, @PathVariable String id) {
    return projects.get(current.require(session), id);
  }

  @PutMapping("/{id}")
  @Operation(summary = "프로젝트 설명 수정 (GitHub 저장소 식별 정보는 유지)")
  public ProjectResponse update(HttpSession session, @PathVariable String id, @Valid @RequestBody ProjectUpdateRequest input) {
    return projects.update(current.require(session), id, input);
  }

  @DeleteMapping("/{id}")
  @Operation(summary = "프로젝트와 연결된 분석·메모·이미지 삭제", description = "분석 대기·진행 중이면 409 반환")
  @ApiResponse(responseCode = "204", description = "삭제 완료")
  public ResponseEntity<Void> delete(HttpSession session, @PathVariable String id) {
    projects.delete(current.require(session), id);
    return ResponseEntity.noContent().build();
  }
}
