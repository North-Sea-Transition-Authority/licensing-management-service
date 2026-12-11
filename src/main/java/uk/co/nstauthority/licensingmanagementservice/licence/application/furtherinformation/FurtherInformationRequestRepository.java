package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uk.co.nstauthority.licensingmanagementservice.duplication.NotDuplicationSource;

@Repository
public interface FurtherInformationRequestRepository
    extends JpaRepository<FurtherInformationRequest, UUID>, NotDuplicationSource {

  boolean existsByApplicationIdAndStatus(UUID applicationId, FurtherInformationRequestStatus status);

  List<FurtherInformationRequest> findByApplicationIdOrderByRequestedInstantDesc(UUID applicationId);

  List<FurtherInformationRequest> findByApplicationIdInAndStatus(
      Collection<UUID> applicationIds,
      FurtherInformationRequestStatus status
  );
}
