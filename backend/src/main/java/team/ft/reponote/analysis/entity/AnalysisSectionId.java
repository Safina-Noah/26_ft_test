package team.ft.reponote.analysis.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class AnalysisSectionId implements Serializable {
  @Column(name = "job_id", length = 36)
  private String jobId;

  @Column(name = "section_key", length = 30)
  private String sectionKey;

  protected AnalysisSectionId() {}

  public AnalysisSectionId(String jobId, String sectionKey) {
    this.jobId = jobId;
    this.sectionKey = sectionKey;
  }

  public String getJobId() {
    return jobId;
  }

  public String getSectionKey() {
    return sectionKey;
  }

  @Override
  public boolean equals(Object other) {
    return this == other
        || other instanceof AnalysisSectionId that
            && Objects.equals(jobId, that.jobId)
            && Objects.equals(sectionKey, that.sectionKey);
  }

  @Override
  public int hashCode() {
    return Objects.hash(jobId, sectionKey);
  }
}
