package uk.co.nstauthority.licensingmanagementservice.caseevent;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uk.co.nstauthority.licensingmanagementservice.duplication.NotDuplicationSource;

@Repository
public interface CaseEventRepository extends JpaRepository<CaseEvent, UUID>, NotDuplicationSource {

  List<CaseEvent> findByApplicationIdOrderByEventInstantDesc(UUID applicationId);

  List<CaseEvent> findByApplicationIdAndEventTypeInOrderByEventInstantDesc(
      UUID applicationId,
      Collection<CaseEventType> eventTypes
  );

  List<CaseEvent> findByApplicationIdAndEventTypeInAndEventInstantAfter(
      UUID applicationId,
      Collection<CaseEventType> eventTypes,
      Instant after
  );
}
