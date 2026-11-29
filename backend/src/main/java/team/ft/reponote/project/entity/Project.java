package team.ft.reponote.project.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import team.ft.reponote.user.entity.User;

@Entity
@Table(
    name = "projects",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "github_id"}))
public class Project {
  @Id
  @Column(length = 36)
  private String id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @OneToMany(mappedBy = "project", cascade = CascadeType.REMOVE)
  private java.util.List<team.ft.reponote.analysis.entity.ProjectAnalysis> analyses =
      new java.util.ArrayList<>();

  @OneToMany(mappedBy = "project", cascade = CascadeType.REMOVE)
  private java.util.List<team.ft.reponote.analysis.entity.AnalysisJob> jobs =
      new java.util.ArrayList<>();

  @OneToMany(mappedBy = "project", cascade = CascadeType.REMOVE)
  private java.util.List<team.ft.reponote.image.entity.Image> images = new java.util.ArrayList<>();

  @Column(name = "github_id", nullable = false)
  private long githubId;

  @Column(name = "owner_login", nullable = false, length = 100)
  private String ownerLogin;

  @Column(name = "repo_name", nullable = false, length = 200)
  private String repoName;

  @Column(columnDefinition = "TEXT")
  private String description;

  @Column(name = "branch_name", nullable = false, length = 200)
  private String branchName;

  @Column(name = "repo_type", nullable = false, length = 10)
  private String repoType;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected Project() {}

  public Project(
      User user,
      long githubId,
      String owner,
      String name,
      String description,
      String branch,
      String type) {
    this.id = UUID.randomUUID().toString();
    this.user = user;
    this.githubId = githubId;
    this.ownerLogin = owner;
    this.repoName = name;
    this.description = description;
    this.branchName = branch;
    this.repoType = type;
    this.createdAt = Instant.now();
  }

  public void updateDescription(String description) {
    this.description = description.trim();
  }

  public String getId() {
    return id;
  }

  public String getOwnerLogin() {
    return ownerLogin;
  }

  public String getRepoName() {
    return repoName;
  }

  public String getDescription() {
    return description;
  }

  public String getBranchName() {
    return branchName;
  }

  public String getRepoType() {
    return repoType;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  // Keep existing analysis/export keys during gradual migration.
  public Map<String, Object> toData() {
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("id", id);
    data.put("user_id", user.getId());
    data.put("github_id", githubId);
    data.put("owner_login", ownerLogin);
    data.put("repo_name", repoName);
    data.put("description", description);
    data.put("branch_name", branchName);
    data.put("repo_type", repoType);
    data.put("created_at", Timestamp.from(createdAt));
    return data;
  }
}
