package team.ft.reponote.writing.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import team.ft.reponote.common.error.Problem;
import team.ft.reponote.writing.entity.*;

@Transactional(readOnly = true)
public interface FeatureWritingRepository extends JpaRepository<FeatureWriting, FeatureWritingId> {
  List<FeatureWriting> findByIdAnalysisId(String analysisId);

  @Query(
      "select new map(w.id.featureId as feature_id,w.note as note,w.id.analysisId as"
          + " analysis_id,p.id as project_id,p.repoName as repo_name,a.commitSha as commit_sha)"
          + " from FeatureWriting w join w.analysis a join a.project p where p.user.id=:userId and"
          + " w.note is not null and w.note<>'' order by w.updatedAt desc")
  List<Map<String, Object>> findNotesForUser(@Param("userId") long userId);

  default List<Map<String, Object>> findByAnalysis(String analysisId) {
    return findByIdAnalysisId(analysisId).stream()
        .map(
            w -> {
              var row = w.toData();
              row.keySet().retainAll(Set.of("feature_id", "body", "note", "revision"));
              return row;
            })
        .toList();
  }

  default long revision(String analysisId, String featureId) {
    return findById(new FeatureWritingId(analysisId, featureId))
        .map(FeatureWriting::getRevision)
        .orElse(0L);
  }

  @Transactional
  default void write(String analysisId, String featureId, String field, String value) {
    if (!Set.of("body", "note").contains(field)) throw Problem.invalid("잘못된 수정 항목입니다.");
    var id = new FeatureWritingId(analysisId, featureId);
    var writing = findById(id).orElseGet(() -> new FeatureWriting(id));
    // FeatureWritingService holds the parent analysis lock while checking revision and writing.
    writing.write(field, value);
    saveAndFlush(writing);
  }
}
