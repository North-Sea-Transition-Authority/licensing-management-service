package uk.co.nstauthority.licensingmanagementservice.licence.schedule.otherscheduleevent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static uk.co.nstauthority.licensingmanagementservice.licence.schedule.otherscheduleevent.OtherScheduleEventDateOption.WITHIN_A_PHASE;
import static uk.co.nstauthority.licensingmanagementservice.licence.schedule.otherscheduleevent.OtherScheduleEventDateOption.WITHIN_A_TERM;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.ScheduleState;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.eventcomments.EventCommentService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulephase.LicenceSchedulePhase;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduleterm.LicenceScheduleTerm;

@ExtendWith(MockitoExtension.class)
class OtherScheduleEventServiceTest {

  @Mock
  private OtherScheduleEventRepository otherScheduleEventRepository;

  @Mock
  private EventCommentService eventCommentService;

  @InjectMocks
  private OtherScheduleEventService otherScheduleEventService;

  @Test
  void getOtherScheduleEventByIdOrThrow() {
    var event = new OtherScheduleEvent();
    event.setId(UUID.randomUUID());

    when(otherScheduleEventRepository.findById(event.getId())).thenReturn(Optional.of(event));

    assertThat(otherScheduleEventService.getOtherScheduleEventByIdOrThrow(event.getId())).isEqualTo(event);
  }

  @Test
  void getOtherScheduleEvents() {
    var detail = new LicenceScheduleDetail();

    otherScheduleEventService.getOtherScheduleEvents(detail);

    verify(otherScheduleEventRepository).findAllByLicenceScheduleDetail(detail);
  }

  @Test
  void saveScheduleEvents() {
    var eventList = List.of(new OtherScheduleEvent());

    otherScheduleEventService.saveScheduleEvents(eventList);

    verify(otherScheduleEventRepository).saveAll(eventList);
  }

  @Test
  void getScheduleEventsByTermAndDateOption() {
    var term = new LicenceScheduleTerm();

    otherScheduleEventService.getScheduleEventsByTermAndDateOption(term, OtherScheduleEventDateOption.RELATIVE_DATE);

    verify(otherScheduleEventRepository).findAllByLicenceScheduleTermAndDateOption(term, OtherScheduleEventDateOption.RELATIVE_DATE);
  }

  @Test
  void getScheduleEventsByPhaseAndDateOption() {
    var phase = new LicenceSchedulePhase();

    otherScheduleEventService.getScheduleEventsByPhaseAndDateOption(phase, OtherScheduleEventDateOption.RELATIVE_DATE);

    verify(otherScheduleEventRepository).findAllByLicenceSchedulePhaseAndDateOption(phase, OtherScheduleEventDateOption.RELATIVE_DATE);
  }

  @Test
  void getScheduleEventsByDateRangeFor_term() {
    var licenceScheduleDetail = new LicenceScheduleDetail();
    var startDate = LocalDate.now();
    var endDate = LocalDate.now();

    var term = new LicenceScheduleTerm();
    term.setLicenceScheduleDetail(licenceScheduleDetail);
    term.setStartDate(startDate);
    term.setEndDate(endDate);

    otherScheduleEventService.getScheduleEventsByDateRangeFor(term);

    verify(otherScheduleEventRepository).findAllByLicenceScheduleDetailAndEventDateBetween(
        licenceScheduleDetail,
        startDate,
        endDate
    );
  }

  @Test
  void getScheduleEventsByDateRangeFor_phase() {
    var licenceScheduleDetail = new LicenceScheduleDetail();
    var startDate = LocalDate.now();
    var endDate = LocalDate.now();

    var phase = new LicenceSchedulePhase();
    phase.setLicenceScheduleDetail(licenceScheduleDetail);
    phase.setStartDate(startDate);
    phase.setEndDate(endDate);

    otherScheduleEventService.getScheduleEventsByDateRangeFor(phase);

    verify(otherScheduleEventRepository).findAllByLicenceScheduleDetailAndEventDateBetween(
        licenceScheduleDetail,
        startDate,
        endDate
    );
  }

  @Test
  void getEventsAfterDate() {
    var detail = new LicenceScheduleDetail();
    var date = LocalDate.of(2026, Month.JANUARY, 1);

    otherScheduleEventService.getEventsAfterDate(detail, date);

    verify(otherScheduleEventRepository).findAllByLicenceScheduleDetailAndEventDateAfter(detail, date);
  }

