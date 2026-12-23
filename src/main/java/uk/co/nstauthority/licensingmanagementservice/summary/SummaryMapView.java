package uk.co.nstauthority.licensingmanagementservice.summary;

import jakarta.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * A map of the given features, rendered with its textual description beside it. The features are fetched by the browser
 * from the GIS REST endpoints, so only their ids and the coordinate system they are drawn in are needed here.
 *
 * @param featureIds The features to draw.
 * @param srsWkid The well-known id of the features' coordinate system, from
 *     {@link uk.co.fivium.gisframework.feature.CoordinateSystemUtils#getWkid}.
 * @param describedFeatureId the feature to describe, or null to describe all supplied features.
 * @param removedFeatureIds Features drawn as dashed outlines only, e.g. areas surrendered.
 */
public record SummaryMapView(
    List<UUID> featureIds,
    int srsWkid,
    @Nullable UUID describedFeatureId,
    List<UUID> removedFeatureIds
) {
  public SummaryMapView(List<UUID> featureIds, int srsWkid) {
    this(featureIds, srsWkid, null, List.of());
  }

  public SummaryMapView(List<UUID> featureIds, int srsWkid, @Nullable UUID describedFeatureId) {
    this(featureIds, srsWkid, describedFeatureId, List.of());
  }

  public SummaryMapView(List<UUID> featureIds, int srsWkid, List<UUID> removedFeatureIds) {
    this(featureIds, srsWkid, null, removedFeatureIds);
  }
}
