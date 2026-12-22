package uk.co.fivium.gisframework.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.esri.core.geometry.Point;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.gisframework.feature.CoordinateSystemUtils;
import uk.co.fivium.gisframework.feature.EntityBackedFeature;
import uk.co.fivium.gisframework.feature.FeatureTestUtil;
import uk.co.fivium.gisframework.feature.Line;
import uk.co.fivium.gisframework.feature.LineTestUtil;
import uk.co.fivium.gisframework.feature.Polygon;
import uk.co.fivium.gisframework.feature.PolygonTestUtil;
import uk.co.fivium.gisframework.migration.MigrationResponseDto;
import uk.co.fivium.gisframework.migration.oracle.OracleBoundaryLineTestUtil;
import uk.co.fivium.gisframework.migration.oracle.OracleBoundaryLineWithRing;
import uk.co.fivium.gisframework.operator.LineWithStartEndPoints;
import uk.co.fivium.grpc.gis.ArcGisServiceGrpc;
import uk.co.fivium.grpc.gis.BlockAndSubareaValidationRequest;
import uk.co.fivium.grpc.gis.BuildFeaturePolygonsRequest;
import uk.co.fivium.grpc.gis.BuildFeaturePolygonsResponse;
import uk.co.fivium.grpc.gis.BuildPolygonRequest;
import uk.co.fivium.grpc.gis.BuildPolygonResponse;
import uk.co.fivium.grpc.gis.CalculateAreaRequest;
import uk.co.fivium.grpc.gis.CalculateAreaResponse;
import uk.co.fivium.grpc.gis.ChildLineMatch;
import uk.co.fivium.grpc.gis.Coordinate;
import uk.co.fivium.grpc.gis.CoordinateSystem;
import uk.co.fivium.grpc.gis.CoordinatesToPolylineRequest;
import uk.co.fivium.grpc.gis.CoordinatesToPolylineResponse;
import uk.co.fivium.grpc.gis.CropToBoundaryRequest;
import uk.co.fivium.grpc.gis.CropToBoundaryResponse;
import uk.co.fivium.grpc.gis.EqualPolygonGroup;
import uk.co.fivium.grpc.gis.EsriJsonLineWithNavigationAndId;
import uk.co.fivium.grpc.gis.EsriJsonPolygonLineWrappers;
import uk.co.fivium.grpc.gis.EsriJsonPolygonLines;
import uk.co.fivium.grpc.gis.EsriJsonPolygonWithId;
import uk.co.fivium.grpc.gis.EsriJsonPolylineAndOracleId;
import uk.co.fivium.grpc.gis.ExplodePolygonRequest;
import uk.co.fivium.grpc.gis.ExplodePolygonResponse;
import uk.co.fivium.grpc.gis.FeatureCropResult;
import uk.co.fivium.grpc.gis.FeaturePolygons;
import uk.co.fivium.grpc.gis.FeaturePolylines;
import uk.co.fivium.grpc.gis.Find2dOverlappingFeaturesRequest;
import uk.co.fivium.grpc.gis.Find2dOverlappingFeaturesResponse;
import uk.co.fivium.grpc.gis.FindCrossingLinesRequest;
import uk.co.fivium.grpc.gis.FindCrossingLinesResponse;
import uk.co.fivium.grpc.gis.FindNorthwestMostLineRequest;
import uk.co.fivium.grpc.gis.FindNorthwestMostLineResponse;
import uk.co.fivium.grpc.gis.FindParentLinesRequest;
import uk.co.fivium.grpc.gis.FindParentLinesResponse;
import uk.co.fivium.grpc.gis.GeneralizePolygonRequest;
import uk.co.fivium.grpc.gis.GeneralizePolygonResponse;
import uk.co.fivium.grpc.gis.GeoJsonLineWrapper;
import uk.co.fivium.grpc.gis.GetLineStartAndEndPointsRequest;
import uk.co.fivium.grpc.gis.GetLineStartAndEndPointsResponse;
import uk.co.fivium.grpc.gis.GroupEqualPolygonsRequest;
import uk.co.fivium.grpc.gis.GroupEqualPolygonsResponse;
import uk.co.fivium.grpc.gis.IntersectionStatus;
import uk.co.fivium.grpc.gis.LineNavigationType;
import uk.co.fivium.grpc.gis.LineWithId;
import uk.co.fivium.grpc.gis.LineWithNavigationType;
import uk.co.fivium.grpc.gis.LineWithStartAndEndPoint;
import uk.co.fivium.grpc.gis.MergeAndGeneralizeLinesRequest;
import uk.co.fivium.grpc.gis.MergeAndGeneralizeLinesResponse;
import uk.co.fivium.grpc.gis.MergePolygonsRequest;
import uk.co.fivium.grpc.gis.MergePolygonsResponse;
import uk.co.fivium.grpc.gis.MigrateBlockOrSubAreaRequest;
import uk.co.fivium.grpc.gis.MigrateBlockOrSubAreaResponse;
import uk.co.fivium.grpc.gis.MigrateReferenceBlockRequest;
import uk.co.fivium.grpc.gis.MigrateReferenceBlockResponse;
import uk.co.fivium.grpc.gis.MultiPartToSinglePartRequest;
import uk.co.fivium.grpc.gis.MultiPartToSinglePartResponse;
import uk.co.fivium.grpc.gis.ParentLine;
import uk.co.fivium.grpc.gis.PolygonContainsRequest;
import uk.co.fivium.grpc.gis.PolygonContainsResponse;
import uk.co.fivium.grpc.gis.PolygonCropResult;
import uk.co.fivium.grpc.gis.PolygonLinesWithNavigationType;
import uk.co.fivium.grpc.gis.PolygonPolylines;
import uk.co.fivium.grpc.gis.ReferenceBlockValidationRequest;
import uk.co.fivium.grpc.gis.SplitPolygonRequest;
import uk.co.fivium.grpc.gis.SplitPolygonResponse;
import uk.co.fivium.grpc.gis.TopologicallyEqualValidationRequest;
import uk.co.fivium.grpc.gis.UnionPolygonsRequest;
import uk.co.fivium.grpc.gis.UnionPolygonsResponse;
import uk.co.fivium.grpc.gis.ValidatePolygonReconstructionFromPolylinesRequest;
import uk.co.fivium.grpc.gis.ValidatePolygonReconstructionFromPolylinesResponse;
import uk.co.fivium.grpc.gis.ValidationResponse;

@ExtendWith(MockitoExtension.class)
class GrpcClientServiceTest {

  @Mock
  private ArcGisServiceGrpc.ArcGisServiceBlockingStub arcgisClient;

  @InjectMocks
  private GrpcClientService grpcClientService;

