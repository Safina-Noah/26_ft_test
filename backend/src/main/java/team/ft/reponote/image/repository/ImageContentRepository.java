package team.ft.reponote.image.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import team.ft.reponote.common.error.Problem;
import team.ft.reponote.image.entity.ImageContent;

@Transactional(readOnly = true)
public interface ImageContentRepository extends JpaRepository<ImageContent, String> {
  @Transactional
  default void insert(String id, byte[] bytes) {
    saveAndFlush(new ImageContent(id, bytes));
  }

  default byte[] findByImageId(String id) {
    return findById(id).orElseThrow(Problem::missing).getBytes();
  }
}
