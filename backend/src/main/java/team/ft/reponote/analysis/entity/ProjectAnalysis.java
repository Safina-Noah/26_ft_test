package team.ft.reponote.analysis.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "project_analyses")
public class ProjectAnalysis {
  @Id
  @Column(name = "id", length = 36)
  private String id;

  @Column(name = "project_id", nullable = false, length = 36)
  private String projectId;

  @Column(name = "job_id", nullable = false, unique = true, length = 36)
  private String jobId;

  @Column(name = "commit_sha", nullable = false, length = 64)
  private String commitSha;

  @Column(name = "schema_version", nullable = false, length = 20)
  private String schemaVersion = "1";

  @Column(name = "payload", nullable = false, columnDefinition = "LONGTEXT")
  private String payload;

  @Column(name = "sources", nullable = false, columnDefinition = "LONGTEXT")
  private String sources;

  @Column(name = "coverage", nullable = false, columnDefinition = "LONGTEXT")
  private String coverage;

  @Column(name = "languages", nullable = false, columnDefinition = "LONGTEXT")
  private String languages;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "complete", nullable = false)
  private boolean complete = true;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "project_id", insertable = false, updatable = false)
  private team.ft.reponote.project.entity.Project project;

  @OneToMany(mappedBy = "analysis", cascade = CascadeType.REMOVE)
  private List<team.ft.reponote.writing.entity.FeatureWriting> writings = new ArrayList<>();

  protected ProjectAnalysis() {}

  public ProjectAnalysis(
      String id,
      String projectId,
      String jobId,
      String sha,
      String payload,
      String sources,
      String coverage,
      String languages) {
    this.id = id;
    this.projectId = projectId;
    this.jobId = jobId;
    this.commitSha = sha;
    this.payload = payload;
    this.sources = sources;
    this.coverage = coverage;
    this.languages = languages;
  }

  public void updateDraft(String payload, boolean complete) {
    this.payload = payload;
    this.complete = complete;
  }

  public Map<String, Object> toData() {
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("id", id);
    data.put("project_id", projectId);
    data.put("job_id", jobId);
    data.put("commit_sha", commitSha);
    data.put("schema_version", schemaVersion);
    data.put("payload", payload);
    data.put("sources", sources);
    data.put("coverage", coverage);
    data.put("languages", languages);
    data.put("created_at", createdAt == null ? null : Timestamp.from(createdAt));
    data.put("complete", complete);
    return data;
  }
}
