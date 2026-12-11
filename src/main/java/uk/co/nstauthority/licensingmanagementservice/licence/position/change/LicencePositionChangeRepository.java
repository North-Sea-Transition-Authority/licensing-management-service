package uk.co.nstauthority.licensingmanagementservice.licence.position.change;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uk.co.nstauthority.licensingmanagementservice.duplication.NotDuplicationSource;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionStatus;

@Repository
public interface LicencePositionChangeRepository extends JpaRepository<LicencePositionChange, UUID>, NotDuplicationSource {

  List<LicencePositionChange> findByLicencePositionIn(Collection<LicencePosition> licencePositions);

  List<LicencePositionChange> findByLicencePosition_Id(UUID licencePositionId);

  @EntityGraph(attributePaths = {"licencePosition", "licencePosition.licence", "licencePosition.licenceTransaction"})
  List<LicencePositionChange> findByLicencePosition_Status(LicencePositionStatus licencePositionStatus);
}