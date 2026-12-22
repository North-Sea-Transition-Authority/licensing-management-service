package uk.co.fivium.gisframework.grpc;

import com.esri.core.geometry.Point;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import uk.co.fivium.gisframework.feature.CoordinateSystemUtils;
import uk.co.fivium.gisframework.feature.EntityBackedFeature;
import uk.co.fivium.gisframework.feature.Line;
import uk.co.fivium.gisframework.feature.LineUtils;
import uk.co.fivium.gisframework.feature.Polygon;
import uk.co.fivium.gisframework.migration.MigrationResponseDto;
import uk.co.fivium.gisframework.migration.oracle.OracleBoundaryLineWithRing;
import uk.co.fivium.gisframework.operator.LineWithStartEndPoints;
import uk.co.fivium.grpc.gis.ArcGisServiceGrpc;
import uk.co.fivium.grpc.gis.BlockAndSubareaValidationRequest;
import uk.co.fivium.grpc.gis.BuildFeaturePolygonsRequest;
import uk.co.fivium.grpc.gis.BuildPolygonRequest;
import uk.co.fivium.grpc.gis.CalculateAreaRequest;
import uk.co.fivium.grpc.gis.ChildLineMatch;
import uk.co.fivium.grpc.gis.Coordinate;
import uk.co.fivium.grpc.gis.CoordinateSystem;
import uk.co.fivium.grpc.gis.CoordinatesToPolylineRequest;
import uk.co.fivium.grpc.gis.CropToBoundaryRequest;
import uk.co.fivium.grpc.gis.EqualPolygonGroup;
import uk.co.fivium.grpc.gis.EsriJsonLineWithNavigationAndId;
import uk.co.fivium.grpc.gis.EsriJsonPolygonLineWrappers;
import uk.co.fivium.grpc.gis.EsriJsonPolygonLines;
import uk.co.fivium.grpc.gis.EsriJsonPolygonWithId;
import uk.co.fivium.grpc.gis.ExplodePolygonRequest;
import uk.co.fivium.grpc.gis.FeatureCropResult;
import uk.co.fivium.grpc.gis.FeaturePolygons;
import uk.co.fivium.grpc.gis.FeaturePolylines;
import uk.co.fivium.grpc.gis.Find2dOverlappingFeaturesRequest;
import uk.co.fivium.grpc.gis.FindCrossingLinesRequest;
import uk.co.fivium.grpc.gis.FindNorthwestMostLineRequest;
import uk.co.fivium.grpc.gis.FindParentLinesRequest;
import uk.co.fivium.grpc.gis.GeneralizePolygonRequest;
import uk.co.fivium.grpc.gis.GeoJsonLineWrapper;
import uk.co.fivium.grpc.gis.GetLineStartAndEndPointsRequest;
import uk.co.fivium.grpc.gis.GroupEqualPolygonsRequest;
import uk.co.fivium.grpc.gis.LineNavigationType;
import uk.co.fivium.grpc.gis.LineWithId;
import uk.co.fivium.grpc.gis.LineWithNavigationType;
import uk.co.fivium.grpc.gis.MergeAndGeneralizeLinesRequest;
import uk.co.fivium.grpc.gis.MergePolygonsRequest;
import uk.co.fivium.grpc.gis.MigrateBlockOrSubAreaRequest;
import uk.co.fivium.grpc.gis.MigrateBlockOrSubAreaResponse;
import uk.co.fivium.grpc.gis.MigrateReferenceBlockRequest;
import uk.co.fivium.grpc.gis.MigrateReferenceBlockResponse;
import uk.co.fivium.grpc.gis.MultiPartToSinglePartRequest;
import uk.co.fivium.grpc.gis.ParentLine;
import uk.co.fivium.grpc.gis.PolygonContainsRequest;
import uk.co.fivium.grpc.gis.PolygonCropResult;
import uk.co.fivium.grpc.gis.PolygonLinesWithNavigationType;
import uk.co.fivium.grpc.gis.PolygonPolylines;
import uk.co.fivium.grpc.gis.ReferenceBlockValidationRequest;
import uk.co.fivium.grpc.gis.SplitPolygonRequest;
import uk.co.fivium.grpc.gis.TopologicallyEqualValidationRequest;
import uk.co.fivium.grpc.gis.UnionPolygonsRequest;
import uk.co.fivium.grpc.gis.UnionPolygonsResponse;
import uk.co.fivium.grpc.gis.ValidatePolygonReconstructionFromPolylinesRequest;
import uk.co.fivium.grpc.gis.ValidationResponse;