  @Test
  void splitPolygons_verifyServiceClientCall() {
    var esriJsonPolygon = "dummy esriJson polygon";
    var esriJsonCutterLine = "dummy esriJson cutter line";

    var splitResult = "dummy esriJson split result";
    var expectedRequest = SplitPolygonRequest.newBuilder()
        .setEsriJsonPolygonTarget(esriJsonPolygon)
        .setEsriJsonLineCutter(esriJsonCutterLine)
        .build();
    var expectedResponse = SplitPolygonResponse.newBuilder()
        .addOutputPolygonEsriJsons(splitResult)
        .build();

    when(arcgisClient.splitPolygon(expectedRequest)).thenReturn(expectedResponse);
    assertThat(grpcClientService.splitPolygon(esriJsonPolygon, esriJsonCutterLine)).containsExactly(splitResult);
  }

  @Test
  void buildPolygon_verifyServiceClientCall() {
    var esriJsonPolylines = List.of(
        "dummy esriJson polyline 1",
        "dummy esriJson polyline 2"
    );
    var coordinateSystem = CoordinateSystem.ED50;

    var builtPolygon = "dummy esriJson polygon";
    var expectedRequest = BuildPolygonRequest.newBuilder()
        .addAllEsriJsonPolylines(esriJsonPolylines)
        .setCoordinateSystemWkid(CoordinateSystemUtils.getWkid(coordinateSystem))
        .setProjectToWgs84(true)
        .build();
    var expectedResponse = BuildPolygonResponse.newBuilder()
        .setPolygonEsriJson(builtPolygon)
        .build();

    when(arcgisClient.buildPolygon(expectedRequest)).thenReturn(expectedResponse);
    assertThat(grpcClientService.buildPolygon(esriJsonPolylines, coordinateSystem, true)).isEqualTo(builtPolygon);
  }

  @Test
  void explodePolygon_verifyServiceClientCall() {
    var esriJsonPolygon = "dummy esriJson polygon";

    var esriJsonLine1 = "dummy esriJson line 1";
    var esriJsonLine2 = "dummy esriJson line 2";
    var expectedRequest = ExplodePolygonRequest.newBuilder()
        .setEsriJsonPolygon(esriJsonPolygon)
        .build();
    var expectedResponse = ExplodePolygonResponse.newBuilder()
        .addAllEsriJsonLines(List.of(esriJsonLine1, esriJsonLine2))
        .build();

    when(arcgisClient.explodePolygon(expectedRequest)).thenReturn(expectedResponse);
    assertThat(grpcClientService.explodePolygon(esriJsonPolygon)).containsExactly(esriJsonLine1, esriJsonLine2);
  }

  @Test
  void findParentLines_verifyServiceClientCall() {
    var parentLineId1 = UUID.randomUUID();
    var parentLineId2 = UUID.randomUUID();
    var parentLineEsriJson1 = "dummy parent line esriJson 1";
    var parentLineEsriJson2 = "dummy parent line esriJson 2";
    var parentLine1 = LineTestUtil.newBuilder().withId(parentLineId1).withEsriJson(parentLineEsriJson1).build();
    var parentLine2 = LineTestUtil.newBuilder().withId(parentLineId2).withEsriJson(parentLineEsriJson2).build();

    var childLineEsriJson1 = "dummy child line esriJson 1";
    var childLineEsriJson2 = "dummy child line esriJson 2";
    var orphanLineEsriJson = "dummy orphan line esriJson";
    var childLineEsriJson = List.of(childLineEsriJson1, childLineEsriJson2, orphanLineEsriJson);

    var expectedRequest = FindParentLinesRequest.newBuilder()
        .addParentLines(ParentLine.newBuilder()
            .setId(parentLineId1.toString())
            .setEsriJsonPolyline(parentLineEsriJson1)
            .build())
        .addParentLines(ParentLine.newBuilder()
            .setId(parentLineId2.toString())
            .setEsriJsonPolyline(parentLineEsriJson2)
            .build())
        .addAllChildrenEsriJsonPolylines(childLineEsriJson)
        .build();
    var expectedResponse = FindParentLinesResponse.newBuilder()
        .addLinesWithParentMatch(ChildLineMatch.newBuilder()
            .setParentId(parentLineId1.toString())
            .setChildEsriJsonPolyline(childLineEsriJson1)
            .build())
        .addLinesWithParentMatch(ChildLineMatch.newBuilder()
            .setParentId(parentLineId2.toString())
            .setChildEsriJsonPolyline(childLineEsriJson2)
            .build())
        .addOrphanedChildrenEsriJsonPolylines(orphanLineEsriJson)
        .build();

    when(arcgisClient.findParentLines(expectedRequest)).thenReturn(expectedResponse);
    assertThat(grpcClientService.findParentLines(List.of(parentLine1, parentLine2), childLineEsriJson))
        .isEqualTo(new FindParentLineResponse(
            Map.of(
                childLineEsriJson1, parentLineId1,
                childLineEsriJson2, parentLineId2
            ),
            List.of(orphanLineEsriJson)
        ));
  }

  @Test
  void findParentLines_whenParentsShareAnId_thenSendsSharedIdForEachParent() {
    var sharedId = UUID.randomUUID();
    var parentEsriJsonToId = new LinkedHashMap<String, UUID>();
    parentEsriJsonToId.put("dummy parent line esriJson 1", sharedId);
    parentEsriJsonToId.put("dummy parent line esriJson 2", sharedId);
    var childLineEsriJson = List.of("dummy child line esriJson");

    var expectedRequest = FindParentLinesRequest.newBuilder()
        .addParentLines(ParentLine.newBuilder()
            .setId(sharedId.toString())
            .setEsriJsonPolyline("dummy parent line esriJson 1")
            .build())
        .addParentLines(ParentLine.newBuilder()
            .setId(sharedId.toString())
            .setEsriJsonPolyline("dummy parent line esriJson 2")
            .build())
        .addAllChildrenEsriJsonPolylines(childLineEsriJson)
        .build();
    var expectedResponse = FindParentLinesResponse.newBuilder()
        .addLinesWithParentMatch(ChildLineMatch.newBuilder()
            .setParentId(sharedId.toString())
            .setChildEsriJsonPolyline("dummy child line esriJson")
            .build())
        .build();

    when(arcgisClient.findParentLines(expectedRequest)).thenReturn(expectedResponse);

    var result = grpcClientService.findParentLines(parentEsriJsonToId, childLineEsriJson);

    assertThat(result).isEqualTo(new FindParentLineResponse(
        Map.of("dummy child line esriJson", sharedId),
        List.of()
    ));
  }