  @Test
  void deleteOtherScheduleEvent() {
    var otherScheduleEvent = new OtherScheduleEvent();

    otherScheduleEventService.deleteOtherScheduleEvent(otherScheduleEvent);

    verify(eventCommentService).deletePendingCommentForScheduleEvent(otherScheduleEvent);
    verify(otherScheduleEventRepository).delete(otherScheduleEvent);
  }

  @Test
  void getAllEventsLinkedTo() {
    var term = new LicenceScheduleTerm();

    otherScheduleEventService.getAllEventsLinkedTo(term);

    verify(otherScheduleEventRepository).findAllByLicenceScheduleTerm(term);
  }

  @Test
  void getAllEventsLinkedTo_phase() {
    var phase = new LicenceSchedulePhase();

    otherScheduleEventService.getAllEventsLinkedTo(phase);

    verify(otherScheduleEventRepository).findAllByLicenceSchedulePhase(phase);
  }

  @Test
  void hasEventWithinScheduleWindow_whenWithinTermEventInCurrentOrNextTerm_returnsTrue() {
    var currentTerm = new LicenceScheduleTerm();
    var nextTerm = new LicenceScheduleTerm();
    var state = new ScheduleState(currentTerm, null, nextTerm, null);

    var event = new OtherScheduleEvent();
    event.setCategory(OtherScheduleEventCategory.MANDATORY_RELINQUISHMENT);

    when(otherScheduleEventRepository.findAllByLicenceScheduleTermAndDateOption(currentTerm, WITHIN_A_TERM)).thenReturn(List.of(event));

    var detail = new LicenceScheduleDetail();
    assertThat(otherScheduleEventService.hasEventWithinScheduleWindow(detail, OtherScheduleEventCategory.MANDATORY_RELINQUISHMENT, state)).isTrue();
  }

  @Test
  void hasEventWithinScheduleWindow_whenWithinPhaseEventInCurrentOrNextPhase_returnsTrue() {
    var currentPhase = new LicenceSchedulePhase();
    var nextPhase = new LicenceSchedulePhase();
    var state = new ScheduleState(null, currentPhase, null, nextPhase);

    var event = new OtherScheduleEvent();
    event.setCategory(OtherScheduleEventCategory.MANDATORY_RELINQUISHMENT);

    when(otherScheduleEventRepository.findAllByLicenceSchedulePhaseAndDateOption(currentPhase, WITHIN_A_PHASE)).thenReturn(List.of(event));

    var detail = new LicenceScheduleDetail();
    assertThat(otherScheduleEventService.hasEventWithinScheduleWindow(detail, OtherScheduleEventCategory.MANDATORY_RELINQUISHMENT, state)).isTrue();
  }

  @Test
  void hasEventWithinScheduleWindow_whenEventDatedWithinCurrentToNextTermWindow_returnsTrue() {
    var currentTerm = new LicenceScheduleTerm();
    currentTerm.setStartDate(LocalDate.of(2026, Month.JANUARY, 1));
    currentTerm.setEndDate(LocalDate.of(2028, Month.JANUARY, 1));

    var nextTerm = new LicenceScheduleTerm();
    nextTerm.setStartDate(LocalDate.of(2028, Month.JANUARY, 1));
    nextTerm.setEndDate(LocalDate.of(2030, Month.JANUARY, 1));

    var state = new ScheduleState(currentTerm, null, nextTerm, null);

    var event = new OtherScheduleEvent();
    event.setCategory(OtherScheduleEventCategory.MANDATORY_RELINQUISHMENT);

    var detail = new LicenceScheduleDetail();
    when(otherScheduleEventRepository.findAllByLicenceScheduleDetailAndEventDateBetween(detail, LocalDate.of(2026, Month.JANUARY, 1), LocalDate.of(2030, Month.JANUARY, 1))).thenReturn(List.of(event));

    assertThat(otherScheduleEventService.hasEventWithinScheduleWindow(
        detail, OtherScheduleEventCategory.MANDATORY_RELINQUISHMENT, state))
        .isTrue();
  }

