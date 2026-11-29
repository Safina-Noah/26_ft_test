package team.ft.reponote.analysis.repository;

import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import team.ft.reponote.analysis.entity.*;

@Transactional(readOnly = true)
public interface AnalysisSectionRepository
    extends JpaRepository<AnalysisSectionState, AnalysisSectionId> {
  List<AnalysisSectionState> findByIdJobId(String jobId);

  default List<Map<String, Object>> find(String jobId) {
    return findByIdJobId(jobId).stream()
        .map(
            state -> {
              var row = state.toData();
              row.remove("job_id");
              return row;
            })
        .toList();
  }

  default List<Map<String, Object>> summary(String jobId) {
    var rows = find(jobId);
    var result = new ArrayList<Map<String, Object>>();
    for (var section : team.ft.reponote.analysis.model.AnalysisSection.values())
      for (var row : rows) {
        if (!section.key().equals(row.get("section_key"))) continue;
        var value = new LinkedHashMap<>(row);
        value.remove("payload");
        value.remove("next_run");
        value.put("title", section.title);
        result.add(value);
      }
    return result;
  }

  @Transactional
  default void initialize(String jobId) {
    var rows = new ArrayList<AnalysisSectionState>();
    for (var section : team.ft.reponote.analysis.model.AnalysisSection.values())
      rows.add(
          new AnalysisSectionState(
              jobId,
              section.key(),
              section == team.ft.reponote.analysis.model.AnalysisSection.INTERVIEW
                  ? "BLOCKED"
                  : "PENDING"));
    saveAllAndFlush(rows);
  }

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisSectionState s set"
          + " s.status='RUNNING',s.attempts=s.attempts+1,s.errorMessage=null where"
          + " s.id.jobId=:jobId and s.id.sectionKey=:key and s.status='PENDING'")
  int begin(@Param("jobId") String jobId, @Param("key") String key);

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisSectionState s set"
          + " s.status='COMPLETED',s.payload=:payload,s.errorMessage=null where s.id.jobId=:jobId"
          + " and s.id.sectionKey=:key")
  int complete(
      @Param("jobId") String jobId, @Param("key") String key, @Param("payload") String payload);

  @Transactional
  default void failure(String jobId, String key, boolean retry, int attempts, String message) {
    recordFailure(
        jobId,
        key,
        retry ? "PENDING" : "FAILED",
        message,
        Instant.now().plusSeconds(attempts * 30L));
  }

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisSectionState s set s.status=:status,s.errorMessage=:message,s.nextRun=:next"
          + " where s.id.jobId=:jobId and s.id.sectionKey=:key")
  int recordFailure(
      @Param("jobId") String jobId,
      @Param("key") String key,
      @Param("status") String status,
      @Param("message") String message,
      @Param("next") Instant next);

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisSectionState s set s.status='PENDING' where s.id.jobId=:jobId and"
          + " s.id.sectionKey='interview' and s.status='BLOCKED'")
  int unblockInterview(@Param("jobId") String jobId);

  @Transactional
  default void reset(String jobId, String key) {
    resetAt(jobId, key, Instant.now());
  }

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisSectionState s set"
          + " s.status='PENDING',s.attempts=0,s.errorMessage=null,s.nextRun=:now where"
          + " s.id.jobId=:jobId and s.id.sectionKey=:key")
  int resetAt(@Param("jobId") String jobId, @Param("key") String key, @Param("now") Instant now);

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisSectionState s set s.status='FAILED',s.errorMessage='작업이 중단됐어요. 이 항목을 다시"
          + " 분석해주세요.' where s.id.jobId=:jobId and s.status='RUNNING'")
  int failInterrupted(@Param("jobId") String jobId);
}
