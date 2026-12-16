package uk.co.nstauthority.licensingmanagementservice.migration.pears;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import uk.co.nstauthority.licensingmanagementservice.util.IntegrationTest;

/**
 * The gis-framework GIS migration builds its Oracle datasource from the {@code pears.datasource} properties,
 * but logs in as its own user, so each needs its own datasource. Both once named their beans {@code oracleDataSource}
 * and {@code oracleDataSourceProperties}, which stopped the application starting whenever PEARS
 * credentials and the {@code gis-migration} profile were present together.
 *
 * <p>This boots the context with both, so a future clash between the two fails the build.
 *
 * <p>Both Oracle datasources are {@code defaultCandidate = false}, so Spring Boot's
 * {@code DataSourceAutoConfiguration} still supplies the application's own {@code dataSource} and
 * nothing has to be marked {@code @Primary} to disambiguate them.
 *
 * <p>Neither Oracle datasource is ever connected to: the properties below describe unreachable hosts,
 * and {@code pears.datasource.hikari.initialization-fail-timeout=-1} keeps Hikari from probing at startup.
 */
@IntegrationTest
@ActiveProfiles({"development", "integration-test", "gis-migration"})
@TestPropertySource(properties = {
    "pears.datasource.url=jdbc:postgresql://pears.invalid:5432/pears",
    "pears.datasource.username=pears-never-connected-to",
    "pears.datasource.password=never-connected-to",
    "pears.datasource.driver-class-name=org.postgresql.Driver"
})
class PearsAndGisOracleDatasourceIntegrationTest {

  @Autowired
  private ApplicationContext applicationContext;

  @Test
  void gisMigrationReusesThePearsUrlAndPasswordWithItsOwnUsername() throws SQLException {
    var pearsDataSource = applicationContext.getBean("pearsDataSource", DataSource.class).unwrap(HikariDataSource.class);
    var gisOracleDataSource = applicationContext.getBean("oracleDataSource", DataSource.class).unwrap(HikariDataSource.class);

    assertThat(List.of(pearsDataSource, gisOracleDataSource))
        .extracting(HikariDataSource::getJdbcUrl, HikariDataSource::getUsername, HikariDataSource::getPassword)
        .containsExactly(
            tuple("jdbc:postgresql://pears.invalid:5432/pears", "pears-never-connected-to", "never-connected-to"), // trufflehog:ignore
            tuple("jdbc:postgresql://pears.invalid:5432/pears", "LMS_GIS_MIGRATION", "never-connected-to")// trufflehog:ignore
        );
  }

  @Test
  void theApplicationsOwnDatasourceIsTheAutoConfiguredOne() {
    var injectedByType = applicationContext.getBean(DataSource.class);

    assertThat(applicationContext.getBeanNamesForType(DataSource.class))
        .containsExactlyInAnyOrder("dataSource", "pearsDataSource", "oracleDataSource");
    assertThat(injectedByType).isSameAs(applicationContext.getBean("dataSource", DataSource.class));
  }

  @Test
  void pearsAndGisMigrationEachGetTheirOwnDatasource() {
    var pearsDataSource = applicationContext.getBean("pearsDataSource", DataSource.class);
    var gisOracleDataSource = applicationContext.getBean("oracleDataSource", DataSource.class);

    assertThat(pearsDataSource).isNotSameAs(gisOracleDataSource);
  }
}
