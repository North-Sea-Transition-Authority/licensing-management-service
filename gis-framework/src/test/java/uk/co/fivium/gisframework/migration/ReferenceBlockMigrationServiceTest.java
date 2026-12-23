package uk.co.fivium.gisframework.migration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.gisframework.feature.FeatureService;
import uk.co.fivium.gisframework.feature.FeatureTestUtil;
import uk.co.fivium.gisframework.feature.Layer;
import uk.co.fivium.gisframework.feature.LineService;
import uk.co.fivium.gisframework.feature.LineTestUtil;
import uk.co.fivium.gisframework.feature.PolygonService;
import uk.co.fivium.gisframework.feature.PolygonTestUtil;
import uk.co.fivium.gisframework.grpc.GrpcClientService;
import uk.co.fivium.gisframework.migration.failedshape.FailedShapeMigrationService;
import uk.co.fivium.gisframework.migration.oracle.AttributeLevel;
import uk.co.fivium.gisframework.migration.oracle.EntityBackedOracleShape;
import uk.co.fivium.gisframework.migration.oracle.OracleBoundaryLineTestUtil;
import uk.co.fivium.gisframework.migration.oracle.OracleBoundaryLineWithRing;
import uk.co.fivium.gisframework.migration.oracle.OraclePolygonBoundaryTestUtil;
import uk.co.fivium.gisframework.migration.oracle.OracleService;
import uk.co.fivium.gisframework.migration.oracle.OracleShapePolygonTestUtil;
import uk.co.fivium.gisframework.migration.oracle.OracleShapeTestUtil;
import uk.co.fivium.grpc.gis.CoordinateSystem;
import uk.co.fivium.grpc.gis.LineNavigationType;

@ExtendWith(MockitoExtension.class)
class ReferenceBlockMigrationServiceTest {

  @Mock
  private GrpcClientService grpcClientService;

  @Mock
  private FeatureService featureService;

  @Mock
  private PolygonService polygonService;

  @Mock
  private LineService lineService;

  @Mock
  private OracleService oracleService;

  @Mock
  private MigrationService migrationService;

  @Mock
  private FailedShapeMigrationService failedShapeMigrationService;

  @InjectMocks
  private ReferenceBlockMigrationService referenceBlockMigrationService;

  @Test
  void migrate_whenShapeSrsIsEtrs89Ds_thenSavesFailedShapeMigration() {
    var shape = OracleShapeTestUtil.newBuilder()
        .withShapeSiId(1)
        .withShapeSrs("ETRS89_DS")
        .build();
    var entityBackedShape = new EntityBackedOracleShape(shape, Map.of(), Map.of());

    referenceBlockMigrationService.migrate(List.of(entityBackedShape));

    verify(failedShapeMigrationService).saveFailedShapeMigration(1, List.of("Skipping ShapeSiId 1 due to ETRS89_DS"));
    verifyNoInteractions(migrationService);
  }

  @Test
  void migrate_whenShapeFailsToMigrate_thenSavesFailedShapeMigration() {
    var shape = OracleShapeTestUtil.newBuilder()
        .withShapeSiId(1)
        .withShapeSrs("ED 50")
        .build();
    var entityBackedShape = new EntityBackedOracleShape(shape, Map.of(), Map.of());
    when(migrationService.migrateFeature(entityBackedShape)).thenThrow(new IllegalStateException("some error"));

    referenceBlockMigrationService.migrate(List.of(entityBackedShape));

    verify(failedShapeMigrationService).saveFailedShapeMigration(1, List.of("Error while migrating shape si id 1: some error"));
  }

  @Test
  void migrate_whenShapeMigrates_thenDoesNotSaveFailedShapeMigration() {
    var shape = OracleShapeTestUtil.newBuilder()
        .withShapeSiId(1)
        .withShapeSrs("ED 50")
        .build();
    var oraclePolygon = OracleShapePolygonTestUtil.newBuilder()
        .withPolygonSidId(10)
        .withFeatureOffsetHighM(100L)
        .withFeatureOffsetLowM(0L)
        .build();
    var boundary = OraclePolygonBoundaryTestUtil.newBuilder()
        .withBoundarySidId(20)
        .build();
    var oracleLine = OracleBoundaryLineTestUtil.newBuilder()
        .withLineSidId(100)
        .withOraclePolygonBoundaryId(20)
        .withConnectionOrder(1L)
        .withLineNavigationType(LineNavigationType.GEODESIC)
        .build();
    var entityBackedShape = new EntityBackedOracleShape(
        shape,
        Map.of(oraclePolygon, List.of(boundary)),
        Map.of(boundary, List.of(oracleLine))
    );

    var feature = FeatureTestUtil.newBuilder()
        .withCoordinateSystem(CoordinateSystem.ED50)
        .build();
    var polygon = PolygonTestUtil.newBuilder()
        .withFeature(feature)
        .build();
    var licenceBlock = FeatureTestUtil.newBuilder().build();
    var licenceLine = LineTestUtil.newBuilder()
        .withNavigationType(LineNavigationType.GEODESIC)
        .build();

    when(featureService.findAllByAttribute("LAYER", Layer.BLOCKS.name())).thenReturn(List.of(licenceBlock));
    when(migrationService.migrateFeature(entityBackedShape)).thenReturn(feature);
    when(featureService.findLicenseBlocksForRefBlock(feature, List.of(licenceBlock))).thenReturn(List.of(licenceBlock));
    when(lineService.findAllByFeatureIn(List.of(licenceBlock))).thenReturn(List.of(licenceLine));
    when(oracleService.getIdToAttributeMapForSiIdAndLevel(List.of(10), AttributeLevel.SHAPE_POLYGON)).thenReturn(Map.of());
    when(migrationService.migratePolygon(10, feature, 100L, 0L, new HashMap<>())).thenReturn(polygon);
    when(grpcClientService.migrateReferenceBlock(
        List.of(new OracleBoundaryLineWithRing(oracleLine, 0)),
        CoordinateSystem.ED50,
        List.of(licenceLine)
    )).thenReturn(Map.of(100, "esri json"));

    referenceBlockMigrationService.migrate(List.of(entityBackedShape));

    var expectedLine = LineTestUtil.newBuilder()
        .withId(null)
        .withLegacyId(100)
        .withAttributes(Map.of())
        .withPolygon(polygon)
        .withNavigationType(LineNavigationType.GEODESIC)
        .withEsriJson("esri json")
        .withRingNumber(0)
        .withDisplayOrder(1)
        .build();

    verify(featureService).saveFeature(feature);
    verify(polygonService).savePolygon(polygon);
    verify(lineService).saveLines(assertArg(lines ->
        assertThat(lines)
            .usingRecursiveComparison()
            .isEqualTo(List.of(expectedLine))
    ));
    verifyNoInteractions(failedShapeMigrationService);
  }

