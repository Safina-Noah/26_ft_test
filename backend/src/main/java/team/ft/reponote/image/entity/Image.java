package team.ft.reponote.image.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "images")
public class Image {
  @Id
  @Column(name = "id", length = 36)
  private String id;

  @Column(name = "user_id", nullable = false)
  private long userId;

  @Column(name = "project_id", length = 36)
  private String projectId;

  @Column(name = "image_kind", nullable = false, length = 20)
  private String imageKind;

  @Column(name = "original_name", nullable = false, length = 240)
  private String originalName;

  @Column(name = "content_type", nullable = false, length = 50)
  private String contentType;

  @Column(name = "byte_size", nullable = false)
  private long byteSize;

  @Column(name = "width_px", nullable = false)
  private int widthPx;

  @Column(name = "height_px", nullable = false)
  private int heightPx;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", insertable = false, updatable = false)
  private team.ft.reponote.user.entity.User user;

  @ManyToOne(fetch = FetchType.LAZY, optional = true)
  @JoinColumn(name = "project_id", insertable = false, updatable = false)
  private team.ft.reponote.project.entity.Project project;

  @OneToOne(mappedBy = "image", cascade = CascadeType.REMOVE, fetch = FetchType.LAZY)
  private ImageContent content;

  protected Image() {}

  public Image(
      String id,
      long userId,
      String projectId,
      String original,
      String type,
      int size,
      int width,
      int height) {
    this.id = id;
    this.userId = userId;
    this.projectId = projectId;
    this.imageKind = projectId == null ? "profile" : "project";
    this.originalName = original;
    this.contentType = type;
    this.byteSize = size;
    this.widthPx = width;
    this.heightPx = height;
  }

  public String getId() {
    return id;
  }

  public Map<String, Object> toData() {
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("id", id);
    data.put("user_id", userId);
    data.put("project_id", projectId);
    data.put("image_kind", imageKind);
    data.put("original_name", originalName);
    data.put("content_type", contentType);
    data.put("byte_size", byteSize);
    data.put("width_px", widthPx);
    data.put("height_px", heightPx);
    data.put("created_at", createdAt == null ? null : Timestamp.from(createdAt));
    return data;
  }
}