@Service
public class GrpcClientService {

  private final ArcGisServiceGrpc.ArcGisServiceBlockingStub arcgisClient;

  public GrpcClientService(ArcGisServiceGrpc.ArcGisServiceBlockingStub arcgisClient) {
    this.arcgisClient = arcgisClient;
  }

  /**
   * Split a polygon using a cutter line.
   *
   * @param esriJsonPolygon    The polygon to split.
   * @param esriJsonCutterLine The cutter line.
   * @return A list of output EsriJSON polygons.
   */
  public List<String> splitPolygon(String esriJsonPolygon,
                                   String esriJsonCutterLine) {
    var request = SplitPolygonRequest.newBuilder()
        .setEsriJsonPolygonTarget(esriJsonPolygon)
        .setEsriJsonLineCutter(esriJsonCutterLine)
        .build();

    var response = arcgisClient.splitPolygon(request);
    return response.getOutputPolygonEsriJsonsList();
  }

  /**
   * Takes a list of polylines EsriJSON and combines them into a polygon using the arcgis js sdk.
   *
   * @param esriJsonPolylines An ordered list of EsriJSON polylines. Must be sorted by their ring connection order.
   * @param coordinateSystem  The coordinate system of the polylines. Must be the same for all polylines.
   * @param projectToWgs84 True if the constructed polygon should be projected to WGS84.
   * @return EsriJSON of the built polygon as a string.
   */
  public String buildPolygon(List<String> esriJsonPolylines,
                             CoordinateSystem coordinateSystem,
                             boolean projectToWgs84) {
    var request = BuildPolygonRequest.newBuilder()
        .addAllEsriJsonPolylines(esriJsonPolylines)
        .setCoordinateSystemWkid(CoordinateSystemUtils.getWkid(coordinateSystem))
        .setProjectToWgs84(projectToWgs84)
        .build();

    var response = arcgisClient.buildPolygon(request);
    return response.getPolygonEsriJson();
  }

  /**
   * Explode a polygon into its constituent lines.
   *
   * @param polygonEsriJson The EsriJSON of the polygon to explode.
   * @return A list of EsriJSON lines that make up the polygon.
   */
  public List<String> explodePolygon(String polygonEsriJson) {
    var request = ExplodePolygonRequest.newBuilder()
        .setEsriJsonPolygon(polygonEsriJson)
        .build();

    var response = arcgisClient.explodePolygon(request);
    return response.getEsriJsonLinesList();
  }

  /**
   * Find the parent line for a list of child lines.
   * If multiple child lines share the same parent line, they are merged into a single polyline if they form a
   * continuous line.
   *
   * @param parentLines       The list of potential parent lines to match against.
   * @param childLineEsriJson The list of child lines to match against the parent lines.
   * @return A record containing the mapping of child lines to their parent lines and orphaned child lines.
   */
  public FindParentLineResponse findParentLines(List<Line> parentLines,
                                                List<String> childLineEsriJson) {
    return requestParentLines(
        parentLines.stream()
            .map(parentLine -> ParentLine.newBuilder()
                .setId(parentLine.getId().toString())
                .setEsriJsonPolyline(parentLine.getEsriJson())
                .build())
            .toList(),
        childLineEsriJson
    );
  }

  /**
   * Find the parent line for a list of child lines, where multiple parent lines may share an id.
   * If multiple child lines share the same parent line id, they are merged into a single polyline if they form a
   * continuous line.
   *
   * @param parentEsriJsonToId The EsriJSON of each potential parent line to the id it is matched under.
   * @param childLineEsriJson  The list of child lines to match against the parent lines.
   * @return A record containing the mapping of child lines to their parent ids and orphaned child lines.
   */
  public FindParentLineResponse findParentLines(Map<String, UUID> parentEsriJsonToId,
                                                List<String> childLineEsriJson) {
    return requestParentLines(
        parentEsriJsonToId.entrySet().stream()
            .map(parentEsriJsonAndId -> ParentLine.newBuilder()
                .setId(parentEsriJsonAndId.getValue().toString())
                .setEsriJsonPolyline(parentEsriJsonAndId.getKey())
                .build())
            .toList(),
        childLineEsriJson
    );
  }

