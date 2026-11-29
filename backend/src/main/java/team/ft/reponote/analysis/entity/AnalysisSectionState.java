package team.ft.reponote.analysis.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "analysis_sections")
public class AnalysisSectionState {
  @EmbeddedId private AnalysisSectionId id;

  @Column(name = "status", nullable = false, length = 20)
  private String status = "PENDING";

  @Column(name = "attempts", nullable = false)
  private int attempts;

  @Column(name = "payload", columnDefinition = "LONGTEXT")
  private String payload;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "next_run", nullable = false)
  private Instant nextRun = Instant.now();

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "job_id", insertable = false, updatable = false)
  private team.ft.reponote.analysis.entity.AnalysisJob job;

  protected AnalysisSectionState() {}

  public AnalysisSectionState(String jobId, String key, String status) {
    this.id = new AnalysisSectionId(jobId, key);
    this.status = status;
  }

  public Map<String, Object> toData() {
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("status", status);
    data.put("attempts", attempts);
    data.put("payload", payload);
    data.put("error_message", errorMessage);
    data.put("next_run", nextRun == null ? null : Timestamp.from(nextRun));
    data.put("job_id", id.getJobId());
    data.put("section_key", id.getSectionKey());
    return data;
  }
}
