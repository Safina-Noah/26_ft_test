package team.ft.reponote.project.service;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import team.ft.reponote.analysis.repository.AnalysisJobRepository;
import team.ft.reponote.analysis.repository.AnalysisRepository;
import team.ft.reponote.common.error.Problem;
import team.ft.reponote.github.client.GitHubClient;
import team.ft.reponote.image.service.ImageService;
import team.ft.reponote.project.dto.*;
import team.ft.reponote.project.entity.Project;
import team.ft.reponote.project.repository.ProjectRepository;

@Service
public class ProjectService {
  private final ProjectRepository projects;
  private final ProjectRegistrationService registrations;
  private final AnalysisRepository analyses;
  private final AnalysisJobRepository jobs;
  private final ImageService images;
  private final GitHubClient github;
  private final team.ft.reponote.analysis.repository.AnalysisSectionRepository sections;

  public ProjectService(
      ProjectRepository projects,
      ProjectRegistrationService registrations,
      AnalysisRepository analyses,
      AnalysisJobRepository jobs,
      ImageService images,
      GitHubClient github,
      team.ft.reponote.analysis.repository.AnalysisSectionRepository sections) {
    this.projects = projects;
    this.registrations = registrations;
    this.analyses = analyses;
    this.jobs = jobs;
    this.images = images;
    this.github = github;
    this.sections = sections;
  }

  @Transactional(readOnly = true)
  public List<ProjectCardResponse> list(long userId, String keyword) {
    List<Project> found =
        keyword == null || keyword.isBlank()
            ? projects.findByUserIdOrderByCreatedAtDescIdAsc(userId)
            : projects.findByUserIdAndRepoNameContainingIgnoreCaseOrderByCreatedAtDescIdAsc(
                userId, keyword.trim());
    return found.stream().map(p -> card(userId, p.toData())).toList();
  }

  public Map<String, Object> findForAnalysis(String id) {
    return projects.findDataById(id);
  }

  public ProjectCardResponse card(long userId, Map<String, Object> p) {
    String id = p.get("id").toString();
    var latest = analyses.findLatest(id);
    var job = new LinkedHashMap<>(jobs.findLatest(id));
    if (job.get("id") != null) job.put("sections", sections.summary(job.get("id").toString()));
    boolean complete =
        latest
            .map(
                a ->
                    Boolean.TRUE.equals(a.get("complete"))
                        || Integer.valueOf(1).equals(a.get("complete")))
            .orElse(false);
    return new ProjectCardResponse(
        id,
        (String) p.get("owner_login"),
        (String) p.get("repo_name"),
        (String) p.get("description"),
        (String) p.get("repo_type"),
        latest.isPresent(),
        "violet",
        "image",
        List.of(),
        job,
        complete,
        images.latestUrl(userId, id, "project").orElse(null),
        latest.map(a -> a.get("id").toString()).orElse(null));
  }

  @Transactional(readOnly = true)
  public ProjectResponse get(long userId, String id) {
    return ProjectResponse.from(
        projects.findByIdAndUserId(id, userId).orElseThrow(Problem::missing));
  }

  @Transactional
  public ProjectResponse update(long userId, String id, ProjectUpdateRequest input) {
    Project project = projects.lockByIdAndUserId(id, userId).orElseThrow(Problem::missing);
    project.updateDescription(input.description());
    return ProjectResponse.from(project);
  }

  @Transactional
  public void delete(long userId, String id) {
    Project project = projects.lockByIdAndUserId(id, userId).orElseThrow(Problem::missing);
    if (jobs.findActiveId(id).isPresent())
      throw new Problem(HttpStatus.CONFLICT, "PROJECT_BUSY", "분석이 끝난 뒤 프로젝트를 삭제해주세요.", false);
    // JPA cascades remove analyses/writings, jobs/sections and images/content.
    projects.delete(project);
    projects.flush();
  }

  public ProjectResponse create(long userId, ProjectCreateRequest input) {
    var result =
        register(
            userId,
            new RegisterProjectsRequest(
                List.of(new RepositorySelection(input.owner(), input.name()))));
    return get(userId, result.projectIds().getFirst());
  }

  public RegisterProjectsResponse register(long userId, RegisterProjectsRequest request) {
    Set<Long> accessible = new HashSet<>();
    github.repositories(userId).forEach(r -> accessible.add(r.path("id").asLong()));
    List<String> ids = new ArrayList<>();
    for (RepositorySelection input : request.repositories()) {
      var repo = github.repo(userId, input.owner(), input.name());
      if (!accessible.contains(repo.path("id").asLong()))
        throw new Problem(
            HttpStatus.FORBIDDEN, "REPO_ACCESS", "GitHub 계정으로 접근 가능한 레포를 선택해주세요.", false);
      try {
        ids.add(registrations.register(userId, repo));
      } catch (org.springframework.dao.DataIntegrityViolationException e) {
        ids.add(
            projects
                .findIdByGitHubId(userId, repo.path("id").asLong())
                .orElseThrow(Problem::missing));
      }
    }
    // Each repository is independently committed. Retrying the same batch reuses successful
    // registrations.
    return new RegisterProjectsResponse(List.copyOf(ids));
  }
}
