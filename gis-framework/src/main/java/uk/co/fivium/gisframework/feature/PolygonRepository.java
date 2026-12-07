package uk.co.fivium.gisframework.feature;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
interface PolygonRepository extends ListCrudRepository<Polygon, UUID> {

  List<Polygon> findAllByFeatureIn(Collection<Feature> features);

  List<Polygon> findAllByFeature(Feature feature);

  void deleteAllByFeatureIn(Collection<Feature> features);

  /**
   * Deletes every polygon in a single statement.
   *
   * @deprecated This is intended for the GIS migration only.
   */
  @Deprecated(forRemoval = true)
  @Modifying
  @Query("DELETE FROM Polygon")
  void deleteAllInBulk();
}