  private FindParentLineResponse requestParentLines(List<ParentLine> parentLines,
                                                    List<String> childLineEsriJson) {
    var requestBuilder = FindParentLinesRequest.newBuilder()
        .addAllParentLines(parentLines)
        .addAllChildrenEsriJsonPolylines(childLineEsriJson);

    var response = arcgisClient.findParentLines(requestBuilder.build());

    Map<String, UUID> polylineToParentLineId = new HashMap<>();
    for (ChildLineMatch childLineMatch : response.getLinesWithParentMatchList()) {
      polylineToParentLineId.put(childLineMatch.getChildEsriJsonPolyline(),
          UUID.fromString(childLineMatch.getParentId()));
    }

    return new FindParentLineResponse(polylineToParentLineId, response.getOrphanedChildrenEsriJsonPolylinesList());
  }


  /**
   * Validate that a polygon can be reconstructed from a list of lines.
   * @param lines the lines to validate.
   * @param originalPolygonEsriJson the EsriJSON of the original polygon.
   * @return true if the polygon can be reconstructed from the lines, false otherwise.
   */
  public boolean validatePolygonReconstructionFromPolylines(List<Line> lines, String originalPolygonEsriJson) {
    var request = ValidatePolygonReconstructionFromPolylinesRequest.newBuilder()
        .addAllEsriJsonPolylines(lines.stream().map(Line::getEsriJson).toList())
        .setOriginalPolygonEsriJson(originalPolygonEsriJson)
        .build();

    var response = arcgisClient.validatePolygonReconstructionFromPolylines(request);
    return response.getIsValid();
  }

  /**
   * Merge 2 polygons using the ArcGis JS unionOperator.
   * @param polygon1 EsriJson polygon to union
   * @param polygon2 EsriJson polygon to union
   * @return The merged polygon esriJson
   */
  public String mergePolygons(String polygon1, String polygon2) {
    var request = MergePolygonsRequest.newBuilder()
        .setInputPolygon1(polygon1)
        .setInputPolygon2(polygon2)
        .build();

    var response = arcgisClient.mergePolygons(request);
    return response.getResultPolygon();
  }

  /**
   * Split a polygon with multiple parts into single part polygons. Each clockwise
   * outer ring becomes one polygon preserving its anti-clockwise holes.
   * @param polygon EsriJson polygon (possibly multipart)
   * @return EsriJson list of each disjoint single part polygon.
   */
  public List<String> multiPartToSinglePart(String polygon) {
    var request = MultiPartToSinglePartRequest.newBuilder()
        .setInputPolygon(polygon)
        .build();

    var response = arcgisClient.multiPartToSinglePart(request);
    return response.getSinglePartPolygonsList();
  }

  /**
   * Remove redundant vertices on a polygon using the ArcGis generalizeOperator.
   * @param polygon Polygon to generalise as EsriJson.
   * @return Generalized polygon as EsriJson.
   */
  public String generalizePolygon(String polygon) {
    var request = GeneralizePolygonRequest.newBuilder()
        .setEsriPolygon(polygon)
        .build();
    var response = arcgisClient.generalizePolygon(request);
    return response.getEsriPolygon();
  }

  /**
   * Merge multiple polylines into a single line.
   * The resulting line is generalised to remove redundant vertices.
   */
  public String mergeAndGeneralizeLines(List<String> polylinesEsriJson) {
    var request = MergeAndGeneralizeLinesRequest.newBuilder()
        .addAllEsriPolylines(polylinesEsriJson)
        .build();
    var response = arcgisClient.mergeAndGeneralizeLines(request);
    return response.getEsriPolyline();
  }