  @Test
  void validatePolygonReconstructionFromPolylines_verifyServiceClientCall() {
    var line1 = LineTestUtil.newBuilder()
        .withEsriJson("dummy esriJson line 1")
        .build();
    var line2 = LineTestUtil.newBuilder()
        .withEsriJson("dummy esriJson line 2")
        .build();
    var originalPolygonEsriJson = "dummy original polygon esriJson";

    var expectedRequest = ValidatePolygonReconstructionFromPolylinesRequest.newBuilder()
        .addAllEsriJsonPolylines(List.of(line1.getEsriJson(), line2.getEsriJson()))
        .setOriginalPolygonEsriJson(originalPolygonEsriJson)
        .build();
    var expectedResponse = ValidatePolygonReconstructionFromPolylinesResponse.newBuilder()
        .setIsValid(true)
        .build();

    when(arcgisClient.validatePolygonReconstructionFromPolylines(expectedRequest)).thenReturn(expectedResponse);
    assertThat(grpcClientService
        .validatePolygonReconstructionFromPolylines(List.of(line1, line2), originalPolygonEsriJson)).isTrue();
  }

  @Test
  void migrateBlockOrSubarea() {
    var geodesicOracleLine = new OracleBoundaryLineWithRing(
        OracleBoundaryLineTestUtil.newBuilder()
            .withLineGeojson("some json 1")
            .withLineNavigationType(LineNavigationType.GEODESIC)
            .withConnectionOrder(1L)
            .withLineSidId(10)
            .build(),
        100
    );
    var loxodromeOracleLine = new OracleBoundaryLineWithRing(
        OracleBoundaryLineTestUtil.newBuilder()
            .withLineGeojson("some json 2")
            .withLineNavigationType(LineNavigationType.LOXODROME)
            .withConnectionOrder(2L)
            .withLineSidId(20)
            .build(),
        200
    );


    var linesWithRing = List.of(geodesicOracleLine, loxodromeOracleLine);
    var coordinateSystem = CoordinateSystem.ED50;
    var parentLines = List.of("parent esri json line 1", "parent esri json line 2");
    var childShapeId = 555;

    var expectedRequest = MigrateBlockOrSubAreaRequest.newBuilder()
        .setCoordinateSystem(coordinateSystem)
        .addAllParentLineEsriJsonStrings(parentLines)
        .setShapeId(String.valueOf(childShapeId))
        .setShouldEnforceTolerance(true);
    expectedRequest.addGeoJsonLineWrappers(GeoJsonLineWrapper.newBuilder()
        .setGeoJsonString("some json 1")
        .setIsGeodesic(true)
        .setConnectionOrder(1)
        .setOracleLineSsid(10)
        .setRingNumber(100)
        .build());
    expectedRequest.addGeoJsonLineWrappers(GeoJsonLineWrapper.newBuilder()
        .setGeoJsonString("some json 2")
        .setIsGeodesic(false)
        .setConnectionOrder(2)
        .setOracleLineSsid(20)
        .setRingNumber(200)
        .build());

    var response = MigrateBlockOrSubAreaResponse.newBuilder()
        .addEsriJsonLineAndOracleIds(EsriJsonPolylineAndOracleId.newBuilder()
            .setEsriJsonString("some new json 1")
            .setOracleLineSsid(1)
            .build())
        .addEsriJsonLineAndOracleIds(EsriJsonPolylineAndOracleId.newBuilder()
            .setEsriJsonString("some new json 2")
            .setOracleLineSsid(2)
            .build())
        .addWarnings("warning 1")
        .addWarnings("warning 2")
        .build();
    when(arcgisClient.migrateBlockOrSubarea(expectedRequest.build())).thenReturn(response);

    assertThat(grpcClientService.migrateBlockOrSubarea(linesWithRing, coordinateSystem, parentLines, childShapeId, true))
        .isEqualTo(new MigrationResponseDto(
            Map.of(1, "some new json 1", 2, "some new json 2"),
            List.of("warning 1", "warning 2")
        ));

    verify(arcgisClient).migrateBlockOrSubarea(expectedRequest.build());
  }

  @Test
  void migrateReferenceBlock() {
    var geodesicOracleLine = new OracleBoundaryLineWithRing(
        OracleBoundaryLineTestUtil.newBuilder()
            .withLineGeojson("some json 1")
            .withLineNavigationType(LineNavigationType.GEODESIC)
            .withConnectionOrder(1L)
            .withLineSidId(10)
            .build(),
        100
    );
    var loxodromeOracleLine = new OracleBoundaryLineWithRing(
        OracleBoundaryLineTestUtil.newBuilder()
            .withLineGeojson("some json 2")
            .withLineNavigationType(LineNavigationType.LOXODROME)
            .withConnectionOrder(2L)
            .withLineSidId(20)
            .build(),
        200
    );
    var licenseBlockLine = LineTestUtil.newBuilder()
        .withEsriJson("license esri json")
        .withNavigationType(LineNavigationType.GEODESIC)
        .build();

    var expectedRequest = MigrateReferenceBlockRequest.newBuilder()
        .setCoordinateSystem(CoordinateSystem.ED50)
        .addGeoJsonLineWrappers(GeoJsonLineWrapper.newBuilder()
            .setGeoJsonString("some json 1")
            .setIsGeodesic(true)
            .setConnectionOrder(1)
            .setOracleLineSsid(10)
            .setRingNumber(100)
            .build())
        .addGeoJsonLineWrappers(GeoJsonLineWrapper.newBuilder()
            .setGeoJsonString("some json 2")
            .setIsGeodesic(false)
            .setConnectionOrder(2)
            .setOracleLineSsid(20)
            .setRingNumber(200)
            .build())
        .addLicenseBlockLines(EsriJsonLineWithNavigationAndId.newBuilder()
            .setEsriJsonString("license esri json")
            .setNavigationType(LineNavigationType.GEODESIC)
            .build());

    var response = MigrateReferenceBlockResponse.newBuilder()
        .addEsriJsonLineWithId(EsriJsonPolylineAndOracleId.newBuilder()
            .setEsriJsonString("some new json 1")
            .setOracleLineSsid(10)
            .build())
        .addEsriJsonLineWithId(EsriJsonPolylineAndOracleId.newBuilder()
            .setEsriJsonString("some new json 2")
            .setOracleLineSsid(20)
            .build())
        .build();
    when(arcgisClient.migrateReferenceBlock(expectedRequest.build())).thenReturn(response);

    assertThat(grpcClientService.migrateReferenceBlock(
        List.of(geodesicOracleLine, loxodromeOracleLine),
        CoordinateSystem.ED50,
        List.of(licenseBlockLine)
    )).isEqualTo(Map.of(10, "some new json 1", 20, "some new json 2"));

    verify(arcgisClient).migrateReferenceBlock(expectedRequest.build());
  }

