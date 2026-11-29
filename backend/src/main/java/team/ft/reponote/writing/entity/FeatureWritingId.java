package team.ft.reponote.writing.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class FeatureWritingId implements Serializable {
  @Column(name = "analysis_id", length = 36)
  private String analysisId;

  @Column(name = "feature_id", length = 100)
  private String featureId;

  protected FeatureWritingId() {}

  public FeatureWritingId(String analysisId, String featureId) {
    this.analysisId = analysisId;
    this.featureId = featureId;
  }

  public String getAnalysisId() {
    return analysisId;
  }

  public String getFeatureId() {
    return featureId;
  }

  @Override
  public boolean equals(Object other) {
    return this == other
        || other instanceof FeatureWritingId that
            && Objects.equals(analysisId, that.analysisId)
            && Objects.equals(featureId, that.featureId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(analysisId, featureId);
  }
}
