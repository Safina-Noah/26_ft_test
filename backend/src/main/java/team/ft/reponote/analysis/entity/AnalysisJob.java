package team.ft.reponote.analysis.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "analysis_jobs")
public class AnalysisJob {
  @Id
  @Column(name = "id", length = 36)
  private String id;

  @Column(name = "project_id", nullable = false, length = 36)
  private String projectId;

  @Column(name = "status", nullable = false, length = 30)
  private String status = "QUEUED";

  @Column(name = "stage", nullable = false, length = 40)
  private String stage = "대기";

  @Column(name = "attempts", nullable = false)
  private int attempts;

  @Column(name = "sha", length = 64)
  private String sha;

  @Column(name = "active_project", unique = true, length = 36)
  private String activeProject;

  @Column(name = "claim_token", length = 36)
  private String claimToken;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "lease_until")
  private Instant leaseUntil;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "next_run", nullable = false)
  private Instant nextRun = Instant.now();

  @Column(name = "error_code", length = 60)
  private String errorCode;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  @Column(name = "snapshot", columnDefinition = "LONGTEXT")
  private String snapshot;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "project_id", insertable = false, updatable = false)
  private team.ft.reponote.project.entity.Project project;

  @OneToMany(mappedBy = "job", cascade = CascadeType.REMOVE)
  private List<AnalysisSectionState> sections = new ArrayList<>();

  protected AnalysisJob() {}

  public AnalysisJob(String id, String projectId) {
    this.id = id;
    this.projectId = projectId;
    this.activeProject = projectId;
  }

  public String getId() {
    return id;
  }

  public int getAttempts() {
    return attempts;
  }

  public String getSnapshot() {
    return snapshot;
  }

  public Map<String, Object> toData() {
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("id", id);
    data.put("project_id", projectId);
    data.put("status", status);
    data.put("stage", stage);
    data.put("attempts", attempts);
    data.put("sha", sha);
    data.put("active_project", activeProject);
    data.put("claim_token", claimToken);
    data.put("lease_until", leaseUntil == null ? null : Timestamp.from(leaseUntil));
    data.put("next_run", nextRun == null ? null : Timestamp.from(nextRun));
    data.put("error_code", errorCode);
    data.put("error_message", errorMessage);
    data.put("created_at", createdAt == null ? null : Timestamp.from(createdAt));
    data.put("updated_at", updatedAt == null ? null : Timestamp.from(updatedAt));
    data.put("snapshot", snapshot);
    return data;
  }
}
