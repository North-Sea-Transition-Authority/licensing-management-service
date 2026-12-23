package uk.co.fivium.gisframework.migration.failedshape;

import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
interface FailedShapeMigrationRepository extends ListCrudRepository<FailedShapeMigration, Integer> {
}