  public MigrationResponseDto migrateBlockOrSubarea(
      List<OracleBoundaryLineWithRing> linesWithRing,
      CoordinateSystem coordinateSystem,
      List<String> parentLines,
      Integer childShapeId,
      boolean shouldEnforceTolerance
  ) {
    var requestBuilder = MigrateBlockOrSubAreaRequest.newBuilder()
        .setCoordinateSystem(coordinateSystem)
        .addAllParentLineEsriJsonStrings(parentLines)
        .setShapeId(String.valueOf(childShapeId))
        .setShouldEnforceTolerance(shouldEnforceTolerance);

    for (var entry : linesWithRing) {
      var oracleLine = entry.oracleBoundaryLine();
      requestBuilder.addGeoJsonLineWrappers(GeoJsonLineWrapper.newBuilder()
          .setGeoJsonString(oracleLine.getLineGeojson())
          .setIsGeodesic(oracleLine.getLineNavigationType() == LineNavigationType.GEODESIC)
          .setOracleLineSsid(oracleLine.getLineSidId())
          .setConnectionOrder(oracleLine.getConnectionOrder().intValue())
          .setRingNumber(entry.ringNumber())
          .build()
      );
    }

    MigrateBlockOrSubAreaResponse response = arcgisClient.migrateBlockOrSubarea(requestBuilder.build());

    Map<Integer, String> oracleSsidToEsriJsonLineString = new HashMap<>();
    for (var lineOutput : response.getEsriJsonLineAndOracleIdsList()) {
      oracleSsidToEsriJsonLineString.put(lineOutput.getOracleLineSsid(), lineOutput.getEsriJsonString());
    }

    return new MigrationResponseDto(oracleSsidToEsriJsonLineString, response.getWarningsList());
  }

  /**
   * Migrates a reference block based on the licence lines within that reference block.
   * When migrating reference blocks cartesian lines are treated as geodesic lines.
   * When handling reference block lines we want to treat cartesian lines as geodesic.
   *
   * @param referenceBlockLinesWithRing a list of objects with link the lines to their ring number
   * @param coordinateSystem            the coordinate system of the reference block
   * @param licenseBlockLines           a list of all lines of all licence blocks within the reference block.
   * @return a Map of the oracle line id to the migrated EsriJSON polyline string for the reference block.
   */
  public Map<Integer, String> migrateReferenceBlock(
      List<OracleBoundaryLineWithRing> referenceBlockLinesWithRing,
      CoordinateSystem coordinateSystem,
      List<Line> licenseBlockLines
  ) {
    var requestBuilder = MigrateReferenceBlockRequest.newBuilder()
        .setCoordinateSystem(coordinateSystem);

    for (var entry : referenceBlockLinesWithRing) {
      var oracleLine = entry.oracleBoundaryLine();
      requestBuilder.addGeoJsonLineWrappers(GeoJsonLineWrapper.newBuilder()
          .setGeoJsonString(oracleLine.getLineGeojson())
          .setIsGeodesic(oracleLine.getLineNavigationType() != LineNavigationType.LOXODROME)
          .setOracleLineSsid(oracleLine.getLineSidId().intValue())
          .setConnectionOrder(oracleLine.getConnectionOrder().intValue())
          .setRingNumber(entry.ringNumber())
          .build()
      );
    }

    for (Line line : licenseBlockLines) {
      requestBuilder.addLicenseBlockLines(
          EsriJsonLineWithNavigationAndId.newBuilder()
              .setEsriJsonString(line.getEsriJson())
              .setNavigationType(line.getNavigationType())
              .build()
      );
    }

    MigrateReferenceBlockResponse response =
        arcgisClient.migrateReferenceBlock(requestBuilder.build());

    Map<Integer, String> result = new HashMap<>();
    for (var lineOutput : response.getEsriJsonLineWithIdList()) {
      result.put(lineOutput.getOracleLineSsid(), lineOutput.getEsriJsonString());
    }
    return result;
  }

  public ValidationResponse validateBlockAndSubarea(
      EntityBackedFeature childFeature,
      EntityBackedFeature parentFeature
  ) {
    return validateBlockAndSubarea(childFeature, List.of(parentFeature));
  }

  /**
   * Validates that the child feature is contained by the combined geometry of all the given parent features, and that
   * any geodesic child lines overlap the parents' geodesic lines. Every parent's polygons and lines are sent to the
   * node side, allowing a child that straddles multiple parents (e.g. a retention area spanning several blocks) to be
   * validated against all of them at once.
   *
   * @param childFeature   The child feature represented as an object that maps a feature to its polygons and lines.
   * @param parentFeatures All the parent features represented by objects that map the feature to their polygons and lines.
   * @return a ValidationResponse object, indicating if the validation has passed or not, and if not, then the reason for why not.
   */
  public ValidationResponse validateBlockAndSubarea(
      EntityBackedFeature childFeature,
      List<EntityBackedFeature> parentFeatures
  ) {
    var request = BlockAndSubareaValidationRequest.newBuilder()
        .setCoordinateSystem(childFeature.feature().getCoordinateSystem());

    buildPolygonLineWrappers(childFeature).forEach(request::addChildPolygonLineWrappersLists);

    for (var parentFeature : parentFeatures) {
      buildPolygonLineWrappers(parentFeature).forEach(request::addParentPolygonLineWrappersLists);
    }

    return arcgisClient.validateBlockAndSubarea(request.build());
  }

