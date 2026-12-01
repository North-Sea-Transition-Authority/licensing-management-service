package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uk.co.nstauthority.licensingmanagementservice.duplication.NotDuplicationSource;

@Repository
public interface FurtherInformationRequestRepository
    extends JpaRepository<FurtherInformationRequest, UUID>, NotDuplicationSource {

  boolean existsByApplicationIdAndStatus(UUID applicationId, FurtherInformationRequestStatus status);
}
