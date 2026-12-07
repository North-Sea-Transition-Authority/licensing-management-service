package uk.co.fivium.gisframework.feature;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
interface LineRepository extends ListCrudRepository<Line, UUID> {

  @EntityGraph(
      type = EntityGraph.EntityGraphType.LOAD,
      attributePaths = {"polygon", "polygon.feature", "polygon.feature.parentFeature"}
  )
  List<Line> findAllByPolygon_FeatureIn(Collection<Feature> features);

  List<Line> findAllByPolygon_Feature_LegacyIdIn(Collection<Integer> legacyFeatureId);

  @EntityGraph(
      type = EntityGraph.EntityGraphType.LOAD,
      attributePaths = {"polygon", "polygon.feature", "polygon.feature.parentFeature"}
  )
  List<Line> findAllByPolygon_Feature(Feature feature);

  List<Line> findAllByPolygonIn(Collection<Polygon> polygons);

  void deleteAllByPolygon_FeatureIn(Collection<Feature> features);

  /**
   * Deletes every line in a single statement.
   *
   * @deprecated This is intended for the GIS migration only.
   */
  @Deprecated(forRemoval = true)
  @Modifying
  @Query("DELETE FROM Line")
  void deleteAllInBulk();
}
