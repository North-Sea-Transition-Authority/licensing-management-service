package uk.co.nstauthority.licensingmanagementservice.caseevent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DecisionHistoryRequestCacheTest {

  private static final UUID APPLICATION_ID = UUID.randomUUID();

  @Mock
  private CaseEventRepository caseEventRepository;

  @InjectMocks
  private DecisionHistoryRequestCache decisionHistoryRequestCache;

  @ParameterizedTest
  @EnumSource(value = CaseEventType.class, names = {"DSP_CORRECTED", "DSP_ADDENDUM_UPLOADED", "DSP_ADDENDUM_CORRECTED"})
  void getByApplicationId_whenDspChangedAfterDecisionRecorded(CaseEventType dspChange) {
    givenEventsNewestFirst(dspChange, CaseEventType.DECISION_RECORDED, CaseEventType.DSP_CORRECTED);

    assertThat(decisionHistoryRequestCache.getByApplicationId(APPLICATION_ID))
        .isEqualTo(new DecisionHistory(true, true));
  }

  @Test
  void getByApplicationId_whenDspOnlyChangedBeforeDecisionRecorded() {
    givenEventsNewestFirst(CaseEventType.DECISION_RECORDED, CaseEventType.DSP_ADDENDUM_UPLOADED);

    assertThat(decisionHistoryRequestCache.getByApplicationId(APPLICATION_ID))
        .isEqualTo(new DecisionHistory(true, false));
  }

  @Test
  void getByApplicationId_whenDecisionNeverRecorded() {
    givenEventsNewestFirst(CaseEventType.DSP_CORRECTED);

    assertThat(decisionHistoryRequestCache.getByApplicationId(APPLICATION_ID))
        .isEqualTo(new DecisionHistory(false, false));
  }

  private void givenEventsNewestFirst(CaseEventType... eventTypes) {
    var caseEvents = Arrays.stream(eventTypes)
        .map(eventType -> new CaseEvent(
            APPLICATION_ID, eventType, Instant.now(), new CaseEventUser(10L, null, false), null))
        .toList();
    when(caseEventRepository.findByApplicationIdAndEventTypeInOrderByEventInstantDesc(
        eq(APPLICATION_ID), anyCollection()))
        .thenReturn(caseEvents);
  }
}