  public ValidationResponse validateTopologicallyEqual(
      List<List<String>> childPolygonsLines,
      EntityBackedFeature parentFeature
  ) {
    var request = TopologicallyEqualValidationRequest.newBuilder()
        .setCoordinateSystem(parentFeature.feature().getCoordinateSystem())
        .addAllChildPolygons(
            childPolygonsLines
                .stream()
                .map(polygonLines -> EsriJsonPolygonLines.newBuilder()
                    .addAllEsriJsonPolyline(polygonLines)
                    .build()
                )
                .toList()
        )
        .addAllParentPolygons(
            parentFeature.polygonToLines().values().stream()
                .map(lines -> EsriJsonPolygonLines.newBuilder()
                    .addAllEsriJsonPolyline(
                        lines.stream().map(Line::getEsriJson).toList()
                    )
                    .build()
                )
                .toList()
        );

    return arcgisClient.validateTopologicallyEqual(request.build());
  }

  /**
   * Validates that all licence blocks for a given reference block are contained, and that any geodesic licence block lines
   * overlap their the reference block's geodesic lines.
   *
   * @param refBlockFeature      The reference block represented as an object that maps a feature to its polygons and lines.
   * @param licenseBlockFeatures All the licence blocks represent by objects that map the feature to their polygons and lines.
   * @return a ValidationResponse object, indicating if the validation has passed or not, and if not, then the reason for why not.
   */
  public ValidationResponse validateReferenceBlock(
      EntityBackedFeature refBlockFeature,
      List<EntityBackedFeature> licenseBlockFeatures
  ) {
    var request = ReferenceBlockValidationRequest.newBuilder()
        .setCoordinateSystem(refBlockFeature.feature().getCoordinateSystem());

    buildPolygonLineWrappers(refBlockFeature).forEach(request::addRefBlockPolygonLineWrappersList);

    for (var licenseBlockFeature : licenseBlockFeatures) {
      buildPolygonLineWrappers(licenseBlockFeature).forEach(request::addLicenceBlockPolygonLineWrappersList);
    }

    return arcgisClient.validateReferenceBlock(request.build());
  }

  private List<EsriJsonPolygonLineWrappers.Builder> buildPolygonLineWrappers(
      EntityBackedFeature feature
  ) {
    return feature.polygonToLines().values().stream()
        .map(lines -> {
          var lineWrappers = lines.stream()
              .map(line -> EsriJsonLineWithNavigationAndId.newBuilder()
                  .setEsriJsonString(line.getEsriJson())
                  .setNavigationType(line.getNavigationType())
                  .setOracleLineSsid(line.getLegacyId())
                  .build())
              .toList();
          return EsriJsonPolygonLineWrappers.newBuilder()
              .addAllLineWrappers(lineWrappers);
        })
        .toList();
  }

  /**
   * Get the start and end points of a list of lines.
   * @param lines the lines to get the start and end points of.
   * @param shouldProjectToWgs84 if true, then the start and end points will be projected to WGS84
   *                            otherwise it will retain it's original spatial reference
   * @return a list of lines with their start and end points.
   */
  public List<LineWithStartEndPoints> getLineStartAndEndPoints(
      List<Line> lines,
      boolean shouldProjectToWgs84
  ) {
    //lines might not have an id yet
    Map<UUID, Line> tempIdToLine = new HashMap<>();
    lines.forEach(line -> tempIdToLine.put(UUID.randomUUID(), line));

    var linesWithId = tempIdToLine.entrySet().stream()
        .map(entry -> LineWithId.newBuilder()
            .setId(entry.getKey().toString())
            .setPolyLineEsriJson(entry.getValue().getEsriJson())
            .build())
        .toList();
    var request = GetLineStartAndEndPointsRequest.newBuilder()
        .addAllLines(linesWithId)
        .setShouldProjectToWgs84(shouldProjectToWgs84)
        .build();

    var response = arcgisClient.getLineStartAndEndPoints(request);

    return response.getLinesList().stream()
        .map(lineWithStartAndEndPoint -> {
          var line = tempIdToLine.get(UUID.fromString(lineWithStartAndEndPoint.getLineId()));
          Point startPoint = getEsriPoint(lineWithStartAndEndPoint.getStartPoint());
          Point endPoint = getEsriPoint(lineWithStartAndEndPoint.getEndPoint());
          return new LineWithStartEndPoints(line, startPoint, endPoint);
        })
        .toList();
  }

