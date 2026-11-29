package team.ft.reponote.analysis.repository;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import team.ft.reponote.analysis.entity.*;
import team.ft.reponote.common.error.Problem;

@Transactional(readOnly = true)
public interface AnalysisJobRepository extends JpaRepository<AnalysisJob, String> {
  @Query(
      "select new map(j.id as id,j.status as status,j.stage as stage,j.attempts as attempts,j.sha"
          + " as sha,j.errorCode as error_code,j.errorMessage as error_message) from AnalysisJob j"
          + " where j.projectId=:projectId order by j.createdAt desc,j.id desc")
  List<Map<String, Object>> latestRows(
      @Param("projectId") String projectId, org.springframework.data.domain.Pageable page);

  @Query(
      "select new map(j.id as id,j.projectId as project_id,j.status as status,j.stage as"
          + " stage,j.attempts as attempts,j.sha as sha,j.errorCode as error_code,j.errorMessage as"
          + " error_message) from AnalysisJob j join j.project p where j.id=:id and"
          + " p.user.id=:userId")
  List<Map<String, Object>> ownedRows(@Param("id") String id, @Param("userId") long userId);

  @Query("select j.id from AnalysisJob j where j.activeProject=:projectId")
  Optional<String> findActiveId(@Param("projectId") String projectId);

  Optional<AnalysisJob> findFirstByStatusAndNextRunLessThanEqualOrderByCreatedAtAscIdAsc(
      String status, Instant now);

  default Map<String, Object> findLatest(String projectId) {
    // Polling needs status only, not the stored repository snapshot.
    return latestRows(projectId, org.springframework.data.domain.PageRequest.of(0, 1)).stream()
        .findFirst()
        .orElse(Map.of());
  }

  default Map<String, Object> findOwned(long userId, String jobId) {
    return ownedRows(jobId, userId).stream().findFirst().orElseThrow(Problem::missing);
  }

  @Transactional
  default void insert(String id, String projectId) {
    saveAndFlush(new AnalysisJob(id, projectId));
  }