  @Test
  void validateBlockAndSubarea() {
    var feature = FeatureTestUtil.newBuilder()
        .withCoordinateSystem(CoordinateSystem.ED50)
        .build();

    var childPolygon = PolygonTestUtil.newBuilder().withFeature(feature).build();
    var childLine = LineTestUtil.newBuilder()
        .withPolygon(childPolygon)
        .withEsriJson("child esri json")
        .withNavigationType(LineNavigationType.GEODESIC)
        .withLegacyId(10)
        .build();
    var childFeature = new EntityBackedFeature(feature, Map.of(childPolygon, List.of(childLine)));

    var parentPolygon = PolygonTestUtil.newBuilder().withFeature(feature).build();
    var parentLine = LineTestUtil.newBuilder()
        .withPolygon(parentPolygon)
        .withEsriJson("parent esri json")
        .withNavigationType(LineNavigationType.LOXODROME)
        .withLegacyId(20)
        .build();
    var parentFeature = new EntityBackedFeature(feature, Map.of(parentPolygon, List.of(parentLine)));

    var expectedRequest = BlockAndSubareaValidationRequest.newBuilder()
        .setCoordinateSystem(CoordinateSystem.ED50)
        .addChildPolygonLineWrappersLists(EsriJsonPolygonLineWrappers.newBuilder()
            .addLineWrappers(EsriJsonLineWithNavigationAndId.newBuilder()
                .setEsriJsonString("child esri json")
                .setNavigationType(LineNavigationType.GEODESIC)
                .setOracleLineSsid(10)
                .build()))
        .addParentPolygonLineWrappersLists(EsriJsonPolygonLineWrappers.newBuilder()
            .addLineWrappers(EsriJsonLineWithNavigationAndId.newBuilder()
                .setEsriJsonString("parent esri json")
                .setNavigationType(LineNavigationType.LOXODROME)
                .setOracleLineSsid(20)
                .build()));

    var response = ValidationResponse.newBuilder()
        .setIsValid(true)
        .setMessage("Valid")
        .build();
    when(arcgisClient.validateBlockAndSubarea(expectedRequest.build())).thenReturn(response);

    assertThat(grpcClientService.validateBlockAndSubarea(childFeature, parentFeature)).isEqualTo(response);

    verify(arcgisClient).validateBlockAndSubarea(expectedRequest.build());
  }

  @Test
  void validateBlockAndSubarea_withMultipleParents_addsEveryParentToRequest() {
    var feature = FeatureTestUtil.newBuilder()
        .withCoordinateSystem(CoordinateSystem.ED50)
        .build();

    var childPolygon = PolygonTestUtil.newBuilder().withFeature(feature).build();
    var childLine = LineTestUtil.newBuilder()
        .withPolygon(childPolygon)
        .withEsriJson("child esri json")
        .withNavigationType(LineNavigationType.GEODESIC)
        .withLegacyId(10)
        .build();
    var childFeature = new EntityBackedFeature(feature, Map.of(childPolygon, List.of(childLine)));

    var parentPolygon1 = PolygonTestUtil.newBuilder().withFeature(feature).build();
    var parentLine1 = LineTestUtil.newBuilder()
        .withPolygon(parentPolygon1)
        .withEsriJson("parent esri json 1")
        .withNavigationType(LineNavigationType.LOXODROME)
        .withLegacyId(20)
        .build();
    var parentFeature1 = new EntityBackedFeature(feature, Map.of(parentPolygon1, List.of(parentLine1)));

    var parentPolygon2 = PolygonTestUtil.newBuilder().withFeature(feature).build();
    var parentLine2 = LineTestUtil.newBuilder()
        .withPolygon(parentPolygon2)
        .withEsriJson("parent esri json 2")
        .withNavigationType(LineNavigationType.GEODESIC)
        .withLegacyId(30)
        .build();
    var parentFeature2 = new EntityBackedFeature(feature, Map.of(parentPolygon2, List.of(parentLine2)));

    var expectedRequest = BlockAndSubareaValidationRequest.newBuilder()
        .setCoordinateSystem(CoordinateSystem.ED50)
        .addChildPolygonLineWrappersLists(EsriJsonPolygonLineWrappers.newBuilder()
            .addLineWrappers(EsriJsonLineWithNavigationAndId.newBuilder()
                .setEsriJsonString("child esri json")
                .setNavigationType(LineNavigationType.GEODESIC)
                .setOracleLineSsid(10)
                .build()))
        .addParentPolygonLineWrappersLists(EsriJsonPolygonLineWrappers.newBuilder()
            .addLineWrappers(EsriJsonLineWithNavigationAndId.newBuilder()
                .setEsriJsonString("parent esri json 1")
                .setNavigationType(LineNavigationType.LOXODROME)
                .setOracleLineSsid(20)
                .build()))
        .addParentPolygonLineWrappersLists(EsriJsonPolygonLineWrappers.newBuilder()
            .addLineWrappers(EsriJsonLineWithNavigationAndId.newBuilder()
                .setEsriJsonString("parent esri json 2")
                .setNavigationType(LineNavigationType.GEODESIC)
                .setOracleLineSsid(30)
                .build()));

    var response = ValidationResponse.newBuilder()
        .setIsValid(true)
        .setMessage("Valid")
        .build();
    when(arcgisClient.validateBlockAndSubarea(expectedRequest.build())).thenReturn(response);

    assertThat(grpcClientService.validateBlockAndSubarea(childFeature, List.of(parentFeature1, parentFeature2)))
        .isEqualTo(response);

    verify(arcgisClient).validateBlockAndSubarea(expectedRequest.build());
  }

