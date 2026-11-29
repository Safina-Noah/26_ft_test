package team.ft.reponote.project.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import team.ft.reponote.analysis.service.AnalysisJobService;
import team.ft.reponote.project.repository.ProjectRepository;
import team.ft.reponote.project.entity.Project;
import team.ft.reponote.user.repository.UserRepository;

@Service
public class ProjectRegistrationService {
  private final ProjectRepository projects;
  private final AnalysisJobService jobs;
  private final UserRepository users;

  public ProjectRegistrationService(ProjectRepository projects, AnalysisJobService jobs, UserRepository users) {
    this.projects = projects;
    this.jobs = jobs;
    this.users = users;
  }

  @Transactional
  public String register(long userId, JsonNode repo) {
    var existing = projects.findIdByGitHubId(userId, repo.path("id").asLong());
    if (existing.isPresent()) return existing.get();
    var entity = new Project(users.getReferenceById(userId), repo.path("id").asLong(),
        repo.path("owner").path("login").asText(), repo.path("name").asText(),
        repo.path("description").asText(""), repo.path("default_branch").asText(),
        repo.path("owner").path("type").asText().equals("Organization") ? "팀" : "개인");
    String id = projects.saveAndFlush(entity).getId();
    jobs.start(userId, id);
    return id;
  }
}