  @Transactional
  default void failExpired(Instant now) {
    failExpiredSections(now);
    failExpiredJobs(now);
  }

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisSectionState s set s.status='FAILED',s.errorMessage='작업이 중단됐어요. 이 항목을 다시"
          + " 분석해주세요.' where s.status='RUNNING' and s.id.jobId in (select j.id from AnalysisJob j"
          + " where j.status='RUNNING' and j.leaseUntil<:now)")
  int failExpiredSections(@Param("now") Instant now);

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisJob j set"
          + " j.status='FAILED',j.stage='실패',j.activeProject=null,j.claimToken=null,j.errorCode='LEASE_EXPIRED',j.errorMessage='서버가"
          + " 작업을 완료하지 못했어요. 다시 분석해주세요.' where j.status='RUNNING' and j.leaseUntil<:now")
  int failExpiredJobs(@Param("now") Instant now);

  default Optional<Map<String, Object>> findNextQueued(Instant now) {
    return findFirstByStatusAndNextRunLessThanEqualOrderByCreatedAtAscIdAsc("QUEUED", now)
        .map(AnalysisJob::toData);
  }

  @Transactional
  default boolean claim(String id, String claim, Instant now) {
    return claimQueued(id, claim, now, now.plusSeconds(600)) == 1;
  }

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisJob j set j.status='RUNNING',j.stage='레포"
          + " 수집',j.attempts=j.attempts+1,j.claimToken=:claim,j.leaseUntil=:lease,j.updatedAt=:now"
          + " where j.id=:id and j.status='QUEUED'")
  int claimQueued(
      @Param("id") String id,
      @Param("claim") String claim,
      @Param("now") Instant now,
      @Param("lease") Instant lease);

  @Transactional
  default boolean updateStage(String id, String claim, String stage) {
    Instant now = Instant.now();
    return updateClaimedStage(id, claim, stage, now, now.plusSeconds(600)) == 1;
  }

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisJob j set j.stage=:stage,j.updatedAt=:now,j.leaseUntil=:lease where j.id=:id"
          + " and j.claimToken=:claim and j.status='RUNNING'")
  int updateClaimedStage(
      @Param("id") String id,
      @Param("claim") String claim,
      @Param("stage") String stage,
      @Param("now") Instant now,
      @Param("lease") Instant lease);

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("update AnalysisJob j set j.sha=:sha where j.id=:id and j.claimToken=:claim")
  int pinSha(@Param("id") String id, @Param("claim") String claim, @Param("sha") String sha);

  @Transactional
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select j from AnalysisJob j where j.id=:id")
  Optional<AnalysisJob> lockEntity(@Param("id") String id);

  @Transactional
  default Map<String, Object> lockClaim(String id) {
    var row = lockEntity(id).orElseThrow(Problem::missing).toData();
    row.keySet().retainAll(Set.of("status", "claim_token"));
    return row;
  }

  @Transactional
  default Map<String, Object> lockJob(String id) {
    return lockEntity(id).orElseThrow(Problem::missing).toData();
  }

  @Transactional
  default void complete(String id, String sha) {
    completeAt(id, sha, Instant.now());
  }

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisJob j set"
          + " j.status='COMPLETED',j.stage='완료',j.activeProject=null,j.leaseUntil=null,j.sha=:sha,j.updatedAt=:now"
          + " where j.id=:id")
  int completeAt(@Param("id") String id, @Param("sha") String sha, @Param("now") Instant now);

  default int attempts(String id) {
    return findById(id).orElseThrow(Problem::missing).getAttempts();
  }

  @Transactional
  default void recordFailure(
      String id,
      String projectId,
      String claim,
      boolean retry,
      int attempts,
      String code,
      String message) {
    Instant now = Instant.now();
    recordClaimedFailure(
        id,
        claim,
        retry ? "QUEUED" : "FAILED",
        retry ? "재시도 대기" : "실패",
        code,
        message,
        now.plusSeconds(attempts * 30L),
        retry ? projectId : null,
        now);
  }

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisJob j set"
          + " j.status=:status,j.stage=:stage,j.errorCode=:code,j.errorMessage=:message,j.nextRun=:next,j.activeProject=:active,j.leaseUntil=null,j.claimToken=null,j.updatedAt=:now"
          + " where j.id=:id and j.claimToken=:claim and j.status='RUNNING'")
  int recordClaimedFailure(
      @Param("id") String id,
      @Param("claim") String claim,
      @Param("status") String status,
      @Param("stage") String stage,
      @Param("code") String code,
      @Param("message") String message,
      @Param("next") Instant next,
      @Param("active") String active,
      @Param("now") Instant now);

  default String snapshot(String id) {
    return findById(id).orElseThrow(Problem::missing).getSnapshot();
  }

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("update AnalysisJob j set j.snapshot=:snapshot where j.id=:id")
  int saveSnapshot(@Param("id") String id, @Param("snapshot") String snapshot);

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisJob j set j.status='QUEUED',j.stage='항목별 분석"
          + " 대기',j.claimToken=null,j.leaseUntil=null,j.nextRun=:next,j.errorCode=null,j.errorMessage=null"
          + " where j.id=:id")
  int release(@Param("id") String id, @Param("next") Instant next);

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisJob j set j.status='FAILED',j.stage='일부 항목"
          + " 실패',j.activeProject=null,j.claimToken=null,j.leaseUntil=null,j.errorCode='SECTION_FAILED',j.errorMessage='완료된"
          + " 항목은 저장됐어요. 실패한 항목만 다시 분석할 수 있어요.' where j.id=:id")
  int partialFailure(@Param("id") String id);

  @Transactional
  default void resume(String id, String projectId) {
    resumeAt(id, projectId, Instant.now());
  }

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      "update AnalysisJob j set j.status='QUEUED',j.stage='항목 재분석"
          + " 대기',j.activeProject=:projectId,j.nextRun=:now,j.errorCode=null,j.errorMessage=null"
          + " where j.id=:id")
  int resumeAt(
      @Param("id") String id, @Param("projectId") String projectId, @Param("now") Instant now);
}
