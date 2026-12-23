package uk.co.fivium.gisframework.migration;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.gisframework.command.CommandJourneyService;
import uk.co.fivium.gisframework.command.FeatureJourneyStateService;
import uk.co.fivium.gisframework.command.OperatorCommandService;
import uk.co.fivium.gisframework.feature.FeatureService;
import uk.co.fivium.gisframework.feature.Layer;
import uk.co.fivium.gisframework.feature.LineService;
import uk.co.fivium.gisframework.feature.PolygonService;
import uk.co.fivium.gisframework.migration.failedshape.FailedShapeMigrationService;
import uk.co.fivium.gisframework.migration.oracle.EntityBackedOracleShape;
import uk.co.fivium.gisframework.migration.oracle.OracleService;
import uk.co.fivium.gisframework.migration.oracle.OracleShapeTestUtil;

@ExtendWith(MockitoExtension.class)
class GisMigrationEndpointTest {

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
  private ReferenceBlockMigrationService referenceBlockMigrationService;

  @Mock
  private MigrationValidationService migrationValidationService;

  @Mock
  private FeatureJourneyStateService featureJourneyStateService;

  @Mock
  private OperatorCommandService operatorCommandService;

  @Mock
  private CommandJourneyService commandJourneyService;

  @Mock
  private FailedShapeMigrationService failedShapeMigrationService;

  @InjectMocks
  private GisMigrationEndpoint gisMigrationEndpoint;

  @Test
  void migrate() {
    var rootBlocks = stubShapesForOrderNumber(10, 1);
    var redefinitionPoints = stubShapesForOrderNumber(15, 2);
    var blockChanges = stubShapesForOrderNumber(20, 3);
    var subAreas = stubShapesForOrderNumber(30, 4);
    final var retentionAreas = stubShapesForOrderNumber(40, 5);
    final var referenceBlocks = stubShapesForOrderNumber(50, 6);

    gisMigrationEndpoint.migrate();

    var inOrder = inOrder(migrationService, migrationValidationService, referenceBlockMigrationService);
    inOrder.verify(migrationService).migrateBlocksAndSubarea(rootBlocks);
    inOrder.verify(migrationService).migrateBlocksAndSubarea(redefinitionPoints);
    inOrder.verify(migrationService).migrateBlocksAndSubarea(blockChanges);
    inOrder.verify(migrationService).migrateBlocksAndSubarea(subAreas);
    inOrder.verify(migrationValidationService).childAndParentValidation(Layer.BLOCKS);
    inOrder.verify(migrationValidationService).childAndParentValidation(Layer.SUBAREAS);
    inOrder.verify(migrationValidationService).verifySubareasTopologicallyEqualToBlock();
    inOrder.verify(migrationService).migrateBlocksAndSubarea(retentionAreas);
    inOrder.verify(migrationValidationService).validateRetentionArea();
    inOrder.verify(referenceBlockMigrationService).migrate(referenceBlocks);
    inOrder.verify(migrationValidationService).validateReferenceBlocks();
    inOrder.verifyNoMoreInteractions();
  }

  @Test
  void migrate_whenOrderNumberHasMoreShapesThanBatchSize_thenMigratesShapesInBatches() {
    var shapeSiIds = IntStream.rangeClosed(1, MigrationBatchUtil.BATCH_SIZE + 1).boxed().toList();
    var firstBatchIds = shapeSiIds.subList(0, MigrationBatchUtil.BATCH_SIZE);
    var secondBatchIds = List.of(MigrationBatchUtil.BATCH_SIZE + 1);
    var firstBatchShapes = firstBatchIds.stream().map(this::entityBackedOracleShapeWithShapeSiId).toList();
    var secondBatchShapes = List.of(entityBackedOracleShapeWithShapeSiId(MigrationBatchUtil.BATCH_SIZE + 1));

    when(oracleService.getShapeSiIdsForMigrationOrderNumber(10)).thenReturn(shapeSiIds);
    when(oracleService.getEntityBackedOracleShapesByIdsIn(firstBatchIds)).thenReturn(firstBatchShapes);
    when(oracleService.getEntityBackedOracleShapesByIdsIn(secondBatchIds)).thenReturn(secondBatchShapes);

    gisMigrationEndpoint.migrate();

    var inOrder = inOrder(migrationService);
    inOrder.verify(migrationService).migrateBlocksAndSubarea(firstBatchShapes);
    inOrder.verify(migrationService).migrateBlocksAndSubarea(secondBatchShapes);
    inOrder.verifyNoMoreInteractions();
  }

  @Test
  void clearDown() {
    gisMigrationEndpoint.clearDown();

    var inOrder = inOrder(
        featureJourneyStateService,
        lineService,
        polygonService,
        featureService,
        operatorCommandService,
        commandJourneyService,
        failedShapeMigrationService
    );
    inOrder.verify(featureJourneyStateService).deleteAll();
    inOrder.verify(lineService).deleteAll();
    inOrder.verify(polygonService).deleteAll();
    inOrder.verify(featureService).deleteAll();
    inOrder.verify(operatorCommandService).deleteAll();
    inOrder.verify(commandJourneyService).deleteAll();
    inOrder.verify(failedShapeMigrationService).deleteAll();
    inOrder.verifyNoMoreInteractions();
    verifyNoInteractions(oracleService, migrationService, referenceBlockMigrationService, migrationValidationService);
  }

  private List<EntityBackedOracleShape> stubShapesForOrderNumber(int orderNumber, Integer shapeSiId) {
    var shapes = List.of(entityBackedOracleShapeWithShapeSiId(shapeSiId));
    when(oracleService.getShapeSiIdsForMigrationOrderNumber(orderNumber)).thenReturn(List.of(shapeSiId));
    when(oracleService.getEntityBackedOracleShapesByIdsIn(List.of(shapeSiId))).thenReturn(shapes);
    return shapes;
  }

  private EntityBackedOracleShape entityBackedOracleShapeWithShapeSiId(Integer shapeSiId) {
    return new EntityBackedOracleShape(
        OracleShapeTestUtil.newBuilder().withShapeSiId(shapeSiId).build(),
        Map.of(),
        Map.of()
    );
  }
}
