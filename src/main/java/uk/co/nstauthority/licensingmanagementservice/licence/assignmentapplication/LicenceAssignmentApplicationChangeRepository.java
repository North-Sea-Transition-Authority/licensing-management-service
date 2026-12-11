package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uk.co.nstauthority.licensingmanagementservice.duplication.NotDuplicationSource;

@Repository
interface LicenceAssignmentApplicationChangeRepository
    extends JpaRepository<LicenceAssignmentApplicationChange, UUID>, NotDuplicationSource {

  List<LicenceAssignmentApplicationChange> findAllByApplicationLicence(
      LicenceAssignmentApplicationLicence applicationLicence
  );

  List<LicenceAssignmentApplicationChange> findAllByApplicationLicenceIn(
      Collection<LicenceAssignmentApplicationLicence> applicationLicences
  );

  List<LicenceAssignmentApplicationChange> findAllByApplicationLicence_ApplicationDetail(
      LicenceAssignmentApplicationDetail applicationDetail
  );
}
