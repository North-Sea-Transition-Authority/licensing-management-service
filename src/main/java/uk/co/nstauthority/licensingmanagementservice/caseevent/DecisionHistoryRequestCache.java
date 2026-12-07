package uk.co.nstauthority.licensingmanagementservice.caseevent;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import uk.co.nstauthority.licensingmanagementservice.mvc.RequestScopedCache;

// Used through CaseEventService so the action rules share one query per request
@Component
public class DecisionHistoryRequestCache extends RequestScopedCache<UUID, DecisionHistory> {

  // DECISION_RECORDED plus every event that changes the DSP
  private static final Set<CaseEventType> EVENT_TYPES = eventTypes();

  private final CaseEventRepository caseEventRepository;

  public DecisionHistoryRequestCache(CaseEventRepository caseEventRepository) {
    this.caseEventRepository = caseEventRepository;
  }

  private static Set<CaseEventType> eventTypes() {
    var eventTypes = EnumSet.copyOf(CaseEventType.DSP_CHANGE_TYPES);
    eventTypes.add(CaseEventType.DECISION_RECORDED);
    return eventTypes;
  }

  public DecisionHistory getByApplicationId(UUID applicationId) {
    return get(applicationId);
  }

  /**
   * Works out whether a decision has been recorded, and whether the DSP has changed since.
   *
   * <p>Reads the DECISION_RECORDED and DSP change events newest first and stops at the first
   * DECISION_RECORDED. Every event passed on the way is a DSP change made after that decision.
   *
   * <p>No DECISION_RECORDED means no decision has been recorded, so the result is (false, false).
   * A corrected decision that is resubmitted writes a new DECISION_RECORDED, which resets the DSP changed flag.
   */
  @Override
  protected DecisionHistory load(UUID applicationId) {
    var dspChanged = false;

    var events = caseEventRepository
        .findByApplicationIdAndEventTypeInOrderByEventInstantDesc(applicationId, EVENT_TYPES);

    for (var event : events) {
      if (event.getEventType() == CaseEventType.DECISION_RECORDED) {
        return new DecisionHistory(true, dspChanged);
      }

      dspChanged = true;
    }

    return new DecisionHistory(false, false);
  }
}
