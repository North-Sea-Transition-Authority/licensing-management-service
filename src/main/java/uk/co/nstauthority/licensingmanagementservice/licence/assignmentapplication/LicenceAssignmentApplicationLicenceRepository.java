package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uk.co.nstauthority.licensingmanagementservice.duplication.NotDuplicationSource;

@Repository
interface LicenceAssignmentApplicationLicenceRepository
    extends JpaRepository<LicenceAssignmentApplicationLicence, UUID>, NotDuplicationSource {

  List<LicenceAssignmentApplicationLicence> findAllByApplicationDetailOrderByDisplayOrder(
      LicenceAssignmentApplicationDetail applicationDetail
  );
}
