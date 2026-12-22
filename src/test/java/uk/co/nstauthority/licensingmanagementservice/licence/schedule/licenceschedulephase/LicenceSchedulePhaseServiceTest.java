package uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulephase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.eventcomments.EventCommentService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulerate.LicenceScheduleRate;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulerate.LicenceScheduleRateService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduleterm.LicenceScheduleTerm;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.otherscheduleevent.OtherScheduleEvent;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.otherscheduleevent.OtherScheduleEventService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivity;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityService;

@ExtendWith(MockitoExtension.class)
class LicenceSchedulePhaseServiceTest {

  @Mock
  private LicenceSchedulePhaseRepository licenceSchedulePhaseRepository;

  @Mock
  private LicenceScheduleRateService licenceScheduleRateService;

  @Mock
  private WorkProgrammeActivityService workProgrammeActivityService;

  @Mock
  private OtherScheduleEventService otherScheduleEventService;

  @Mock
  private EventCommentService eventCommentService;

  @InjectMocks
  private LicenceSchedulePhaseService licenceSchedulePhaseService;

  @Test
  void getPhaseByIdOrThrow() {
    var licenceSchedulePhase = new LicenceSchedulePhase();
    licenceSchedulePhase.setId(UUID.randomUUID());

    when(licenceSchedulePhaseRepository.findById(licenceSchedulePhase.getId())).thenReturn(Optional.of(licenceSchedulePhase));

    assertThat(licenceSchedulePhaseService.getPhaseByIdOrThrow(licenceSchedulePhase.getId())).isEqualTo(licenceSchedulePhase);
  }

  @Test
  void getPhaseByIdOrThrow_phaseNotFound() {
    when(licenceSchedulePhaseRepository.findById(any())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> licenceSchedulePhaseService.getPhaseByIdOrThrow(UUID.randomUUID()))
        .isInstanceOf(LmsEntityNotFoundException.class);
  }

  @Test
  void getPhasesByLicenceScheduleDetail() {
    var licenceScheduleDetail = new LicenceScheduleDetail();

    licenceSchedulePhaseService.getPhasesByLicenceScheduleDetail(licenceScheduleDetail);

    verify(licenceSchedulePhaseRepository).findAllByLicenceScheduleDetail(licenceScheduleDetail);
  }

  @Test
  void saveLicenceSchedulePhases() {
    var phases = List.of(new LicenceSchedulePhase());

    licenceSchedulePhaseService.saveLicenceSchedulePhases(phases);

    verify(licenceSchedulePhaseRepository).saveAll(phases);
  }

  @Test
  void getPhasesByTerm() {
    var licenceScheduleTerm = new LicenceScheduleTerm();

    licenceSchedulePhaseService.getPhasesByTerm(licenceScheduleTerm);

    verify(licenceSchedulePhaseRepository).findAllByLicenceScheduleTerm(licenceScheduleTerm);
  }

  @Test
  void getPhasesByTerms() {
    var licenceScheduleTerms = List.of(new LicenceScheduleTerm());

    licenceSchedulePhaseService.getPhasesByTerms(licenceScheduleTerms);

    verify(licenceSchedulePhaseRepository).findAllByLicenceScheduleTermIn(licenceScheduleTerms);
  }

  @Test
  void deletePhase_whenCanDeletePhase_deletesSuccessfully() {
    var licenceSchedulePhase = new LicenceSchedulePhase();

    when(licenceScheduleRateService.getAllRatesLinkedTo(licenceSchedulePhase)).thenReturn(List.of());
    when(workProgrammeActivityService.getAllActivitiesLinkedTo(licenceSchedulePhase)).thenReturn(List.of());
    when(otherScheduleEventService.getAllEventsLinkedTo(licenceSchedulePhase)).thenReturn(List.of());

    licenceSchedulePhaseService.deletePhase(licenceSchedulePhase);

    verify(eventCommentService).deletePendingCommentForScheduleEvent(licenceSchedulePhase);
    verify(licenceSchedulePhaseRepository).delete(licenceSchedulePhase);
  }

  @Test
  void deletePhase_whenCannotDeletePhase_throwsResponseStatusException() {
    var licenceSchedulePhase = new LicenceSchedulePhase();
    licenceSchedulePhase.setId(UUID.randomUUID());

    when(licenceScheduleRateService.getAllRatesLinkedTo(licenceSchedulePhase)).thenReturn(List.of(new LicenceScheduleRate()));

    assertThatThrownBy(() -> licenceSchedulePhaseService.deletePhase(licenceSchedulePhase))
        .isInstanceOf(ResponseStatusException.class);
  }

  @Test
  void canDeletePhase_whenHasLinkedRates_returnsFalse() {
    var licenceSchedulePhase = new LicenceSchedulePhase();

    when(licenceScheduleRateService.getAllRatesLinkedTo(licenceSchedulePhase)).thenReturn(List.of(new LicenceScheduleRate()));

    assertThat(licenceSchedulePhaseService.canDeletePhase(licenceSchedulePhase)).isFalse();
  }

  @Test
  void canDeletePhase_whenHasLinkedWorkProgrammeActivities_returnsFalse() {
    var licenceSchedulePhase = new LicenceSchedulePhase();

    when(licenceScheduleRateService.getAllRatesLinkedTo(licenceSchedulePhase)).thenReturn(List.of());
    when(workProgrammeActivityService.getAllActivitiesLinkedTo(licenceSchedulePhase)).thenReturn(List.of(new WorkProgrammeActivity()));

    assertThat(licenceSchedulePhaseService.canDeletePhase(licenceSchedulePhase)).isFalse();
  }

  @Test
  void canDeletePhase_whenHasLinkedOtherScheduleEvents_returnsFalse() {
    var licenceSchedulePhase = new LicenceSchedulePhase();

    when(licenceScheduleRateService.getAllRatesLinkedTo(licenceSchedulePhase)).thenReturn(List.of());
    when(workProgrammeActivityService.getAllActivitiesLinkedTo(licenceSchedulePhase)).thenReturn(List.of());
    when(otherScheduleEventService.getAllEventsLinkedTo(licenceSchedulePhase)).thenReturn(List.of(new OtherScheduleEvent()));

    assertThat(licenceSchedulePhaseService.canDeletePhase(licenceSchedulePhase)).isFalse();
  }

  @Test
  void canDeletePhase_whenNoReferences_returnsTrue() {
    var licenceSchedulePhase = new LicenceSchedulePhase();

    when(licenceScheduleRateService.getAllRatesLinkedTo(licenceSchedulePhase)).thenReturn(List.of());
    when(workProgrammeActivityService.getAllActivitiesLinkedTo(licenceSchedulePhase)).thenReturn(List.of());
    when(otherScheduleEventService.getAllEventsLinkedTo(licenceSchedulePhase)).thenReturn(List.of());

    assertThat(licenceSchedulePhaseService.canDeletePhase(licenceSchedulePhase)).isTrue();
  }

  @Test
  void getPhasesEndingBetweenOnActiveSchedules() {
    var earliestEndDate = LocalDate.of(2026, Month.SEPTEMBER, 14);
    var latestEndDate = LocalDate.of(2027, Month.MARCH, 17);

    licenceSchedulePhaseService.getPhasesEndingBetweenOnActiveSchedules(earliestEndDate, latestEndDate);

    verify(licenceSchedulePhaseRepository).findAllByEndDateBetweenAndLicenceScheduleDetail_Status(
        earliestEndDate, latestEndDate, LicenceScheduleDetailStatus.ACTIVE);
  }
}