  /**
   * Get the UUID of the line with the northwest-most start point.
   * @param idToLine Map of line UUID to line entity. All lines should belong to the same ring.
   * @return The UUID of the line with the northwest-most start point.
   */
  public UUID findNorthwestMostLine(Map<UUID, Line> idToLine) {
    var request = FindNorthwestMostLineRequest.newBuilder()
        .addAllLines(idToLine.entrySet().stream()
            .map(lineEntry -> LineWithId.newBuilder()
                .setId(lineEntry.getKey().toString())
                .setPolyLineEsriJson(lineEntry.getValue().getEsriJson())
                .build())
            .toList())
        .build();

    var response = arcgisClient.findNorthwestMostLine(request);
    return UUID.fromString(response.getLineId());
  }

  /**
   * Calculate the area of a feature. Loxodrome lines that are not part of a feature with BRITISH_NATIONAL_GRID coordinate
   * system will be densified before calculating the area to ensure the curvature of the earth is taken into account.
   * @param coordinateSystem The coordinate system of the feature.
   * @param featureLines The lines that make up a feature.
   * @return The area of the feature.
   */
  public BigDecimal calculateArea(CoordinateSystem coordinateSystem, List<List<Line>> featureLines) {
    var polygons = featureLines.stream()
        .map(polygonLines -> PolygonLinesWithNavigationType.newBuilder()
            .addAllLines(polygonLines.stream()
                .map(line -> LineWithNavigationType.newBuilder()
                    .setEsriJsonPolyline(line.getEsriJson())
                    .setLineNavigationType(line.getNavigationType())
                    .build())
                .toList())
            .build())
        .toList();

    var request = CalculateAreaRequest.newBuilder()
        .setCoordinateSystem(coordinateSystem)
        .addAllPolygons(polygons)
        .build();

    var response = arcgisClient.calculateArea(request);
    return BigDecimal.valueOf(response.getArea());
  }

  /**
   * Builds an EsriJSON polyline from an ordered line of coordinate segments.
   *
   * @param lineCoordinates A list of 2-point segments, each an [x, y] coordinate pair, in the given coordinate system.
   * @param srsWkid         The coordinate system the coordinates are expressed in.
   * @return EsriJSON of the built polyline as a string.
   */
  public String convertPointsToPolyline(List<List<List<BigDecimal>>> lineCoordinates, int srsWkid) {
    var coordinates = lineCoordinates.stream()
        .flatMap(Collection::stream)
        .map(coordinatePair -> Coordinate.newBuilder()
            .setX(coordinatePair.getFirst().doubleValue())
            .setY(coordinatePair.getLast().doubleValue())
            .build())
        .toList();

    var request = CoordinatesToPolylineRequest.newBuilder()
        .addAllCoordinates(coordinates)
        .setSrsWkid(srsWkid)
        .build();

    var response = arcgisClient.coordinatesToPolyline(request);
    return response.getPolylineEsriJson();
  }

  /**
   * Check whether one polygon fully contains another.
   *
   * @param esriJsonContainerPolygon The EsriJSON of the polygon that may contain the other polygon.
   * @param esriJsonContainedPolygon The EsriJSON of the polygon that may be contained by the other polygon.
   * @return true if the container polygon fully contains the contained polygon, false otherwise.
   */
  public boolean polygonContains(String esriJsonContainerPolygon, String esriJsonContainedPolygon) {
    var request = PolygonContainsRequest.newBuilder()
        .setEsriJsonContainerPolygon(esriJsonContainerPolygon)
        .setEsriJsonContainedPolygon(esriJsonContainedPolygon)
        .build();

    var response = arcgisClient.polygonContains(request);
    return response.getContains();
  }

