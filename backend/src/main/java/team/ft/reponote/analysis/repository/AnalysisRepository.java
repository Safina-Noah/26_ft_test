package team.ft.reponote.analysis.repository;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import team.ft.reponote.analysis.entity.ProjectAnalysis;
import team.ft.reponote.common.error.Problem;

@Transactional(readOnly = true)
public interface AnalysisRepository extends JpaRepository<ProjectAnalysis, String> {
  Optional<ProjectAnalysis> findFirstByProjectIdOrderByCreatedAtDescIdDesc(String projectId);

  Optional<ProjectAnalysis> findByIdAndProjectId(String id, String projectId);

  @Query(
      "select new map(a.id as id,a.commitSha as commit_sha,a.createdAt as created_at,a.complete as"
          + " complete) from ProjectAnalysis a where a.projectId=:projectId order by a.createdAt"
          + " desc,a.id desc")
  List<Map<String, Object>> versionRows(@Param("projectId") String projectId);

  Optional<ProjectAnalysis> findByJobId(String jobId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from ProjectAnalysis a where a.id=:id")
  Optional<ProjectAnalysis> lockEntity(@Param("id") String id);

  default Optional<Map<String, Object>> findLatest(String projectId) {
    return findFirstByProjectIdOrderByCreatedAtDescIdDesc(projectId).map(ProjectAnalysis::toData);
  }

  default Map<String, Object> findInProject(String projectId, String version) {
    return findByIdAndProjectId(version, projectId).orElseThrow(Problem::missing).toData();
  }

  default List<Map<String, Object>> findVersions(String projectId) {
    // Version menus do not need every version's large payload/source fields.
    return versionRows(projectId).stream()
        .map(
            row -> {
              var result = new LinkedHashMap<String, Object>(row);
              if (result.get("created_at") instanceof java.time.Instant time)
                result.put("created_at", java.sql.Timestamp.from(time));
              return (Map<String, Object>) result;
            })
        .toList();
  }

  @Transactional
  default void lockVersion(String id) {
    lockEntity(id).orElseThrow(Problem::missing);
  }

  @Transactional
  default void insert(
      String id,
      String projectId,
      String jobId,
      String sha,
      String payload,
      String sources,
      String coverage,
      String languages) {
    saveAndFlush(
        new ProjectAnalysis(id, projectId, jobId, sha, payload, sources, coverage, languages));
  }

  default Optional<Map<String, Object>> findByJob(String jobId) {
    return findByJobId(jobId).map(ProjectAnalysis::toData);
  }

  @Transactional
  default void updateDraft(String jobId, String payload, boolean complete) {
    findByJobId(jobId).ifPresent(a -> a.updateDraft(payload, complete));
    flush();
  }
}
