package team.ft.reponote.project;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import team.ft.reponote.analysis.worker.AnalysisWorker;
import team.ft.reponote.auth.service.TokenCipher;
import team.ft.reponote.common.json.Json;
import team.ft.reponote.github.client.GitHubClient;
import team.ft.reponote.project.repository.ProjectRepository;
import team.ft.reponote.project.service.ProjectRegistrationService;
import team.ft.reponote.project.service.ProjectService;
import team.ft.reponote.user.repository.UserRepository;

@SpringBootTest(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:projectcrud;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "app.token-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="
    })
@AutoConfigureMockMvc
class ProjectCrudIntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired UserRepository users;
  @Autowired ProjectRepository projects;
  @Autowired ProjectRegistrationService registrations;
  @Autowired ProjectService service;
  @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
  @Autowired team.ft.reponote.analysis.repository.AnalysisJobRepository jobs;
  @Autowired team.ft.reponote.image.repository.ImageRepository images;
  @Autowired team.ft.reponote.image.repository.ImageContentRepository contents;
  @Autowired jakarta.persistence.EntityManagerFactory entityManagers;
  @Autowired TokenCipher cipher;
  @Autowired Json json;
  @Autowired JdbcTemplate db;
  @Autowired org.springframework.session.SessionRepository sessions;
  @MockitoBean AnalysisWorker worker;
  @MockitoBean GitHubClient github;

  long account() {
    return users.login(
        Math.abs(UUID.randomUUID().getMostSignificantBits() >> 1),
        "developer",
        "https://example.com/avatar",
        cipher.encrypt("test-token"),
        null,
        null);
  }

  Cookie session(long id) {
    org.springframework.session.Session session =
        (org.springframework.session.Session) sessions.createSession();
    session.setAttribute("userId", id);
    var context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(
        new UsernamePasswordAuthenticationToken(
            "test", "unused", List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    session.setAttribute("SPRING_SECURITY_CONTEXT", context);
    sessions.save(session);
    return new Cookie(
        "SESSION",
        Base64.getEncoder().encodeToString(session.getId().getBytes(StandardCharsets.UTF_8)));
  }

  JsonNode repo() {
    return json.read(
        """
        {"id":12,"owner":{"login":"owner","type":"User"},"name":"RepoNote",
         "description":"original","default_branch":"main"}
        """);
  }

  String project(long owner) {
    return registrations.register(owner, repo());
  }

  void finish(String id) {
    db.update(
        "UPDATE analysis_jobs SET status='COMPLETED',active_project=NULL WHERE project_id=?", id);
  }

  @Test
  void createReadSearchUpdateDeleteWithAuthentication() throws Exception {
    long owner = account();
    Cookie cookie = session(owner);
    when(github.repositories(owner)).thenReturn(List.of(repo()));
    when(github.repo(owner, "owner", "RepoNote")).thenReturn(repo());
    String result =
        mvc.perform(
                post("/api/projects")
                    .cookie(cookie)
                    .with(csrf())
                    .contentType("application/json")
                    .content("{\"owner\":\"owner\",\"name\":\"RepoNote\"}"))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.repositoryUrl").value("https://github.com/owner/RepoNote"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String id = json.read(result).path("id").asText();
    mvc.perform(get("/api/projects/{id}", id).cookie(cookie))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.title").value("RepoNote"))
        .andExpect(jsonPath("$.accessToken").doesNotExist())
        .andExpect(jsonPath("$.user").doesNotExist());
    mvc.perform(get("/api/projects").cookie(cookie).param("keyword", "rEpOn"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].job.status").value("QUEUED"));
    mvc.perform(get("/api/projects").cookie(cookie).param("keyword", "not-found"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));
    mvc.perform(
            put("/api/projects/{id}", id)
                .cookie(cookie)
                .with(csrf())
                .contentType("application/json")
                .content("{\"description\":\"updated description\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.description").value("updated description"));
    assertThat(db.queryForObject("SELECT description FROM projects WHERE id=?", String.class, id))
        .isEqualTo("updated description");
    mvc.perform(delete("/api/projects/{id}", id).cookie(cookie).with(csrf()))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("PROJECT_BUSY"));
    finish(id);
    mvc.perform(delete("/api/projects/{id}", id).cookie(cookie).with(csrf()))
        .andExpect(status().isNoContent());
    mvc.perform(get("/api/projects/{id}", id).cookie(cookie)).andExpect(status().isNotFound());
    assertThat(projects.existsById(id)).isFalse();
  }

  @Test
  void ownershipValidationAndCsrfProtectEveryMutation() throws Exception {
    long owner = account(), other = account();
    String id = project(owner);
    Cookie ownerSession = session(owner), otherSession = session(other);
    mvc.perform(get("/api/projects/{id}", id)).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/projects/{id}", id).cookie(otherSession))
        .andExpect(status().isNotFound());
    mvc.perform(get("/api/projects").cookie(otherSession).param("keyword", "RepoNote"))
        .andExpect(jsonPath("$.length()").value(0));
    mvc.perform(
            put("/api/projects/{id}", id)
                .cookie(otherSession)
                .with(csrf())
                .contentType("application/json")
                .content("{\"description\":\"stolen\"}"))
        .andExpect(status().isNotFound());
    mvc.perform(delete("/api/projects/{id}", id).cookie(otherSession).with(csrf()))
        .andExpect(status().isNotFound());
    mvc.perform(
            put("/api/projects/{id}", id)
                .cookie(ownerSession)
                .contentType("application/json")
                .content("{\"description\":\"no token\"}"))
        .andExpect(status().isForbidden());
    mvc.perform(delete("/api/projects/{id}", id).cookie(ownerSession))
        .andExpect(status().isForbidden());
    mvc.perform(
            put("/api/projects/{id}", id)
                .cookie(ownerSession)
                .with(csrf())
                .contentType("application/json")
                .content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors.description").exists());
    mvc.perform(
            post("/api/projects")
                .cookie(ownerSession)
                .with(csrf())
                .contentType("application/json")
                .content("{\"owner\":\" \",\"name\":\"../invalid\"}"))
        .andExpect(status().isBadRequest());
    assertThat(db.queryForObject("SELECT description FROM projects WHERE id=?", String.class, id))
        .isEqualTo("original");
  }

  @Test
  void deletionCleansAllDependentTablesAndPreservesOtherProjects() throws Exception {
    long owner = account();
    String id = project(owner), otherId = project(account());
    finish(id);
    String job =
        db.queryForObject("SELECT id FROM analysis_jobs WHERE project_id=?", String.class, id);
    db.update("INSERT INTO analysis_sections(job_id,section_key) VALUES(?,'overview')", job);
    db.update(
        "INSERT INTO"
            + " project_analyses(id,project_id,job_id,commit_sha,schema_version,payload,sources,coverage,languages)"
            + " VALUES(?,?,?,?,?,'{}','[]','{}','{}')",
        id,
        id,
        job,
        "sha",
        "1");
    db.update(
        "INSERT INTO feature_writings(analysis_id,feature_id,note) VALUES(?,'feature','my note')",
        id);
    db.update(
        "INSERT INTO"
            + " images(id,user_id,project_id,image_kind,original_name,content_type,byte_size,width_px,height_px)"
            + " VALUES(?,?,?,'project','test.png','image/png',1,1,1)",
        id,
        owner,
        id);
    db.update("INSERT INTO image_contents(image_id,bytes) VALUES(?,?)", id, new byte[] {1});
    mvc.perform(delete("/api/projects/{id}", id).cookie(session(owner)).with(csrf()))
        .andExpect(status().isNoContent());
    assertThat(projects.existsById(id)).isFalse();
    assertThat(projects.existsById(otherId)).isTrue();
    assertThat(users.existsById(owner)).isTrue();
    for (String table : List.of("analysis_jobs", "project_analyses", "images"))
      assertThat(
              db.queryForObject(
                  "SELECT COUNT(*) FROM " + table + " WHERE project_id=?", Long.class, id))
          .isZero();
    assertThat(
            db.queryForObject(
                "SELECT COUNT(*) FROM image_contents WHERE image_id=?", Long.class, id))
        .isZero();
    assertThat(
            db.queryForObject(
                "SELECT COUNT(*) FROM feature_writings WHERE analysis_id=?", Long.class, id))
        .isZero();
    assertThat(
            db.queryForObject(
                "SELECT COUNT(*) FROM analysis_sections WHERE job_id=?", Long.class, job))
        .isZero();
  }

  @Test
  void failedTransactionRollsBackCascadingProjectDeletion() {
    long owner = account();
    String id = project(owner);
    finish(id);
    var transaction = new org.springframework.transaction.support.TransactionTemplate(transactions);
    assertThatThrownBy(
            () ->
                transaction.executeWithoutResult(
                    status -> {
                      service.delete(owner, id);
                      assertThat(
                              db.queryForObject(
                                  "SELECT COUNT(*) FROM analysis_jobs WHERE project_id=?",
                                  Long.class,
                                  id))
                          .isZero();
                      throw new IllegalStateException("simulated failure before commit");
                    }))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("before commit");
    assertThat(projects.existsById(id)).isTrue();
    assertThat(
            db.queryForObject(
                "SELECT COUNT(*) FROM analysis_jobs WHERE project_id=?", Long.class, id))
        .isEqualTo(1);
  }

  @Test
  void concurrentJpaClaimsHaveOneWinnerAndRejectOldClaimTokens() throws Exception {
    String id = project(account());
    String jobId =
        db.queryForObject("SELECT id FROM analysis_jobs WHERE project_id=?", String.class, id);
    var now = java.time.Instant.now();
    try (var executor = java.util.concurrent.Executors.newFixedThreadPool(4)) {
      var attempts = new ArrayList<java.util.concurrent.Future<Boolean>>();
      for (int i = 0; i < 8; i++) {
        String token = "claim-" + i;
        attempts.add(executor.submit(() -> jobs.claim(jobId, token, now)));
      }
      int winners = 0;
      for (var attempt : attempts)
        if (attempt.get(10, java.util.concurrent.TimeUnit.SECONDS)) winners++;
      assertThat(winners).isEqualTo(1);
    }
    String winner =
        db.queryForObject("SELECT claim_token FROM analysis_jobs WHERE id=?", String.class, jobId);
    assertThat(jobs.updateStage(jobId, "stale-claim", "invalid stage")).isFalse();
    jobs.recordFailure(jobId, id, "stale-claim", false, 1, "INVALID", "must not overwrite");
    assertThat(jobs.updateStage(jobId, winner, "valid stage")).isTrue();
    assertThat(jobs.attempts(jobId)).isEqualTo(1);
    assertThat(jobs.findLatest(id))
        .containsEntry("status", "RUNNING")
        .containsEntry("stage", "valid stage");
  }

  @Test
  void imageIdProjectionDoesNotLoadBinaryEntities() {
    long owner = account();
    String imageId = UUID.randomUUID().toString();
    images.insert(imageId, owner, null, "avatar.png", "image/png", 3, 1, 1);
    contents.insert(imageId, new byte[] {1, 2, 3});
    var statistics = entityManagers.unwrap(org.hibernate.SessionFactory.class).getStatistics();
    boolean previous = statistics.isStatisticsEnabled();
    statistics.setStatisticsEnabled(true);
    statistics.clear();
    try {
      assertThat(images.findLatestId(owner, null, "profile")).contains(imageId);
      assertThat(statistics.getEntityLoadCount()).isZero();
      assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    } finally {
      statistics.setStatisticsEnabled(previous);
    }
    assertThat(contents.findByImageId(imageId)).containsExactly(1, 2, 3);
  }

  @Test
  void cascadingDeletionPreservesProfileImageAndItsBytes() {
    long owner = account();
    String id = project(owner);
    String avatarId = UUID.randomUUID().toString();
    images.insert(avatarId, owner, null, "avatar.png", "image/png", 1, 1, 1);
    contents.insert(avatarId, new byte[] {7});
    finish(id);
    service.delete(owner, id);
    assertThat(images.findLatestId(owner, null, "profile")).contains(avatarId);
    assertThat(contents.findByImageId(avatarId)).containsExactly(7);
    assertThat(users.existsById(owner)).isTrue();
  }

  @Test
  void batchImportAndOauthUpsertRemainCompatible() throws Exception {
    long owner = account();
    when(github.repositories(owner)).thenReturn(List.of(repo()));
    when(github.repo(owner, "owner", "RepoNote")).thenReturn(repo());
    mvc.perform(
            post("/api/projects/import")
                .cookie(session(owner))
                .with(csrf())
                .contentType("application/json")
                .content("{\"repositories\":[{\"owner\":\"owner\",\"name\":\"RepoNote\"}]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.projectIds.length()").value(1));
    var before = users.findDataById(owner);
    users.updateProfile(owner, "My nickname");
    long sameId =
        users.login(
            ((Number) before.get("github_id")).longValue(),
            "new-login",
            null,
            cipher.encrypt("new-token"),
            null,
            null);
    assertThat(sameId).isEqualTo(owner);
    assertThat(users.findDataById(owner))
        .containsEntry("nickname", "My nickname")
        .containsEntry("profile_ready", true)
        .containsEntry("login", "new-login");
  }

  @Test
  void swaggerIsAccessibleAndDocumentsCrudWithoutExposingCredentials() throws Exception {
    mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    mvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.servers[0].url").value("/"))
        .andExpect(jsonPath("$.paths['/api/projects'].post.responses['201']").exists())
        .andExpect(jsonPath("$.paths['/api/projects/{id}'].get").exists())
        .andExpect(jsonPath("$.paths['/api/projects/{id}'].put").exists())
        .andExpect(jsonPath("$.paths['/api/projects/{id}'].delete.responses['204']").exists())
        .andExpect(jsonPath("$.components.schemas.User").doesNotExist());
  }
}
