package uk.co.fivium.gisframework.migration.failedshape;

import java.time.Clock;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Profile("gis-migration")
@Service
public class FailedShapeMigrationService {

  private final FailedShapeMigrationRepository failedShapeMigrationRepository;
  private final Clock clock;

  public FailedShapeMigrationService(
      FailedShapeMigrationRepository failedShapeMigrationRepository,
      Clock clock
  ) {
    this.failedShapeMigrationRepository = failedShapeMigrationRepository;
    this.clock = clock;
  }

  @Transactional
  public void saveFailedShapeMigration(Integer siId, List<String> errors) {
    var failedShapeMigration = new FailedShapeMigration();
    failedShapeMigration.setSiId(siId);
    failedShapeMigration.setErrors(errors);
    failedShapeMigration.setFailedAt(clock.instant());
    failedShapeMigrationRepository.save(failedShapeMigration);
  }

  @Transactional
  public void deleteAll() {
    failedShapeMigrationRepository.deleteAll();
  }
}