  @Test
  void hasEventWithinScheduleWindow_whenNextPhaseIsInTheCurrentTerm_thenLooksUpEachTermAndPhaseOnce() {
    var currentTerm = new LicenceScheduleTerm();
    currentTerm.setStartDate(LocalDate.of(2026, Month.JANUARY, 1));
    currentTerm.setEndDate(LocalDate.of(2030, Month.JANUARY, 1));
    var currentPhase = new LicenceSchedulePhase();
    var state = new ScheduleState(currentTerm, currentPhase, currentTerm, null);
    var detail = new LicenceScheduleDetail();

    var result = otherScheduleEventService.hasEventWithinScheduleWindow(
        detail, OtherScheduleEventCategory.MANDATORY_RELINQUISHMENT, state);

    assertThat(result).isFalse();
    verify(otherScheduleEventRepository).findAllByLicenceScheduleTermAndDateOption(currentTerm, WITHIN_A_TERM);
    verify(otherScheduleEventRepository).findAllByLicenceSchedulePhaseAndDateOption(currentPhase, WITHIN_A_PHASE);
    verify(otherScheduleEventRepository).findAllByLicenceScheduleDetailAndEventDateBetween(
        detail, LocalDate.of(2026, Month.JANUARY, 1), LocalDate.of(2030, Month.JANUARY, 1));
    verifyNoMoreInteractions(otherScheduleEventRepository);
  }

  @Test
  void hasEventWithinScheduleWindow_whenOnlyOtherCategoryEventsInWindow_returnsFalse() {
    var currentTerm = new LicenceScheduleTerm();
    currentTerm.setStartDate(LocalDate.of(2026, Month.JANUARY, 1));

    var nextTerm = new LicenceScheduleTerm();
    nextTerm.setEndDate(LocalDate.of(2030, Month.JANUARY, 1));

    var state = new ScheduleState(currentTerm, null, nextTerm, null);

    var otherCategoryEvent = new OtherScheduleEvent();
    otherCategoryEvent.setCategory(OtherScheduleEventCategory.OTHER_ACTIVITY);

    var detail = new LicenceScheduleDetail();
    when(otherScheduleEventRepository.findAllByLicenceScheduleDetailAndEventDateBetween(detail, LocalDate.of(2026, Month.JANUARY, 1), LocalDate.of(2030, Month.JANUARY, 1))).thenReturn(List.of(otherCategoryEvent));

    assertThat(otherScheduleEventService.hasEventWithinScheduleWindow(
        detail, OtherScheduleEventCategory.MANDATORY_RELINQUISHMENT, state))
        .isFalse();
  }

  @Test
  void hasEventWithinScheduleWindow_whenNoCurrentTerm_returnsFalse() {
    var state = new ScheduleState(null, null, null, null);
    var detail = new LicenceScheduleDetail();

    var result = otherScheduleEventService.hasEventWithinScheduleWindow(
        detail, OtherScheduleEventCategory.MANDATORY_RELINQUISHMENT, state);

    assertThat(result).isFalse();
    verifyNoInteractions(otherScheduleEventRepository);
  }

  @Test
  void resolveOtherScheduleEventDate_whenWithinATerm_thenTheTermEndDate() {
    var term = new LicenceScheduleTerm();
    term.setEndDate(LocalDate.of(2027, Month.MARCH, 31));
    var event = new OtherScheduleEvent();
    event.setDateOption(OtherScheduleEventDateOption.WITHIN_A_TERM);
    event.setLicenceScheduleTerm(term);

    assertThat(otherScheduleEventService.resolveOtherScheduleEventDate(event)).isEqualTo(LocalDate.of(2027, Month.MARCH, 31));
  }

  @Test
  void resolveOtherScheduleEventDate_whenWithinAPhase_thenThePhaseEndDate() {
    var phase = new LicenceSchedulePhase();
    phase.setEndDate(LocalDate.of(2027, Month.MARCH, 31));
    var event = new OtherScheduleEvent();
    event.setDateOption(OtherScheduleEventDateOption.WITHIN_A_PHASE);
    event.setLicenceSchedulePhase(phase);

    assertThat(otherScheduleEventService.resolveOtherScheduleEventDate(event)).isEqualTo(LocalDate.of(2027, Month.MARCH, 31));
  }

  @Test
  void resolveOtherScheduleEventDate_whenARelativeDate_thenTheCalculatedEventDate() {
    var event = new OtherScheduleEvent();
    event.setDateOption(OtherScheduleEventDateOption.RELATIVE_DATE);
    event.setEventDate(LocalDate.of(2027, Month.MARCH, 31));

    assertThat(otherScheduleEventService.resolveOtherScheduleEventDate(event)).isEqualTo(LocalDate.of(2027, Month.MARCH, 31));
  }
}
