package uk.co.fivium.gisframework.migration.failedshape;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FailedShapeMigrationServiceTest {

  private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");

  @Mock
  private FailedShapeMigrationRepository failedShapeMigrationRepository;

  private FailedShapeMigrationService failedShapeMigrationService;

  @BeforeEach
  void setUp() {
    failedShapeMigrationService = new FailedShapeMigrationService(
        failedShapeMigrationRepository,
        Clock.fixed(NOW, ZoneOffset.UTC)
    );
  }

  @Test
  void saveFailedShapeMigration() {
    var expectedFailedShapeMigration = new FailedShapeMigration();
    expectedFailedShapeMigration.setSiId(1);
    expectedFailedShapeMigration.setErrors(List.of("error 1", "error 2"));
    expectedFailedShapeMigration.setFailedAt(NOW);

    failedShapeMigrationService.saveFailedShapeMigration(1, List.of("error 1", "error 2"));

    verify(failedShapeMigrationRepository).save(assertArg(failedShapeMigration ->
        assertThat(failedShapeMigration)
            .usingRecursiveComparison()
            .isEqualTo(expectedFailedShapeMigration)
    ));
  }

  @Test
  void deleteAll() {
    failedShapeMigrationService.deleteAll();

    verify(failedShapeMigrationRepository).deleteAll();
  }
}