  /**
   * Groups polygons that are topologically equal, i.e. cover exactly the same area. This operation is strictly 2D, and
   * ignores depth.
   *
   * @param idToEsriJsonPolygon the polygons to group, keyed by a given id.
   * @return the ids of each group of equal polygons. A polygon equal to no other is a group of its own.
   */
  public List<List<String>> groupEqualPolygons(Map<String, String> idToEsriJsonPolygon) {
    var request = GroupEqualPolygonsRequest.newBuilder();
    idToEsriJsonPolygon.forEach((id, esriJsonPolygon) ->
        request.addPolygons(EsriJsonPolygonWithId.newBuilder()
          .setId(id)
          .setEsriJsonPolygon(esriJsonPolygon)
          .build())
    );

    var response = arcgisClient.groupEqualPolygons(request.build());

    return response.getGroupsList().stream()
        .map(EqualPolygonGroup::getIdsList)
        .collect(Collectors.toList());
  }

  /**
   * Crop features to the union of the boundary polygons.
   *
   * @param esriJsonBoundaryPolygons       The EsriJSON of the polygons that together form the boundary.
   * @param featureIdToPolygonIdToEsriJson The EsriJSON of each feature's polygons, keyed by feature and polygon id.
   * @return Per feature id, its intersection status along with the crop result of every polygon not fully inside the
   *     boundary, keyed by polygon id.
   */
  public Map<UUID, FeatureCropResultDto> cropToBoundary(
      List<String> esriJsonBoundaryPolygons,
      Map<UUID, Map<UUID, String>> featureIdToPolygonIdToEsriJson
  ) {
    var request = CropToBoundaryRequest.newBuilder()
        .addAllEsriJsonBoundaryPolygons(esriJsonBoundaryPolygons)
        .addAllFeaturesToBeCropped(toFeaturePolygons(featureIdToPolygonIdToEsriJson))
        .build();

    var response = arcgisClient.cropToBoundary(request);

    Map<UUID, FeatureCropResultDto> featureIdToCropResult = new HashMap<>();
    for (FeatureCropResult featureCropResult : response.getFeatureCropResultsList()) {
      Map<UUID, PolygonCropResultDto> polygonIdToCropResult = new HashMap<>();
      for (PolygonCropResult polygonCropResult : featureCropResult.getPolygonCropResultsList()) {
        polygonIdToCropResult.put(
            UUID.fromString(polygonCropResult.getPolygonId()),
            new PolygonCropResultDto(polygonCropResult.getStatus(), polygonCropResult.getEsriJsonCroppedPolygon()));
      }
      featureIdToCropResult.put(
          UUID.fromString(featureCropResult.getOriginalFeatureId()),
          new FeatureCropResultDto(featureCropResult.getIntersectionStatus(), polygonIdToCropResult));
    }

    return featureIdToCropResult;
  }

  /**
   * Find the features that share any area with the union of the given polygons, in two dimensions. A feature that only
   * touches the polygons along an edge or at a corner does not count.
   *
   * @param esriJsonPolygons               The EsriJSON of the polygons that together form the shape to compare against.
   * @param featureIdToPolygonIdToEsriJson The EsriJSON of each feature's polygons, keyed by feature and polygon id.
   * @return The ids of the features whose unioned polygons share any area with the shape.
   */
  public Set<UUID> find2dOverlappingFeatures(
      List<String> esriJsonPolygons,
      Map<UUID, Map<UUID, String>> featureIdToPolygonIdToEsriJson
  ) {
    var request = Find2dOverlappingFeaturesRequest.newBuilder()
        .addAllEsriJsonPolygons(esriJsonPolygons)
        .addAllFeaturesToCompare(toFeaturePolygons(featureIdToPolygonIdToEsriJson))
        .build();

    var response = arcgisClient.find2dOverlappingFeatures(request);

    return response.getOverlappingFeatureIdsList()
        .stream()
        .map(UUID::fromString)
        .collect(Collectors.toSet());
  }