  @Test
  void migrateRefBlockLines() {
    var feature = FeatureTestUtil.newBuilder()
        .withCoordinateSystem(CoordinateSystem.ED50)
        .build();

    var polygon = PolygonTestUtil.newBuilder()
        .withFeature(feature)
        .build();

    var boundary1 = OraclePolygonBoundaryTestUtil.newBuilder()
        .withBoundarySidId(10)
        .build();
    var boundary2 = OraclePolygonBoundaryTestUtil.newBuilder()
        .withBoundarySidId(20)
        .build();

    var oracleLine1 = OracleBoundaryLineTestUtil.newBuilder()
        .withLineSidId(100)
        .withOraclePolygonBoundaryId(boundary1.getBoundarySidId())
        .withConnectionOrder(1L)
        .withLineNavigationType(LineNavigationType.GEODESIC)
        .build();
    var oracleLine2 = OracleBoundaryLineTestUtil.newBuilder()
        .withLineSidId(200)
        .withOraclePolygonBoundaryId(boundary2.getBoundarySidId())
        .withConnectionOrder(2L)
        .withLineNavigationType(LineNavigationType.LOXODROME)
        .build();
    var skippedOracleLine = OracleBoundaryLineTestUtil.newBuilder()
        .withLineSidId(300)
        .withOraclePolygonBoundaryId(boundary2.getBoundarySidId())
        .withConnectionOrder(3L)
        .withLineNavigationType(LineNavigationType.GEODESIC)
        .build();

    var entityBackedShape = new EntityBackedOracleShape(
        OracleShapeTestUtil.newBuilder().build(),
        Map.of(),
        Map.of(
            boundary1, List.of(oracleLine1),
            boundary2, List.of(oracleLine2, skippedOracleLine)
        )
    );

    var licenseLine = LineTestUtil.newBuilder()
        .withEsriJson("license esri json")
        .withNavigationType(LineNavigationType.GEODESIC)
        .build();

    var expectedLinesWithRing = List.of(
        new OracleBoundaryLineWithRing(oracleLine1, 0),
        new OracleBoundaryLineWithRing(oracleLine2, 1),
        new OracleBoundaryLineWithRing(skippedOracleLine, 1)
    );

    when(grpcClientService.migrateReferenceBlock(expectedLinesWithRing, CoordinateSystem.ED50, List.of(licenseLine)))
        .thenReturn(Map.of(
            100, "esri json 1",
            200, "esri json 2"
        ));

    var result = referenceBlockMigrationService.migrateRefBlockLines(
        feature,
        polygon,
        List.of(boundary1, boundary2),
        entityBackedShape,
        List.of(licenseLine)
    );

    var expectedLine1 = LineTestUtil.newBuilder()
        .withId(null)
        .withLegacyId(100)
        .withAttributes(Map.of())
        .withPolygon(polygon)
        .withNavigationType(LineNavigationType.GEODESIC)
        .withEsriJson("esri json 1")
        .withRingNumber(0)
        .withDisplayOrder(1)
        .build();

    var expectedLine2 = LineTestUtil.newBuilder()
        .withId(null)
        .withLegacyId(200)
        .withAttributes(Map.of())
        .withPolygon(polygon)
        .withNavigationType(LineNavigationType.LOXODROME)
        .withEsriJson("esri json 2")
        .withRingNumber(1)
        .withDisplayOrder(2)
        .build();

    assertThat(result).usingRecursiveComparison().isEqualTo(List.of(expectedLine1, expectedLine2));

    verify(grpcClientService).migrateReferenceBlock(expectedLinesWithRing, CoordinateSystem.ED50, List.of(licenseLine));
  }
}
