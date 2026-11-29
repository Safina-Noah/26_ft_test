package team.ft.reponote.project.dto;

import java.time.Instant;
import team.ft.reponote.project.entity.Project;

public record ProjectResponse(String id, String owner, String title, String description,
    String branch, String type, String repositoryUrl, Instant createdAt) {
  public static ProjectResponse from(Project project) {
    return new ProjectResponse(project.getId(), project.getOwnerLogin(), project.getRepoName(),
        project.getDescription(), project.getBranchName(), project.getRepoType(),
        "https://github.com/" + project.getOwnerLogin() + "/" + project.getRepoName(),
        project.getCreatedAt());
  }
}
