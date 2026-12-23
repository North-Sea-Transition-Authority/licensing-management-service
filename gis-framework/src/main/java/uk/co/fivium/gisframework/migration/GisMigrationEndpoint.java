package uk.co.fivium.gisframework.migration;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.actuate.endpoint.annotation.DeleteOperation;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.WriteOperation;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import uk.co.fivium.gisframework.command.CommandJourneyService;
import uk.co.fivium.gisframework.command.FeatureJourneyStateService;
import uk.co.fivium.gisframework.command.OperatorCommandService;
import uk.co.fivium.gisframework.feature.FeatureService;
import uk.co.fivium.gisframework.feature.Layer;
import uk.co.fivium.gisframework.feature.LineService;
import uk.co.fivium.gisframework.feature.PolygonService;
import uk.co.fivium.gisframework.migration.failedshape.FailedShapeMigrationService;
import uk.co.fivium.gisframework.migration.oracle.OracleService;

@Profile("gis-migration")
@Component
@Endpoint(id = "gismigration")
public class GisMigrationEndpoint {

  private static final Logger LOGGER = LoggerFactory.getLogger(GisMigrationEndpoint.class);

  private final FeatureService featureService;
  private final PolygonService polygonService;
  private final LineService lineService;
  private final OracleService oracleService;
  private final MigrationService migrationService;
  private final ReferenceBlockMigrationService referenceBlockMigrationService;
  private final MigrationValidationService migrationValidationService;
  private final FeatureJourneyStateService featureJourneyStateService;
  private final OperatorCommandService operatorCommandService;
  private final CommandJourneyService commandJourneyService;
  private final FailedShapeMigrationService failedShapeMigrationService;

  public GisMigrationEndpoint(
      FeatureService featureService,
      PolygonService polygonService,
      LineService lineService,
      OracleService oracleService,
      MigrationService migrationService,
      ReferenceBlockMigrationService referenceBlockMigrationService,
      MigrationValidationService migrationValidationService,
      FeatureJourneyStateService featureJourneyStateService,
      OperatorCommandService operatorCommandService,
      CommandJourneyService commandJourneyService,
      FailedShapeMigrationService failedShapeMigrationService
  ) {
    this.featureService = featureService;
    this.polygonService = polygonService;
    this.lineService = lineService;
    this.oracleService = oracleService;
    this.migrationService = migrationService;
    this.referenceBlockMigrationService = referenceBlockMigrationService;
    this.migrationValidationService = migrationValidationService;
    this.featureJourneyStateService = featureJourneyStateService;
    this.operatorCommandService = operatorCommandService;
    this.commandJourneyService = commandJourneyService;
    this.failedShapeMigrationService = failedShapeMigrationService;
  }

  @WriteOperation
  public void migrate() {
    LOGGER.info("GIS migration started");

    LOGGER.info("Root block migration starting");
    migrateBlocksAndSubareasForOrderNumber(10);

    LOGGER.info("Redefinition point migration starting");
    migrateBlocksAndSubareasForOrderNumber(15);

    LOGGER.info("Block change migration starting");
    migrateBlocksAndSubareasForOrderNumber(20);

    LOGGER.info("Subarea migration starting");
    migrateBlocksAndSubareasForOrderNumber(30);

    LOGGER.info("Block and subarea validation starting");
    migrationValidationService.childAndParentValidation(Layer.BLOCKS);
    migrationValidationService.childAndParentValidation(Layer.SUBAREAS);
    migrationValidationService.verifySubareasTopologicallyEqualToBlock();

    LOGGER.info("Retention area migration starting");
    migrateBlocksAndSubareasForOrderNumber(40);

    LOGGER.info("Retention area validation starting");
    migrationValidationService.validateRetentionArea();

    LOGGER.info("Reference block migration starting");
    for (var batch : getShapeSiIdBatches(50)) {
      referenceBlockMigrationService.migrate(oracleService.getEntityBackedOracleShapesByIdsIn(batch));
    }

    LOGGER.info("Reference block validation starting");
    migrationValidationService.validateReferenceBlocks();

    LOGGER.info("GIS migration finished");
  }

  private void migrateBlocksAndSubareasForOrderNumber(int orderNumber) {
    for (var batch : getShapeSiIdBatches(orderNumber)) {
      migrationService.migrateBlocksAndSubarea(oracleService.getEntityBackedOracleShapesByIdsIn(batch));
    }
  }

  private List<List<Integer>> getShapeSiIdBatches(int orderNumber) {
    return MigrationBatchUtil.partition(
        oracleService.getShapeSiIdsForMigrationOrderNumber(orderNumber),
        MigrationBatchUtil.BATCH_SIZE
    );
  }

  @DeleteOperation
  @Transactional
  public void clearDown() {
    LOGGER.info("GIS migration clear down started");

    featureJourneyStateService.deleteAll();
    lineService.deleteAll();
    polygonService.deleteAll();
    featureService.deleteAll();
    operatorCommandService.deleteAll();
    commandJourneyService.deleteAll();
    failedShapeMigrationService.deleteAll();

    LOGGER.info("GIS migration clear down finished");
  }
}
