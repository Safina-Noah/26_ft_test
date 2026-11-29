package team.ft.reponote.image.entity;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "image_contents")
public class ImageContent {
  @Id
  @Column(name = "image_id", length = 36)
  private String id;

  @Lob
  @Column(name = "bytes", nullable = false, columnDefinition = "LONGBLOB")
  private byte[] bytes;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "image_id", insertable = false, updatable = false)
  private team.ft.reponote.image.entity.Image image;

  protected ImageContent() {}

  public ImageContent(String id, byte[] bytes) {
    this.id = id;
    this.bytes = bytes;
  }

  public byte[] getBytes() {
    return bytes;
  }

  public Map<String, Object> toData() {
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("image_id", id);
    data.put("bytes", bytes);
    return data;
  }
}
