package team.ft.reponote.user.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "users")
public class User {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @Column(name = "github_id", nullable = false, unique = true)
  private long githubId;
  @Column(nullable = false, length = 100)
  private String login;
  @Column(nullable = false, length = 100)
  private String nickname;
  @Column(name = "avatar_url", length = 1000)
  private String avatarUrl;
  @Column(name = "profile_ready", nullable = false)
  private boolean profileReady;
  @Column(name = "access_token", nullable = false, columnDefinition = "TEXT")
  private String accessToken;
  @Column(name = "refresh_token", columnDefinition = "TEXT")
  private String refreshToken;
  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "token_expires_at")
  private Instant tokenExpiresAt;
  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
  private Instant createdAt;

  protected User() {}
  public Long getId() { return id; }

  // Compatibility boundary for OAuth/GitHub services. Never return this map to HTTP.
  public Map<String, Object> toData() {
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("id", id);
    data.put("github_id", githubId);
    data.put("login", login);
    data.put("nickname", nickname);
    data.put("avatar_url", avatarUrl);
    data.put("profile_ready", profileReady);
    data.put("access_token", accessToken);
    data.put("refresh_token", refreshToken);
    data.put("token_expires_at", tokenExpiresAt == null ? null : Timestamp.from(tokenExpiresAt));
    data.put("created_at", createdAt == null ? null : Timestamp.from(createdAt));
    return data;
  }
}
