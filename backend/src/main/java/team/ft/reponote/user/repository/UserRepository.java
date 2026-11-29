package team.ft.reponote.user.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import team.ft.reponote.common.error.Problem;
import team.ft.reponote.user.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
  Optional<User> findByGithubId(long githubId);

  @Transactional(readOnly = true)
  default Map<String, Object> findDataById(long id) {
    return findById(id).orElseThrow(Problem::missing).toData();
  }

  // Atomic OAuth upsert preserves concurrent login and existing profile settings.
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = """
      INSERT INTO users(github_id,login,nickname,avatar_url,access_token,refresh_token,token_expires_at)
      VALUES(:githubId,:login,:login,:avatar,:access,:refresh,:expires)
      ON DUPLICATE KEY UPDATE login=VALUES(login),avatar_url=VALUES(avatar_url),
      access_token=VALUES(access_token),refresh_token=VALUES(refresh_token),
      token_expires_at=VALUES(token_expires_at)
      """, nativeQuery = true)
  void upsertLogin(@Param("githubId") long githubId, @Param("login") String login,
      @Param("avatar") String avatar, @Param("access") String access,
      @Param("refresh") String refresh, @Param("expires") Timestamp expires);

  @Transactional
  default long login(long githubId, String login, String avatar, String access,
      String refresh, Instant expires) {
    upsertLogin(githubId, login, avatar, access, refresh,
        expires == null ? null : Timestamp.from(expires));
    return findByGithubId(githubId).orElseThrow(Problem::missing).getId();
  }

  @Transactional
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("update User u set u.nickname = :nickname, u.profileReady = true where u.id = :id")
  void updateProfile(@Param("id") long id, @Param("nickname") String nickname);
}