  @Test
  void validateTopologicallyEqual() {
    var feature = FeatureTestUtil.newBuilder()
        .withCoordinateSystem(CoordinateSystem.ED50)
        .build();

    var parentPolygon = PolygonTestUtil.newBuilder().withFeature(feature).build();
    var parentLine = LineTestUtil.newBuilder()
        .withPolygon(parentPolygon)
        .withEsriJson("parent esri json")
        .withNavigationType(LineNavigationType.LOXODROME)
        .withLegacyId(20)
        .build();
    var parentFeature = new EntityBackedFeature(feature, Map.of(parentPolygon, List.of(parentLine)));

    var childPolygonsLines = List.of(
        List.of("child esri json line 1", "child esri json line 2"),
        List.of("child esri json line 3")
    );

    var expectedRequest = TopologicallyEqualValidationRequest.newBuilder()
        .setCoordinateSystem(CoordinateSystem.ED50)
        .addChildPolygons(EsriJsonPolygonLines.newBuilder()
            .addAllEsriJsonPolyline(List.of("child esri json line 1", "child esri json line 2"))
            .build())
        .addChildPolygons(EsriJsonPolygonLines.newBuilder()
            .addAllEsriJsonPolyline(List.of("child esri json line 3"))
            .build())
        .addParentPolygons(EsriJsonPolygonLines.newBuilder()
            .addAllEsriJsonPolyline(List.of("parent esri json"))
            .build());

    var response = ValidationResponse.newBuilder()
        .setIsValid(true)
        .setMessage("Valid")
        .build();
    when(arcgisClient.validateTopologicallyEqual(expectedRequest.build())).thenReturn(response);

    assertThat(grpcClientService.validateTopologicallyEqual(childPolygonsLines, parentFeature)).isEqualTo(response);

    verify(arcgisClient).validateTopologicallyEqual(expectedRequest.build());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void getLineStartAndEndPoints_verifyServiceClientCall(boolean shouldProjectToWgs84) {
    var line1 = LineTestUtil.newBuilder().withEsriJson("dummy esriJson line 1").build();
    var line2 = LineTestUtil.newBuilder().withEsriJson("dummy esriJson line 2").build();

    //lines have random IDs so we cannot create an expected request/response
    when(arcgisClient.getLineStartAndEndPoints(any(GetLineStartAndEndPointsRequest.class)))
        .thenAnswer(invocation -> {
          var request = invocation.getArgument(0, GetLineStartAndEndPointsRequest.class);
          var responseBuilder = GetLineStartAndEndPointsResponse.newBuilder();

          for (var line : request.getLinesList()) {
            if (line.getPolyLineEsriJson().equals(line1.getEsriJson())) {
              responseBuilder.addLines(LineWithStartAndEndPoint.newBuilder()
                  .setLineId(line.getId())
                  .setStartPoint(Coordinate.newBuilder().setX(1.1).setY(2.2).build())
                  .setEndPoint(Coordinate.newBuilder().setX(3.3).setY(4.4).build())
                  .build());
            } else {
              responseBuilder.addLines(LineWithStartAndEndPoint.newBuilder()
                  .setLineId(line.getId())
                  .setStartPoint(Coordinate.newBuilder().setX(5.5).setY(6.6).build())
                  .setEndPoint(Coordinate.newBuilder().setX(7.7).setY(8.8).build())
                  .build());
            }
          }

          return responseBuilder.build();
        });

    var result = grpcClientService.getLineStartAndEndPoints(List.of(line1, line2), shouldProjectToWgs84);

    var requestCaptor = ArgumentCaptor.forClass(GetLineStartAndEndPointsRequest.class);
    verify(arcgisClient).getLineStartAndEndPoints(requestCaptor.capture());
    assertThat(requestCaptor.getValue().getShouldProjectToWgs84()).isEqualTo(shouldProjectToWgs84);

    assertThat(result)
        .extracting(LineWithStartEndPoints::line)
        .containsExactlyInAnyOrder(line1, line2);

    var expectedLine1Result = new LineWithStartEndPoints(line1,
        new Point(1.1, 2.2),
        new Point(3.3, 4.4));
    var expectedLine2Result = new LineWithStartEndPoints(line2,
        new com.esri.core.geometry.Point(5.5, 6.6),
        new com.esri.core.geometry.Point(7.7, 8.8));

    assertThat(result).containsExactlyInAnyOrder(expectedLine1Result, expectedLine2Result);
  }

  @Test
  void findNorthwestMostLine_verifyServiceClientCall() {
    var line1 = LineTestUtil.newBuilder().withEsriJson("dummy esriJson line 1").build();
    var line2 = LineTestUtil.newBuilder().withEsriJson("dummy esriJson line 2").build();
    var idToLine = new LinkedHashMap<UUID, Line>();
    idToLine.put(line1.getId(), line1);
    idToLine.put(line2.getId(), line2);

    var expectedRequest = FindNorthwestMostLineRequest.newBuilder()
        .addLines(LineWithId.newBuilder()
            .setId(line1.getId().toString())
            .setPolyLineEsriJson(line1.getEsriJson())
            .build())
        .addLines(LineWithId.newBuilder()
            .setId(line2.getId().toString())
            .setPolyLineEsriJson(line2.getEsriJson())
            .build())
        .build();
    var expectedResponse = FindNorthwestMostLineResponse.newBuilder()
        .setLineId(line2.getId().toString())
        .build();

    when(arcgisClient.findNorthwestMostLine(expectedRequest)).thenReturn(expectedResponse);
    assertThat(grpcClientService.findNorthwestMostLine(idToLine)).isEqualTo(line2.getId());
  }

  @Test
  void calculateArea_verifyServiceClientCall_assertAbsoluteAreaIsReturned() {
    var line1 = LineTestUtil.newBuilder()
        .withEsriJson("dummy esriJson line 1")
        .withNavigationType(LineNavigationType.LOXODROME)
        .build();
    var line2 = LineTestUtil.newBuilder()
        .withEsriJson("dummy esriJson line 2")
        .withNavigationType(LineNavigationType.GEODESIC)
        .build();
    var coordinateSystem = CoordinateSystem.ED50;

    var expectedRequest = CalculateAreaRequest.newBuilder()
        .setCoordinateSystem(coordinateSystem)
        .addPolygons(PolygonLinesWithNavigationType.newBuilder()
            .addLines(LineWithNavigationType.newBuilder()
                .setEsriJsonPolyline(line1.getEsriJson())
                .setLineNavigationType(line1.getNavigationType())
                .build())
            .build())
        .addPolygons(PolygonLinesWithNavigationType.newBuilder()
            .addLines(LineWithNavigationType.newBuilder()
                .setEsriJsonPolyline(line2.getEsriJson())
                .setLineNavigationType(line2.getNavigationType())
                .build())
            .build())
        .build();
    var response = CalculateAreaResponse.newBuilder()
        .setArea(123.54321)
        .build();

    when(arcgisClient.calculateArea(expectedRequest)).thenReturn(response);

    assertThat(grpcClientService.calculateArea(coordinateSystem, List.of(List.of(line1), List.of(line2))))
        .isEqualByComparingTo(BigDecimal.valueOf(123.54321));
  }

  @Test
  void validateReferenceBlock() {
    var feature = FeatureTestUtil.newBuilder()
        .withCoordinateSystem(CoordinateSystem.ED50)
        .build();

    var refBlockPolygon = PolygonTestUtil.newBuilder().withFeature(feature).build();
    var refBlockLine = LineTestUtil.newBuilder()
        .withPolygon(refBlockPolygon)
        .withEsriJson("ref block esri json")
        .withNavigationType(LineNavigationType.GEODESIC)
        .withLegacyId(10)
        .build();
    var refBlockFeature = new EntityBackedFeature(feature, Map.of(refBlockPolygon, List.of(refBlockLine)));

    var licenceBlockPolygon = PolygonTestUtil.newBuilder().withFeature(feature).build();
    var licenceBlockLine = LineTestUtil.newBuilder()
        .withPolygon(licenceBlockPolygon)
        .withEsriJson("licence block esri json")
        .withNavigationType(LineNavigationType.LOXODROME)
        .withLegacyId(20)
        .build();
    var licenceBlockFeature = new EntityBackedFeature(feature, Map.of(licenceBlockPolygon, List.of(licenceBlockLine)));

    var expectedRequest = ReferenceBlockValidationRequest.newBuilder()
        .setCoordinateSystem(CoordinateSystem.ED50)
        .addRefBlockPolygonLineWrappersList(EsriJsonPolygonLineWrappers.newBuilder()
            .addLineWrappers(EsriJsonLineWithNavigationAndId.newBuilder()
                .setEsriJsonString("ref block esri json")
                .setNavigationType(LineNavigationType.GEODESIC)
                .setOracleLineSsid(10)
                .build()))
        .addLicenceBlockPolygonLineWrappersList(EsriJsonPolygonLineWrappers.newBuilder()
            .addLineWrappers(EsriJsonLineWithNavigationAndId.newBuilder()
                .setEsriJsonString("licence block esri json")
                .setNavigationType(LineNavigationType.LOXODROME)
                .setOracleLineSsid(20)
                .build()));

    var response = ValidationResponse.newBuilder()
        .setIsValid(true)
        .setMessage("Valid")
        .build();
    when(arcgisClient.validateReferenceBlock(expectedRequest.build())).thenReturn(response);

    assertThat(grpcClientService.validateReferenceBlock(refBlockFeature, List.of(licenceBlockFeature))).isEqualTo(response);

    verify(arcgisClient).validateReferenceBlock(expectedRequest.build());
  }

  @Test
  void mergePolygons_verifyServiceClientCall() {
    var polygon1 = "dummy esriJson polygon 1";
    var polygon2 = "dummy esriJson polygon 2";

    var expectedRequest = MergePolygonsRequest.newBuilder()
        .setInputPolygon1(polygon1)
        .setInputPolygon2(polygon2)
        .build();
    var expectedResponse = MergePolygonsResponse.newBuilder()
        .setResultPolygon("dummy esriJson merged polygon")
        .build();

    when(arcgisClient.mergePolygons(expectedRequest)).thenReturn(expectedResponse);
    assertThat(grpcClientService.mergePolygons(polygon1, polygon2)).isEqualTo("dummy esriJson merged polygon");
  }

  @Test
  void multiPartToSinglePart_verifyServiceClientCall() {
    var polygon = "dummy esriJson multipart polygon";

    var expectedRequest = MultiPartToSinglePartRequest.newBuilder()
        .setInputPolygon(polygon)
        .build();
    var expectedResponse = MultiPartToSinglePartResponse.newBuilder()
        .addAllSinglePartPolygons(List.of("dummy esriJson part 1", "dummy esriJson part 2"))
        .build();

    when(arcgisClient.multiPartToSinglePart(expectedRequest)).thenReturn(expectedResponse);

    assertThat(grpcClientService.multiPartToSinglePart(polygon))
        .containsExactly("dummy esriJson part 1", "dummy esriJson part 2");
  }

  @Test
  void unionPolygons() {
    var polygons = List.of("dummy esriJson polygon 1", "dummy esriJson polygon 2");

    var expectedRequest = UnionPolygonsRequest.newBuilder()
        .addAllEsriJsonPolygons(polygons)
        .build();
    var expectedResponse = UnionPolygonsResponse.newBuilder()
        .setEsriJsonPolygon("dummy esriJson unioned polygon")
        .build();

    when(arcgisClient.unionPolygons(expectedRequest)).thenReturn(expectedResponse);

    var result = grpcClientService.unionPolygons(polygons);

    assertThat(result).isEqualTo("dummy esriJson unioned polygon");
  }

  @Test
  void generalizePolygon_verifyServiceClientCall() {
    var polygon = "dummy esriJson polygon";

    var expectedRequest = GeneralizePolygonRequest.newBuilder()
        .setEsriPolygon(polygon)
        .build();
    var expectedResponse = GeneralizePolygonResponse.newBuilder()
        .setEsriPolygon("dummy esriJson generalized polygon")
        .build();

    when(arcgisClient.generalizePolygon(expectedRequest)).thenReturn(expectedResponse);
    assertThat(grpcClientService.generalizePolygon(polygon)).isEqualTo("dummy esriJson generalized polygon");
  }

  @Test
  void mergeAndGeneralizeLines_verifyServiceClientCall() {
    var polylines = List.of("dummy esriJson polyline 1", "dummy esriJson polyline 2");

    var expectedRequest = MergeAndGeneralizeLinesRequest.newBuilder()
        .addAllEsriPolylines(polylines)
        .build();
    var expectedResponse = MergeAndGeneralizeLinesResponse.newBuilder()
        .setEsriPolyline("dummy esriJson merged polyline")
        .build();

    when(arcgisClient.mergeAndGeneralizeLines(expectedRequest)).thenReturn(expectedResponse);
    assertThat(grpcClientService.mergeAndGeneralizeLines(polylines)).isEqualTo("dummy esriJson merged polyline");
  }

  @Test
  void convertPointsToPolyline_verifyServiceClientCall() {
    var lineCoordinates = List.of(
        List.of(
            List.of(BigDecimal.valueOf(1.1), BigDecimal.valueOf(2.2)),
            List.of(BigDecimal.valueOf(3.3), BigDecimal.valueOf(4.4))
        ),
        List.of(
            List.of(BigDecimal.valueOf(3.3), BigDecimal.valueOf(4.4)),
            List.of(BigDecimal.valueOf(5.5), BigDecimal.valueOf(6.6))
        )
    );
    var srsWkid = 4230;

    var expectedRequest = CoordinatesToPolylineRequest.newBuilder()
        .addCoordinates(Coordinate.newBuilder().setX(1.1).setY(2.2).build())
        .addCoordinates(Coordinate.newBuilder().setX(3.3).setY(4.4).build())
        .addCoordinates(Coordinate.newBuilder().setX(3.3).setY(4.4).build())
        .addCoordinates(Coordinate.newBuilder().setX(5.5).setY(6.6).build())
        .setSrsWkid(srsWkid)
        .build();
    var expectedResponse = CoordinatesToPolylineResponse.newBuilder()
        .setPolylineEsriJson("dummy esriJson polyline")
        .build();

    when(arcgisClient.coordinatesToPolyline(expectedRequest)).thenReturn(expectedResponse);
    assertThat(grpcClientService.convertPointsToPolyline(lineCoordinates, srsWkid)).isEqualTo("dummy esriJson polyline");
  }

  @Test
  void polygonContains_verifyServiceClientCall() {
    var esriJsonContainerPolygon = "dummy esriJson container polygon";
    var esriJsonContainedPolygon = "dummy esriJson contained polygon";

    var expectedRequest = PolygonContainsRequest.newBuilder()
        .setEsriJsonContainerPolygon(esriJsonContainerPolygon)
        .setEsriJsonContainedPolygon(esriJsonContainedPolygon)
        .build();
    var expectedResponse = PolygonContainsResponse.newBuilder()
        .setContains(true)
        .build();

    when(arcgisClient.polygonContains(expectedRequest)).thenReturn(expectedResponse);
    assertThat(grpcClientService.polygonContains(esriJsonContainerPolygon, esriJsonContainedPolygon)).isTrue();
  }

  @Test
  void groupEqualPolygons_verifyServiceClientCall() {
    Map<String, String> idToEsriJsonPolygon = new LinkedHashMap<>();
    idToEsriJsonPolygon.put("id 1", "dummy esriJson polygon 1");
    idToEsriJsonPolygon.put("id 2", "dummy esriJson polygon 2");
    idToEsriJsonPolygon.put("id 3", "dummy esriJson polygon 3");

    var expectedRequest = GroupEqualPolygonsRequest.newBuilder()
        .addPolygons(EsriJsonPolygonWithId.newBuilder().setId("id 1").setEsriJsonPolygon("dummy esriJson polygon 1"))
        .addPolygons(EsriJsonPolygonWithId.newBuilder().setId("id 2").setEsriJsonPolygon("dummy esriJson polygon 2"))
        .addPolygons(EsriJsonPolygonWithId.newBuilder().setId("id 3").setEsriJsonPolygon("dummy esriJson polygon 3"))
        .build();
    var expectedResponse = GroupEqualPolygonsResponse.newBuilder()
        .addGroups(EqualPolygonGroup.newBuilder().addAllIds(List.of("id 1", "id 3")))
        .addGroups(EqualPolygonGroup.newBuilder().addIds("id 2"))
        .build();

    when(arcgisClient.groupEqualPolygons(expectedRequest)).thenReturn(expectedResponse);

    assertThat(grpcClientService.groupEqualPolygons(idToEsriJsonPolygon))
        .isEqualTo(List.of(List.of("id 1", "id 3"), List.of("id 2")));
  }

  @Test
  void cropToBoundary_verifyServiceClientCall() {
    var boundaryPolygon = "dummy esriJson boundary polygon";
    var croppedFeatureId = UUID.randomUUID();
    var croppedPolygonId = UUID.randomUUID();
    var removedPolygonId = UUID.randomUUID();
    var insideFeatureId = UUID.randomUUID();
    var insidePolygonId = UUID.randomUUID();

    Map<UUID, String> croppedFeaturePolygons = new LinkedHashMap<>();
    croppedFeaturePolygons.put(croppedPolygonId, "dummy esriJson cropped polygon");
    croppedFeaturePolygons.put(removedPolygonId, "dummy esriJson removed polygon");
    Map<UUID, Map<UUID, String>> featureIdToPolygonIdToEsriJson = new LinkedHashMap<>();
    featureIdToPolygonIdToEsriJson.put(croppedFeatureId, croppedFeaturePolygons);
    featureIdToPolygonIdToEsriJson.put(insideFeatureId, Map.of(insidePolygonId, "dummy esriJson inside polygon"));

    var expectedRequest = CropToBoundaryRequest.newBuilder()
        .addEsriJsonBoundaryPolygons(boundaryPolygon)
        .addFeaturesToBeCropped(FeaturePolygons.newBuilder()
            .setFeatureId(croppedFeatureId.toString())
            .addPolygons(EsriJsonPolygonWithId.newBuilder()
                .setId(croppedPolygonId.toString())
                .setEsriJsonPolygon("dummy esriJson cropped polygon"))
            .addPolygons(EsriJsonPolygonWithId.newBuilder()
                .setId(removedPolygonId.toString())
                .setEsriJsonPolygon("dummy esriJson removed polygon")))
        .addFeaturesToBeCropped(FeaturePolygons.newBuilder()
            .setFeatureId(insideFeatureId.toString())
            .addPolygons(EsriJsonPolygonWithId.newBuilder()
                .setId(insidePolygonId.toString())
                .setEsriJsonPolygon("dummy esriJson inside polygon")))
        .build();
    var response = CropToBoundaryResponse.newBuilder()
        .addFeatureCropResults(FeatureCropResult.newBuilder()
            .setOriginalFeatureId(croppedFeatureId.toString())
            .setIntersectionStatus(IntersectionStatus.CROPPED)
            .addPolygonCropResults(PolygonCropResult.newBuilder()
                .setPolygonId(croppedPolygonId.toString())
                .setStatus(IntersectionStatus.CROPPED)
                .setEsriJsonCroppedPolygon("dummy esriJson cropped result"))
            .addPolygonCropResults(PolygonCropResult.newBuilder()
                .setPolygonId(removedPolygonId.toString())
                .setStatus(IntersectionStatus.FULLY_OUTSIDE)))
        .addFeatureCropResults(FeatureCropResult.newBuilder()
            .setOriginalFeatureId(insideFeatureId.toString())
            .setIntersectionStatus(IntersectionStatus.FULLY_INSIDE))
        .build();

    when(arcgisClient.cropToBoundary(expectedRequest)).thenReturn(response);

    var result = grpcClientService.cropToBoundary(List.of(boundaryPolygon), featureIdToPolygonIdToEsriJson);

    assertThat(result).isEqualTo(Map.of(
        croppedFeatureId, new FeatureCropResultDto(IntersectionStatus.CROPPED, Map.of(
            croppedPolygonId, new PolygonCropResultDto(IntersectionStatus.CROPPED, "dummy esriJson cropped result"),
            removedPolygonId, new PolygonCropResultDto(IntersectionStatus.FULLY_OUTSIDE, ""))),
        insideFeatureId, new FeatureCropResultDto(IntersectionStatus.FULLY_INSIDE, Map.of())
    ));
  }

  @Test
  void find2dOverlappingFeatures() {
    var esriJsonPolygon = "dummy esriJson polygon";
    var overlappingFeatureId = UUID.randomUUID();
    var overlappingPolygonId = UUID.randomUUID();
    var separateFeatureId = UUID.randomUUID();
    var separatePolygonId = UUID.randomUUID();

    Map<UUID, Map<UUID, String>> featureIdToPolygonIdToEsriJson = new LinkedHashMap<>();
    featureIdToPolygonIdToEsriJson.put(
        overlappingFeatureId,
        Map.of(overlappingPolygonId, "dummy esriJson overlapping polygon")
    );
    featureIdToPolygonIdToEsriJson.put(separateFeatureId, Map.of(separatePolygonId, "dummy esriJson separate polygon"));

    var expectedRequest = Find2dOverlappingFeaturesRequest.newBuilder()
        .addEsriJsonPolygons(esriJsonPolygon)
        .addFeaturesToCompare(FeaturePolygons.newBuilder()
            .setFeatureId(overlappingFeatureId.toString())
            .addPolygons(EsriJsonPolygonWithId.newBuilder()
                .setId(overlappingPolygonId.toString())
                .setEsriJsonPolygon("dummy esriJson overlapping polygon")))
        .addFeaturesToCompare(FeaturePolygons.newBuilder()
            .setFeatureId(separateFeatureId.toString())
            .addPolygons(EsriJsonPolygonWithId.newBuilder()
                .setId(separatePolygonId.toString())
                .setEsriJsonPolygon("dummy esriJson separate polygon")))
        .build();
    var response = Find2dOverlappingFeaturesResponse.newBuilder()
        .addOverlappingFeatureIds(overlappingFeatureId.toString())
        .build();

    when(arcgisClient.find2dOverlappingFeatures(expectedRequest)).thenReturn(response);

    var result = grpcClientService.find2dOverlappingFeatures(List.of(esriJsonPolygon), featureIdToPolygonIdToEsriJson);

    assertThat(result).isEqualTo(Set.of(overlappingFeatureId));
  }

  @Test
  void findCrossingLines() {
    var esriJsonPolygon = "dummy esriJson polygon";
    var crossingLine = LineTestUtil.newBuilder().withEsriJson("dummy esriJson crossing line").build();
    var separateLine = LineTestUtil.newBuilder().withEsriJson("dummy esriJson separate line").build();

    var expectedRequest = FindCrossingLinesRequest.newBuilder()
        .addEsriJsonPolygons(esriJsonPolygon)
        .addLines(LineWithId.newBuilder()
            .setId(crossingLine.getId().toString())
            .setPolyLineEsriJson("dummy esriJson crossing line"))
        .addLines(LineWithId.newBuilder()
            .setId(separateLine.getId().toString())
            .setPolyLineEsriJson("dummy esriJson separate line"))
        .build();
    var response = FindCrossingLinesResponse.newBuilder()
        .addCrossingLineIds(crossingLine.getId().toString())
        .build();

    when(arcgisClient.findCrossingLines(expectedRequest)).thenReturn(response);

    var result = grpcClientService.findCrossingLines(List.of(esriJsonPolygon), List.of(crossingLine, separateLine));

    assertThat(result).isEqualTo(Set.of(crossingLine.getId()));
  }

  @Test
  void buildFeaturePolygons() {
    var ed50Feature = FeatureTestUtil.newBuilder().withCoordinateSystem(CoordinateSystem.ED50).build();
    var firstPolygon = PolygonTestUtil.newBuilder().withFeature(ed50Feature).build();
    var firstPolygonFirstLine = LineTestUtil.newBuilder()
        .withPolygon(firstPolygon)
        .withDisplayOrder(1)
        .withEsriJson("first polygon first line")
        .build();
    var firstPolygonSecondLine = LineTestUtil.newBuilder()
        .withPolygon(firstPolygon)
        .withDisplayOrder(2)
        .withEsriJson("first polygon second line")
        .build();
    var secondPolygon = PolygonTestUtil.newBuilder().withFeature(ed50Feature).build();
    var secondPolygonLine = LineTestUtil.newBuilder()
        .withPolygon(secondPolygon)
        .withDisplayOrder(1)
        .withEsriJson("second polygon line")
        .build();
    Map<Polygon, List<Line>> ed50PolygonToLines = new LinkedHashMap<>();
    ed50PolygonToLines.put(firstPolygon, List.of(firstPolygonSecondLine, firstPolygonFirstLine));
    ed50PolygonToLines.put(secondPolygon, List.of(secondPolygonLine));

    var britishNationalGridFeature = FeatureTestUtil.newBuilder()
        .withCoordinateSystem(CoordinateSystem.BRITISH_NATIONAL_GRID)
        .build();
    var thirdPolygon = PolygonTestUtil.newBuilder().withFeature(britishNationalGridFeature).build();
    var thirdPolygonLine = LineTestUtil.newBuilder()
        .withPolygon(thirdPolygon)
        .withDisplayOrder(1)
        .withEsriJson("third polygon line")
        .build();

    var entityBackedFeatures = List.of(
        new EntityBackedFeature(ed50Feature, ed50PolygonToLines),
        new EntityBackedFeature(britishNationalGridFeature, Map.of(thirdPolygon, List.of(thirdPolygonLine)))
    );

    var expectedRequest = BuildFeaturePolygonsRequest.newBuilder()
        .addFeatures(FeaturePolylines.newBuilder()
            .setFeatureId(ed50Feature.getId().toString())
            .setCoordinateSystemWkid(CoordinateSystemUtils.getWkid(CoordinateSystem.ED50))
            .addPolygons(PolygonPolylines.newBuilder()
                .setPolygonId(firstPolygon.getId().toString())
                .addEsriJsonPolylines("first polygon first line")
                .addEsriJsonPolylines("first polygon second line")
            )
            .addPolygons(PolygonPolylines.newBuilder()
                .setPolygonId(secondPolygon.getId().toString())
                .addEsriJsonPolylines("second polygon line")
            )
        )
        .addFeatures(FeaturePolylines.newBuilder()
            .setFeatureId(britishNationalGridFeature.getId().toString())
            .setCoordinateSystemWkid(CoordinateSystemUtils.getWkid(CoordinateSystem.BRITISH_NATIONAL_GRID))
            .addPolygons(PolygonPolylines.newBuilder()
                .setPolygonId(thirdPolygon.getId().toString())
                .addEsriJsonPolylines("third polygon line")
            )
        )
        .build();
    var response = BuildFeaturePolygonsResponse.newBuilder()
        .addFeatures(FeaturePolygons.newBuilder()
            .setFeatureId(ed50Feature.getId().toString())
            .addPolygons(EsriJsonPolygonWithId.newBuilder()
                .setId(firstPolygon.getId().toString())
                .setEsriJsonPolygon("first polygon")
            )
            .addPolygons(EsriJsonPolygonWithId.newBuilder()
                .setId(secondPolygon.getId().toString())
                .setEsriJsonPolygon("second polygon")
            )
        )
        .addFeatures(FeaturePolygons.newBuilder()
            .setFeatureId(britishNationalGridFeature.getId().toString())
            .addPolygons(EsriJsonPolygonWithId.newBuilder()
                .setId(thirdPolygon.getId().toString())
                .setEsriJsonPolygon("third polygon")
            )
        )
        .build();

    when(arcgisClient.buildFeaturePolygons(expectedRequest)).thenReturn(response);

    var result = grpcClientService.buildFeaturePolygons(entityBackedFeatures);

    assertThat(result).isEqualTo(Map.of(
        ed50Feature.getId(), Map.of(
            firstPolygon.getId(), "first polygon",
            secondPolygon.getId(), "second polygon"
        ),
        britishNationalGridFeature.getId(), Map.of(thirdPolygon.getId(), "third polygon")
    ));
  }
}
