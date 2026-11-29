package team.ft.reponote.project.repository;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import team.ft.reponote.common.error.Problem;
import team.ft.reponote.project.entity.Project;

public interface ProjectRepository extends JpaRepository<Project, String> {
  List<Project> findByUserIdOrderByCreatedAtDescIdAsc(long userId);
  List<Project> findByUserIdAndRepoNameContainingIgnoreCaseOrderByCreatedAtDescIdAsc(long userId, String keyword);
  Optional<Project> findByIdAndUserId(String id, long userId);
  Optional<Project> findByUserIdAndGithubId(long userId, long githubId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select p from Project p where p.id = :id and p.user.id = :userId")
  Optional<Project> lockByIdAndUserId(@Param("id") String id, @Param("userId") long userId);

  @Transactional(readOnly = true)
  default Map<String, Object> findOwned(long userId, String id) {
    return findByIdAndUserId(id, userId).orElseThrow(Problem::missing).toData();
  }

  @Transactional(readOnly = true)
  default List<Map<String, Object>> findAllOwned(long userId) {
    return findByUserIdOrderByCreatedAtDescIdAsc(userId).stream().map(Project::toData).toList();
  }

  @Transactional
  default Map<String, Object> lockOwned(long userId, String id) {
    return lockByIdAndUserId(id, userId).orElseThrow(Problem::missing).toData();
  }

  @Transactional(readOnly = true)
  default Map<String, Object> findDataById(String id) {
    return findById(id).orElseThrow(Problem::missing).toData();
  }

  @Transactional(readOnly = true)
  default Optional<String> findIdByGitHubId(long userId, long githubId) {
    return findByUserIdAndGithubId(userId, githubId).map(Project::getId);
  }
}
