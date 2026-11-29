package team.ft.reponote.image.repository;

import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import team.ft.reponote.common.error.Problem;
import team.ft.reponote.image.entity.Image;

@Transactional(readOnly = true)
public interface ImageRepository extends JpaRepository<Image, String> {
  @Query(
      "select i.id from Image i where i.userId=:userId and i.imageKind=:kind and ((:projectId is"
          + " null and i.projectId is null) or i.projectId=:projectId) order by i.createdAt"
          + " desc,i.id desc")
  List<String> latestIds(
      @Param("userId") long userId,
      @Param("projectId") String projectId,
      @Param("kind") String kind,
      org.springframework.data.domain.Pageable page);

  Optional<Image> findByIdAndUserId(String id, long userId);

  default Optional<String> findLatestId(long userId, String project, String kind) {
    // Scalar projection: listing cards never fetches image bytes.
    return latestIds(userId, project, kind, PageRequest.of(0, 1)).stream().findFirst();
  }

  default Map<String, Object> findOwned(long userId, String id) {
    return findByIdAndUserId(id, userId).orElseThrow(Problem::missing).toData();
  }

  @Transactional
  default void insert(
      String id,
      long userId,
      String projectId,
      String original,
      String type,
      int byteSize,
      int width,
      int height) {
    saveAndFlush(new Image(id, userId, projectId, original, type, byteSize, width, height));
  }
}
