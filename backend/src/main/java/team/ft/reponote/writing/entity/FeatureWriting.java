package team.ft.reponote.writing.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "feature_writings")
public class FeatureWriting {
  @EmbeddedId private FeatureWritingId id;

  @Column(name = "body", columnDefinition = "LONGTEXT")
  private String body;

  @Column(name = "note", columnDefinition = "LONGTEXT")
  private String note;

  @Column(name = "revision", nullable = false)
  private long revision;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "analysis_id", insertable = false, updatable = false)
  private team.ft.reponote.analysis.entity.ProjectAnalysis analysis;

  protected FeatureWriting() {}

  public FeatureWriting(FeatureWritingId id) {
    this.id = id;
  }

  public long getRevision() {
    return revision;
  }

  public void write(String field, String value) {
    if ("body".equals(field)) body = value;
    else if ("note".equals(field)) note = value;
    else throw team.ft.reponote.common.error.Problem.invalid("잘못된 수정 항목입니다.");
    revision++;
    updatedAt = Instant.now();
  }

  public Map<String, Object> toData() {
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("body", body);
    data.put("note", note);
    data.put("revision", revision);
    data.put("updated_at", updatedAt == null ? null : Timestamp.from(updatedAt));
    data.put("analysis_id", id.getAnalysisId());
    data.put("feature_id", id.getFeatureId());
    return data;
  }
}
