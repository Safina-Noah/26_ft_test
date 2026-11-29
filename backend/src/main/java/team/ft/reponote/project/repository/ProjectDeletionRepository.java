package team.ft.reponote.project.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

// Analysis/image storage remains JDBC; cleanup participates in the surrounding JPA transaction.
@Repository
public class ProjectDeletionRepository {
  private final JdbcTemplate db;
  public ProjectDeletionRepository(JdbcTemplate db) { this.db = db; }

  public void deleteDependents(String id) {
    db.update("DELETE FROM image_contents WHERE image_id IN (SELECT id FROM images WHERE project_id=?)", id);
    db.update("DELETE FROM images WHERE project_id=?", id);
    db.update("DELETE FROM feature_writings WHERE analysis_id IN (SELECT id FROM project_analyses WHERE project_id=?)", id);
    db.update("DELETE FROM project_analyses WHERE project_id=?", id);
    db.update("DELETE FROM analysis_sections WHERE job_id IN (SELECT id FROM analysis_jobs WHERE project_id=?)", id);
    db.update("DELETE FROM analysis_jobs WHERE project_id=?", id);
  }
}