  /**
   * Find the lines that cross any of the given polygons, in two dimensions. A line crosses a polygon when part of it is
   * inside the polygon and part of it is outside.
   *
   * @param esriJsonPolygons The EsriJSON of the polygons to check the lines against.
   * @param lines            The lines to check.
   * @return The ids of the lines that cross any of the polygons.
   */
  public Set<UUID> findCrossingLines(
      List<String> esriJsonPolygons,
      Collection<Line> lines
  ) {
    var request = FindCrossingLinesRequest.newBuilder()
        .addAllEsriJsonPolygons(esriJsonPolygons)
        .addAllLines(lines.stream()
            .map(line -> LineWithId.newBuilder()
                .setId(line.getId().toString())
                .setPolyLineEsriJson(line.getEsriJson())
                .build())
            .toList())
        .build();

    var response = arcgisClient.findCrossingLines(request);

    return response.getCrossingLineIdsList()
        .stream()
        .map(UUID::fromString)
        .collect(Collectors.toSet());
  }

  /**
   * Build the polygons of many features in a single call, combining each polygon's lines in display order.
   *
   * @param entityBackedFeatures The features, along with their polygons and lines, whose polygons will be built.
   * @return The EsriJSON of each feature's polygons, keyed by feature and polygon id.
   */
  public Map<UUID, Map<UUID, String>> buildFeaturePolygons(Collection<EntityBackedFeature> entityBackedFeatures) {
    var request = BuildFeaturePolygonsRequest.newBuilder()
        .addAllFeatures(entityBackedFeatures.stream()
            .map(this::toFeaturePolylines)
            .toList()
        )
        .build();

    var response = arcgisClient.buildFeaturePolygons(request);

    return toFeatureIdToPolygonIdToEsriJson(response.getFeaturesList());
  }

  /**
   * Takes a list of EsriJSON polygons and combines time into a single shape.
   * @param polygons a list of EsriJSON polygons
   * @return an EsriJSON polygon or "shape" that is made up of all the inputted polygons.
   */
  public String unionPolygons(List<String> polygons) {
    var request = UnionPolygonsRequest.newBuilder()
        .addAllEsriJsonPolygons(polygons)
        .build();
    UnionPolygonsResponse response = arcgisClient.unionPolygons(request);
    return response.getEsriJsonPolygon();
  }

  private FeaturePolylines toFeaturePolylines(EntityBackedFeature entityBackedFeature) {
    var feature = entityBackedFeature.feature();
    return FeaturePolylines.newBuilder()
        .setFeatureId(feature.getId().toString())
        .setCoordinateSystemWkid(CoordinateSystemUtils.getWkid(feature.getCoordinateSystem()))
        .addAllPolygons(entityBackedFeature.polygonToLines().entrySet().stream()
            .map(this::toPolygonPolylines)
            .toList()
        )
        .build();
  }

  private PolygonPolylines toPolygonPolylines(Map.Entry<Polygon, List<Line>> polygonToLines) {
    return PolygonPolylines.newBuilder()
        .setPolygonId(polygonToLines.getKey().getId().toString())
        .addAllEsriJsonPolylines(LineUtils.getEsriJsonsInDisplayOrder(polygonToLines.getValue()))
        .build();
  }

  private Map<UUID, Map<UUID, String>> toFeatureIdToPolygonIdToEsriJson(List<FeaturePolygons> featurePolygons) {
    return featurePolygons.stream()
        .collect(Collectors.toMap(
            feature -> UUID.fromString(feature.getFeatureId()),
            feature -> feature.getPolygonsList().stream()
                .collect(Collectors.toMap(
                    polygon -> UUID.fromString(polygon.getId()),
                    EsriJsonPolygonWithId::getEsriJsonPolygon
                ))
        ));
  }

  private List<FeaturePolygons> toFeaturePolygons(Map<UUID, Map<UUID, String>> featureIdToPolygonIdToEsriJson) {
    return featureIdToPolygonIdToEsriJson.entrySet().stream()
        .map(featureEntry -> FeaturePolygons.newBuilder()
            .setFeatureId(featureEntry.getKey().toString())
            .addAllPolygons(featureEntry.getValue().entrySet().stream()
                .map(polygonEntry -> EsriJsonPolygonWithId.newBuilder()
                    .setId(polygonEntry.getKey().toString())
                    .setEsriJsonPolygon(polygonEntry.getValue())
                    .build())
                .toList())
            .build())
        .toList();
  }

  private Point getEsriPoint(Coordinate grpcPoint) {
    return new Point(grpcPoint.getX(), grpcPoint.getY());
  }
}
