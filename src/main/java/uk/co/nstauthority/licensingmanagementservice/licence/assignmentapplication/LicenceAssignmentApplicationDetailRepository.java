package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uk.co.nstauthority.licensingmanagementservice.duplication.NotDuplicationSource;

@Repository
interface LicenceAssignmentApplicationDetailRepository
    extends JpaRepository<LicenceAssignmentApplicationDetail, UUID>, NotDuplicationSource {
}
