package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.components.duration.ThreeFieldDuration;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceSchedulePhaseTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceScheduleTermTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.internalapi.LicenceJson;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.calculation.LicenceScheduleCalculationService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulephase.LicenceSchedulePhase;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulephase.LicenceSchedulePhaseService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduleterm.LicenceScheduleTerm;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduleterm.LicenceScheduleTermService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivity;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityCategory;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityCommitment;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityDateOption;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityForm;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.status.WorkProgrammeStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.amendjourney.WorkProgrammeActivityView;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ExtendWith(MockitoExtension.class)
class RecordWorkProgrammeAmendmentDetailsServiceTest {

  @Mock
  private RecordOfDecisionWorkProgrammeRepository recordOfDecisionWorkProgrammeRepository;

  @Mock
  private RecordOfDecisionWorkProgrammeLicenceRepository recordOfDecisionWorkProgrammeLicenceRepository;

  @Mock
  private ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService;

  @Mock
  private WorkProgrammeActivityService workProgrammeActivityService;

  @Mock
  private LicenceService licenceService;

  @Mock
  private RecordOfDecisionService recordOfDecisionService;

  @Mock
  private LicenceScheduleDetail licenceScheduleDetail;

  @Mock
  private RecordOfDecisionNewWorkProgrammeRepository recordOfDecisionNewWorkProgrammeRepository;

  @Mock
  private LicenceScheduleTermService licenceScheduleTermService;

  @Mock
  private LicenceSchedulePhaseService licenceSchedulePhaseService;

  @Mock
  private LicenceScheduleCalculationService licenceScheduleCalculationService;

  @InjectMocks
  private RecordWorkProgrammeAmendmentDetailsService recordWorkProgrammeAmendmentDetailsService;

  private ScheduleWorkProgrammeApplicationDetail applicationDetail;
  private WorkProgrammeActivity workProgrammeActivity;
  private WorkProgrammeActivityView activityView;

  @BeforeEach
  void setUp() {
    applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .build();
    workProgrammeActivity = buildActivity(UUID.randomUUID(), "Drill well to 3,000m");
    activityView = buildActivityView(workProgrammeActivity.getId().toString(), "Drill well to 3,000m");
  }

  @Test
  void hasAmendmentDetails_whenDecisionRecorded_returnsTrue() {
    when(recordOfDecisionWorkProgrammeRepository.existsByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(true);

    assertThat(recordWorkProgrammeAmendmentDetailsService.hasAmendmentDetails(applicationDetail)).isTrue();
  }

  @Test
  void hasAmendmentDetails_whenNoDecisionRecorded_returnsFalse() {
    when(recordOfDecisionWorkProgrammeRepository.existsByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(false);

    assertThat(recordWorkProgrammeAmendmentDetailsService.hasAmendmentDetails(applicationDetail)).isFalse();
  }

  @Test
  void hasAmendmentDetails_whenOnlyNewActivityRecorded_returnsTrue() {
    when(recordOfDecisionWorkProgrammeRepository.existsByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(false);
    when(recordOfDecisionNewWorkProgrammeRepository.existsByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(true);

    assertThat(recordWorkProgrammeAmendmentDetailsService.hasAmendmentDetails(applicationDetail)).isTrue();
  }

  @Test
  void isActivityAlreadyDecided_whenDecisionRecordedForThatActivity_returnsTrue() {
    var activityId = UUID.randomUUID();
    when(recordOfDecisionWorkProgrammeRepository
        .existsByScheduleWorkProgrammeApplicationDetailAndWorkProgrammeActivityId(applicationDetail, activityId))
        .thenReturn(true);

    assertThat(recordWorkProgrammeAmendmentDetailsService
        .isActivityAlreadyDecided(applicationDetail, activityId.toString())).isTrue();
  }

  @Test
  void isActivityAlreadyDecided_whenNoDecisionRecordedForThatActivity_returnsFalse() {
    var activityId = UUID.randomUUID();
    when(recordOfDecisionWorkProgrammeRepository
        .existsByScheduleWorkProgrammeApplicationDetailAndWorkProgrammeActivityId(applicationDetail, activityId))
        .thenReturn(false);

    assertThat(recordWorkProgrammeAmendmentDetailsService
        .isActivityAlreadyDecided(applicationDetail, activityId.toString())).isFalse();
  }

  @Test
  void isActivityAlreadyDecided_whenIdIsNull_returnsFalse() {
    assertThat(recordWorkProgrammeAmendmentDetailsService
        .isActivityAlreadyDecided(applicationDetail, null)).isFalse();
  }

  @Test
  void isActivityAlreadyDecided_whenIdIsNotAUuid_returnsFalse() {
    assertThat(recordWorkProgrammeAmendmentDetailsService
        .isActivityAlreadyDecided(applicationDetail, "not-a-uuid")).isFalse();
  }

  @Test
  void getSelectableActivityViews_whenNoDecisionsRecorded_returnsAllActivitiesOnTheSchedule() {
    var otherActivityView = buildActivityView(UUID.randomUUID().toString(), "Acquire 3D seismic data");
    mockRecordedWorkProgrammes();
    mockScheduleActivityViews(activityView, otherActivityView);

    var views = recordWorkProgrammeAmendmentDetailsService.getSelectableActivityViews(applicationDetail);

    assertThat(views)
        .extracting(WorkProgrammeActivityView::id, WorkProgrammeActivityView::description)
        .containsExactly(
            tuple(activityView.id(), "Drill well to 3,000m"),
            tuple(otherActivityView.id(), "Acquire 3D seismic data"));
  }

  @Test
  void getSelectableActivityViews_whenActivityAlreadyDecided_excludesThatActivity() {
    var otherActivityView = buildActivityView(UUID.randomUUID().toString(), "Acquire 3D seismic data");
    mockRecordedWorkProgrammes(workProgrammeWithActivity(workProgrammeActivity));
    mockScheduleActivityViews(activityView, otherActivityView);

    var views = recordWorkProgrammeAmendmentDetailsService.getSelectableActivityViews(applicationDetail);

    assertThat(views)
        .extracting(WorkProgrammeActivityView::id)
        .containsExactly(otherActivityView.id());
  }

  @Test
  void getSelectableActivityViews_whenScheduleCorrectedAfterSubmission_readsCurrentScheduleNotSubmittedOne() {
    var correctedActivityView = buildActivityView(UUID.randomUUID().toString(), "Drill well to 3,500m");
    mockRecordedWorkProgrammes();
    when(scheduleWorkProgrammeApplicationService.getCurrentScheduleDetailFromApplicationDetail(applicationDetail))
        .thenReturn(licenceScheduleDetail);
    when(workProgrammeActivityService.getLicenceWorkProgramActivitiesViews(licenceScheduleDetail))
        .thenReturn(List.of(correctedActivityView));

    var views = recordWorkProgrammeAmendmentDetailsService.getSelectableActivityViews(applicationDetail);

    assertThat(views)
        .extracting(WorkProgrammeActivityView::id, WorkProgrammeActivityView::description)
        .containsExactly(tuple(correctedActivityView.id(), "Drill well to 3,500m"));
    verify(scheduleWorkProgrammeApplicationService, never()).getScheduleDetailFromApplicationDetail(applicationDetail);
  }

  @Test
  void getFilledForm_whenNoDecisionRecorded_returnsEmptyForm() {
    mockNoExistingWorkProgramme();

    var form = recordWorkProgrammeAmendmentDetailsService
        .getFilledForm(applicationDetail, workProgrammeActivity);

    assertThat(form.getDecision()).isNull();
    assertThat(form.getAmendDuration()).isNull();
    assertThat(form.getAmendText()).isNull();
    assertThat(form.getAmendedText()).isNull();
    assertThat(form.getTargetLicenceIds()).isEmpty();
  }

  @Test
  void getFilledForm_whenAmendmentRecorded_returnsFilledForm() {
    var workProgramme = workProgrammeWithActivity(workProgrammeActivity);
    workProgramme.setDecision(WorkProgrammeAmendmentDecision.AMEND);
    workProgramme.setAmendDuration(true);
    workProgramme.setAmendText(true);
    workProgramme.setAmendedDuration(new ThreeFieldDuration(1, 6, 0));
    workProgramme.setAmendedText("The licensee shall drill to 3,500m");
    mockExistingWorkProgramme(workProgramme);
    when(recordOfDecisionWorkProgrammeLicenceRepository.findAllByRecordOfDecisionWorkProgramme(workProgramme))
        .thenReturn(List.of());

    var form = recordWorkProgrammeAmendmentDetailsService
        .getFilledForm(applicationDetail, workProgrammeActivity);

    assertThat(form.getDecision()).isEqualTo(WorkProgrammeAmendmentDecision.AMEND);
    assertThat(form.getAmendDuration()).isTrue();
    assertThat(form.getAmendText()).isTrue();
    assertThat(form.getAmendedText()).isEqualTo("The licensee shall drill to 3,500m");
    assertThat(form.getAmendedDuration().getYears()).isEqualTo("1");
    assertThat(form.getAmendedDuration().getMonths()).isEqualTo("6");
    assertThat(form.getAmendedDuration().getDays()).isEqualTo("0");
  }

  @Test
  void getFilledForm_whenCompletedOnAnotherLicence_returnsTargetLicenceIds() {
    var workProgramme = workProgrammeWithActivity(workProgrammeActivity);
    workProgramme.setDecision(WorkProgrammeAmendmentDecision.COMPLETE_ON_ANOTHER_LICENCE);
    mockExistingWorkProgramme(workProgramme);
    when(recordOfDecisionWorkProgrammeLicenceRepository.findAllByRecordOfDecisionWorkProgramme(workProgramme))
        .thenReturn(List.of(workProgrammeLicence(workProgramme, buildLicence(21, "P123"))));

    var form = recordWorkProgrammeAmendmentDetailsService
        .getFilledForm(applicationDetail, workProgrammeActivity);

    assertThat(form.getTargetLicenceIds()).containsExactly("21");
  }

  @Test
  void getTargetLicenceSelections_whenNoIds_returnsEmptyList() {
    assertThat(recordWorkProgrammeAmendmentDetailsService.getTargetLicenceSelections(List.of())).isEmpty();
  }

  @Test
  void getTargetLicenceSelections_whenIdsGiven_returnsLicenceSelections() {
    var licence = buildLicence(21, "P123");
    when(licenceService.getLicencesByIds(List.of(21))).thenReturn(List.of(licence));

    var selections = recordWorkProgrammeAmendmentDetailsService.getTargetLicenceSelections(List.of("21"));

    assertThat(selections)
        .extracting(LicenceJson::licenceId, LicenceJson::licenceReference)
        .containsExactly(tuple(21, "P123"));
  }

  @Test
  void saveAmendmentDetails_whenAmendDurationAndText_savesBothAnswers() {
    mockNoExistingWorkProgramme();
    var form = new RecordWorkProgrammeAmendmentDetailsForm();
    form.setDecision(WorkProgrammeAmendmentDecision.AMEND);
    form.setAmendDuration(true);
    form.setAmendText(true);
    form.getAmendedDuration().setYears("1");
    form.getAmendedDuration().setMonths("6");
    form.getAmendedDuration().setDays("0");
    form.setAmendedText("The licensee shall drill to 3,500m");

    recordWorkProgrammeAmendmentDetailsService
        .saveAmendmentDetails(form, applicationDetail, workProgrammeActivity);

    var captor = ArgumentCaptor.forClass(RecordOfDecisionWorkProgramme.class);
    verify(recordOfDecisionWorkProgrammeRepository).save(captor.capture());
    var saved = captor.getValue();
    assertThat(saved.getScheduleWorkProgrammeApplicationDetail()).isEqualTo(applicationDetail);
    assertThat(saved.getWorkProgrammeActivity()).isEqualTo(workProgrammeActivity);
    assertThat(saved.getDecision()).isEqualTo(WorkProgrammeAmendmentDecision.AMEND);
    assertThat(saved.getAmendDuration()).isTrue();
    assertThat(saved.getAmendText()).isTrue();
    assertThat(saved.getAmendedDuration()).isEqualTo(new ThreeFieldDuration(1, 6, 0));
    assertThat(saved.getAmendedText()).isEqualTo("The licensee shall drill to 3,500m");
  }

  @Test
  void saveAmendmentDetails_whenAmendDurationOnly_doesNotSaveText() {
    mockNoExistingWorkProgramme();
    var form = new RecordWorkProgrammeAmendmentDetailsForm();
    form.setDecision(WorkProgrammeAmendmentDecision.AMEND);
    form.setAmendDuration(true);
    form.getAmendedDuration().setYears("0");
    form.getAmendedDuration().setMonths("3");
    form.getAmendedDuration().setDays("0");
    form.setAmendedText("text the user typed then unticked");

    recordWorkProgrammeAmendmentDetailsService
        .saveAmendmentDetails(form, applicationDetail, workProgrammeActivity);

    var captor = ArgumentCaptor.forClass(RecordOfDecisionWorkProgramme.class);
    verify(recordOfDecisionWorkProgrammeRepository).save(captor.capture());
    var saved = captor.getValue();
    assertThat(saved.getAmendText()).isFalse();
    assertThat(saved.getAmendedText()).isNull();
    assertThat(saved.getAmendedDuration()).isEqualTo(new ThreeFieldDuration(0, 3, 0));
  }

  @Test
  void saveAmendmentDetails_whenWaived_clearsAmendmentAnswers() {
    mockNoExistingWorkProgramme();
    var form = new RecordWorkProgrammeAmendmentDetailsForm();
    form.setDecision(WorkProgrammeAmendmentDecision.WAIVE);
    form.setAmendDuration(true);
    form.setAmendText(true);
    form.setAmendedText("text from a previous answer");

    recordWorkProgrammeAmendmentDetailsService
        .saveAmendmentDetails(form, applicationDetail, workProgrammeActivity);

    var captor = ArgumentCaptor.forClass(RecordOfDecisionWorkProgramme.class);
    verify(recordOfDecisionWorkProgrammeRepository).save(captor.capture());
    var saved = captor.getValue();
    assertThat(saved.getDecision()).isEqualTo(WorkProgrammeAmendmentDecision.WAIVE);
    assertThat(saved.getAmendDuration()).isNull();
    assertThat(saved.getAmendText()).isNull();
    assertThat(saved.getAmendedDuration()).isNull();
    assertThat(saved.getAmendedText()).isNull();
  }

  @Test
  void saveAmendmentDetails_whenCompletedOnAnotherLicence_savesTargetLicences() {
    mockNoExistingWorkProgramme();
    var licence = buildLicence(21, "P123");
    when(licenceService.getLicencesByIds(List.of(21))).thenReturn(List.of(licence));

    var form = new RecordWorkProgrammeAmendmentDetailsForm();
    form.setDecision(WorkProgrammeAmendmentDecision.COMPLETE_ON_ANOTHER_LICENCE);
    form.setTargetLicenceIds(List.of("21"));

    recordWorkProgrammeAmendmentDetailsService
        .saveAmendmentDetails(form, applicationDetail, workProgrammeActivity);

    var captor = ArgumentCaptor.forClass(List.class);
    verify(recordOfDecisionWorkProgrammeLicenceRepository).saveAll(captor.capture());
    assertThat((List<RecordOfDecisionWorkProgrammeLicence>) captor.getValue())
        .extracting(RecordOfDecisionWorkProgrammeLicence::getLicence)
        .containsExactly(licence);
  }

  @Test
  void saveAmendmentDetails_whenNotCompletedOnAnotherLicence_doesNotSaveTargetLicences() {
    mockNoExistingWorkProgramme();
    var form = new RecordWorkProgrammeAmendmentDetailsForm();
    form.setDecision(WorkProgrammeAmendmentDecision.ACKNOWLEDGE);
    form.setTargetLicenceIds(List.of("21"));

    recordWorkProgrammeAmendmentDetailsService
        .saveAmendmentDetails(form, applicationDetail, workProgrammeActivity);

    verify(recordOfDecisionWorkProgrammeLicenceRepository).saveAll(List.of());
  }

  @Test
  void saveAmendmentDetails_whenDecisionAlreadyRecorded_updatesTheExistingRecord() {
    var existing = workProgrammeWithActivity(workProgrammeActivity);
    existing.setDecision(WorkProgrammeAmendmentDecision.WAIVE);
    mockExistingWorkProgramme(existing);

    var form = new RecordWorkProgrammeAmendmentDetailsForm();
    form.setDecision(WorkProgrammeAmendmentDecision.ACKNOWLEDGE);

    recordWorkProgrammeAmendmentDetailsService
        .saveAmendmentDetails(form, applicationDetail, workProgrammeActivity);

    var captor = ArgumentCaptor.forClass(RecordOfDecisionWorkProgramme.class);
    verify(recordOfDecisionWorkProgrammeRepository).save(captor.capture());
    assertThat(captor.getValue()).isSameAs(existing);
    assertThat(captor.getValue().getDecision()).isEqualTo(WorkProgrammeAmendmentDecision.ACKNOWLEDGE);
  }

  @Test
  void saveAmendmentDetails_whenDecisionChangedAwayFromAnotherLicence_deletesTheSavedTargetLicences() {
    var existing = workProgrammeWithActivity(workProgrammeActivity);
    existing.setDecision(WorkProgrammeAmendmentDecision.COMPLETE_ON_ANOTHER_LICENCE);
    mockExistingWorkProgramme(existing);
    var savedLicence = workProgrammeLicence(existing, buildLicence(21, "P123"));
    when(recordOfDecisionWorkProgrammeLicenceRepository.findAllByRecordOfDecisionWorkProgramme(existing))
        .thenReturn(List.of(savedLicence));

    var form = new RecordWorkProgrammeAmendmentDetailsForm();
    form.setDecision(WorkProgrammeAmendmentDecision.ACKNOWLEDGE);

    recordWorkProgrammeAmendmentDetailsService
        .saveAmendmentDetails(form, applicationDetail, workProgrammeActivity);

    verify(recordOfDecisionWorkProgrammeLicenceRepository).delete(savedLicence);
    verify(recordOfDecisionWorkProgrammeLicenceRepository).saveAll(List.of());
  }

  @Test
  void saveAmendmentDetails_whenTargetLicenceRemoved_deletesOnlyThatLicence() {
    var existing = workProgrammeWithActivity(workProgrammeActivity);
    existing.setDecision(WorkProgrammeAmendmentDecision.COMPLETE_ON_ANOTHER_LICENCE);
    mockExistingWorkProgramme(existing);

    var keptLicence = buildLicence(21, "P123");
    var removedWorkProgrammeLicence = workProgrammeLicence(existing, buildLicence(22, "P124"));
    var keptWorkProgrammeLicence = workProgrammeLicence(existing, keptLicence);
    when(recordOfDecisionWorkProgrammeLicenceRepository.findAllByRecordOfDecisionWorkProgramme(existing))
        .thenReturn(List.of(keptWorkProgrammeLicence, removedWorkProgrammeLicence));
    when(licenceService.getLicencesByIds(List.of(21))).thenReturn(List.of(keptLicence));

    var form = new RecordWorkProgrammeAmendmentDetailsForm();
    form.setDecision(WorkProgrammeAmendmentDecision.COMPLETE_ON_ANOTHER_LICENCE);
    form.setTargetLicenceIds(List.of("21"));

    recordWorkProgrammeAmendmentDetailsService
        .saveAmendmentDetails(form, applicationDetail, workProgrammeActivity);

    verify(recordOfDecisionWorkProgrammeLicenceRepository).delete(removedWorkProgrammeLicence);
    verify(recordOfDecisionWorkProgrammeLicenceRepository, never()).delete(keptWorkProgrammeLicence);
    verify(recordOfDecisionWorkProgrammeLicenceRepository).saveAll(List.of());
  }

  @Test
  void getRecordedAmendmentViews_returnsTheRecordedDetailsForEachDecision() {
    var waivedActivity = buildActivity(UUID.randomUUID(), "Acquire 3D seismic data");
    var amended = workProgrammeWithActivity(workProgrammeActivity);
    amended.setDecision(WorkProgrammeAmendmentDecision.AMEND);
    amended.setAmendDuration(true);
    amended.setAmendedDuration(new ThreeFieldDuration(0, 6, 0));
    amended.setAmendText(true);
    amended.setAmendedText("Revised well commitment wording");
    var waived = workProgrammeWithActivity(waivedActivity);
    waived.setDecision(WorkProgrammeAmendmentDecision.WAIVE);
    mockRecordedWorkProgrammes(amended, waived);
    mockActivityView(workProgrammeActivity, "Drill well to 3,000m");
    mockActivityView(waivedActivity, "Acquire 3D seismic data");

    var views = recordWorkProgrammeAmendmentDetailsService.getRecordedAmendmentViews(applicationDetail);

    assertThat(views).containsExactly(
        new RecordWorkProgrammeAmendmentSummaryView(
            "Drill well to 3,000m",
            "27 July 2026",
            WorkProgrammeAmendmentDecision.AMEND.getDisplayName(),
            "6 months",
            "Revised well commitment wording", null, null, null, false,
            changeUrl(workProgrammeActivity),
            removeUrl(workProgrammeActivity)),
        new RecordWorkProgrammeAmendmentSummaryView(
            "Acquire 3D seismic data",
            "27 July 2026",
            WorkProgrammeAmendmentDecision.WAIVE.getDisplayName(),
            null,
            null, null, null, null, false,
            changeUrl(waivedActivity),
            removeUrl(waivedActivity)));
  }

  @Test
  void getRecordedAmendmentViews_whenTheAmendmentBoxesAreNotTicked_omitsTheAmendedValues() {
    var amended = workProgrammeWithActivity(workProgrammeActivity);
    amended.setDecision(WorkProgrammeAmendmentDecision.AMEND);
    amended.setAmendDuration(false);
    amended.setAmendedDuration(new ThreeFieldDuration(0, 6, 0));
    amended.setAmendText(false);
    amended.setAmendedText("Wording that was never confirmed");
    mockRecordedWorkProgrammes(amended);
    mockActivityView(workProgrammeActivity, "Drill well to 3,000m");

    var views = recordWorkProgrammeAmendmentDetailsService.getRecordedAmendmentViews(applicationDetail);

    assertThat(views).containsExactly(
        new RecordWorkProgrammeAmendmentSummaryView(
            "Drill well to 3,000m",
            "27 July 2026",
            WorkProgrammeAmendmentDecision.AMEND.getDisplayName(),
            null,
            null, null, null, null, false,
            changeUrl(workProgrammeActivity),
            removeUrl(workProgrammeActivity)));
  }

  @Test
  void getRecordedAmendmentViews_whenNewActivityRecorded_listsItAfterTheExistingActivities() {
    var waived = workProgrammeWithActivity(workProgrammeActivity);
    waived.setDecision(WorkProgrammeAmendmentDecision.WAIVE);
    mockRecordedWorkProgrammes(waived);
    mockActivityView(workProgrammeActivity, "Drill well to 3,000m");
    var term = buildTerm();
    var newActivity = buildNewActivity();
    newActivity.setDateOption(WorkProgrammeActivityDateOption.WITHIN_A_TERM);
    newActivity.setLicenceScheduleTerm(term);
    newActivity.setComments("Agreed at the licensing meeting");
    when(recordOfDecisionNewWorkProgrammeRepository.findAllByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(List.of(newActivity));

    var views = recordWorkProgrammeAmendmentDetailsService.getRecordedAmendmentViews(applicationDetail);

    assertThat(views).containsExactly(
        new RecordWorkProgrammeAmendmentSummaryView(
            "Drill well to 3,000m",
            "27 July 2026",
            WorkProgrammeAmendmentDecision.WAIVE.getDisplayName(),
            null,
            null,
            null,
            null,
            null,
            false,
            changeUrl(workProgrammeActivity),
            removeUrl(workProgrammeActivity)),
        new RecordWorkProgrammeAmendmentSummaryView(
            "Shoot 2D seismic",
            "31 December 2030",
            null,
            null,
            null,
            WorkProgrammeActivityCategory.DRILL_WELL.getDisplayName(),
            WorkProgrammeActivityCommitment.FIRM.getDisplayName(),
            "Agreed at the licensing meeting",
            true,
            newActivityChangeUrl(newActivity),
            newActivityRemoveUrl(newActivity)));
  }

  @Test
  void getNewActivityViews_whenRelativeToAPhaseAndOtherCategory_showsCalculatedDueDateAndOtherCategoryName() {
    var phase = buildPhase();
    var newActivity = buildNewActivity();
    newActivity.setCategory(WorkProgrammeActivityCategory.OTHER_ACTIVITY);
    newActivity.setOtherCategoryName("Environmental survey");
    newActivity.setDateOption(WorkProgrammeActivityDateOption.RELATIVE_DATE);
    newActivity.setLicenceSchedulePhase(phase);
    newActivity.setRelativeDuration(new ThreeFieldDuration(0, 6, 0));
    when(recordOfDecisionNewWorkProgrammeRepository.findAllByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(List.of(newActivity));
    when(licenceScheduleCalculationService.calculateRelativeStartDueDate(
        phase.getStartDate(), new ThreeFieldDuration(0, 6, 0)))
        .thenReturn(LocalDate.of(2027, Month.JULY, 1));

    var views = recordWorkProgrammeAmendmentDetailsService.getNewActivityViews(applicationDetail);

    assertThat(views).containsExactly(new RecordWorkProgrammeAmendmentSummaryView(
        "Shoot 2D seismic",
        "1 July 2027",
        null,
        null,
        null,
        "Environmental survey",
        WorkProgrammeActivityCommitment.FIRM.getDisplayName(),
        null,
        true,
        newActivityChangeUrl(newActivity),
        newActivityRemoveUrl(newActivity)));
  }

  @Test
  void getNewActivityViews_whenWithinAPhase_showsThePhaseEndDate() {
    var newActivity = buildNewActivity();
    newActivity.setDateOption(WorkProgrammeActivityDateOption.WITHIN_A_PHASE);
    newActivity.setLicenceSchedulePhase(buildPhase());
    when(recordOfDecisionNewWorkProgrammeRepository.findAllByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(List.of(newActivity));

    var views = recordWorkProgrammeAmendmentDetailsService.getNewActivityViews(applicationDetail);

    assertThat(views).containsExactly(RecordWorkProgrammeAmendmentSummaryView.forNewActivity(
        "Shoot 2D seismic",
        "31 December 2028",
        WorkProgrammeActivityCategory.DRILL_WELL.getDisplayName(),
        WorkProgrammeActivityCommitment.FIRM.getDisplayName(),
        null,
        newActivityChangeUrl(newActivity),
        newActivityRemoveUrl(newActivity)));
  }

  @Test
  void getFilledNewActivityForm_whenRelativeToATerm_returnsTheTermAsTheRelativeEvent() {
    var term = buildTerm();
    var newActivity = buildNewActivity();
    newActivity.setDateOption(WorkProgrammeActivityDateOption.RELATIVE_DATE);
    newActivity.setLicenceScheduleTerm(term);
    newActivity.setRelativeDuration(new ThreeFieldDuration(1, 0, 0));
    newActivity.setComments("Agreed at the licensing meeting");
    mockExistingNewActivity(newActivity);

    var form = recordWorkProgrammeAmendmentDetailsService
        .getFilledNewActivityForm(applicationDetail, newActivity.getId());

    var expected = new WorkProgrammeActivityForm();
    expected.setWorkProgrammeActivityCategory(WorkProgrammeActivityCategory.DRILL_WELL);
    expected.setDescription("Shoot 2D seismic");
    expected.setWorkProgrammeActivityCommitment(WorkProgrammeActivityCommitment.FIRM);
    expected.setWorkProgrammeActivityDateOption(WorkProgrammeActivityDateOption.RELATIVE_DATE);
    expected.setRelativeEventId(term.getId().toString());
    expected.getRelativeDuration().setFromThreeFieldDuration(new ThreeFieldDuration(1, 0, 0));
    expected.setComments("Agreed at the licensing meeting");
    assertThat(form).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void getFilledNewActivityForm_whenWithinAPhase_returnsThePhase() {
    var phase = buildPhase();
    var newActivity = buildNewActivity();
    newActivity.setDateOption(WorkProgrammeActivityDateOption.WITHIN_A_PHASE);
    newActivity.setLicenceSchedulePhase(phase);
    mockExistingNewActivity(newActivity);

    var form = recordWorkProgrammeAmendmentDetailsService
        .getFilledNewActivityForm(applicationDetail, newActivity.getId());

    var expected = new WorkProgrammeActivityForm();
    expected.setWorkProgrammeActivityCategory(WorkProgrammeActivityCategory.DRILL_WELL);
    expected.setDescription("Shoot 2D seismic");
    expected.setWorkProgrammeActivityCommitment(WorkProgrammeActivityCommitment.FIRM);
    expected.setWorkProgrammeActivityDateOption(WorkProgrammeActivityDateOption.WITHIN_A_PHASE);
    expected.setLicenceSchedulePhaseId(phase.getId().toString());
    assertThat(form).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void saveNewActivity_whenWithinATerm_savesTheTermAndDropsTheOtherCategoryName() {
    var term = buildTerm();
    var form = buildNewActivityForm();
    form.setOtherCategoryName("Left over from a previous answer");
    form.setWorkProgrammeActivityDateOption(WorkProgrammeActivityDateOption.WITHIN_A_TERM);
    form.setLicenceScheduleTermId(term.getId().toString());
    when(licenceScheduleTermService.getTermByIdOrThrow(term.getId())).thenReturn(term);

    recordWorkProgrammeAmendmentDetailsService.saveNewActivity(form, applicationDetail, licenceScheduleDetail, null);

    var expected = buildNewActivity();
    expected.setId(null);
    expected.setDateOption(WorkProgrammeActivityDateOption.WITHIN_A_TERM);
    expected.setLicenceScheduleTerm(term);
    assertThat(captureSavedNewActivity()).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void saveNewActivity_whenRelativeToAPhase_savesThePhaseAndDuration() {
    var phase = buildPhase();
    var form = buildNewActivityForm();
    form.setWorkProgrammeActivityDateOption(WorkProgrammeActivityDateOption.RELATIVE_DATE);
    form.setRelativeEventId(phase.getId().toString());
    form.getRelativeDuration().setFromThreeFieldDuration(new ThreeFieldDuration(0, 6, 0));
    when(licenceScheduleTermService.getTermsByLicenceScheduleDetail(licenceScheduleDetail))
        .thenReturn(List.of(buildTerm()));
    when(licenceSchedulePhaseService.getPhaseByIdOrThrow(phase.getId())).thenReturn(phase);

    recordWorkProgrammeAmendmentDetailsService.saveNewActivity(form, applicationDetail, licenceScheduleDetail, null);

    var expected = buildNewActivity();
    expected.setId(null);
    expected.setDateOption(WorkProgrammeActivityDateOption.RELATIVE_DATE);
    expected.setLicenceSchedulePhase(phase);
    expected.setRelativeDuration(new ThreeFieldDuration(0, 6, 0));
    assertThat(captureSavedNewActivity()).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void saveNewActivity_whenRelativeToATerm_savesTheTermAndDuration() {
    var term = buildTerm();
    var form = buildNewActivityForm();
    form.setWorkProgrammeActivityDateOption(WorkProgrammeActivityDateOption.RELATIVE_DATE);
    form.setRelativeEventId(term.getId().toString());
    form.getRelativeDuration().setFromThreeFieldDuration(new ThreeFieldDuration(1, 0, 0));
    when(licenceScheduleTermService.getTermsByLicenceScheduleDetail(licenceScheduleDetail))
        .thenReturn(List.of(term));

    recordWorkProgrammeAmendmentDetailsService.saveNewActivity(form, applicationDetail, licenceScheduleDetail, null);

    var expected = buildNewActivity();
    expected.setId(null);
    expected.setDateOption(WorkProgrammeActivityDateOption.RELATIVE_DATE);
    expected.setLicenceScheduleTerm(term);
    expected.setRelativeDuration(new ThreeFieldDuration(1, 0, 0));
    assertThat(captureSavedNewActivity()).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void saveNewActivity_whenChangingFromATermToAPhase_updatesTheExistingRecordAndClearsTheTerm() {
    var existing = buildNewActivity();
    existing.setDateOption(WorkProgrammeActivityDateOption.WITHIN_A_TERM);
    existing.setLicenceScheduleTerm(buildTerm());
    mockExistingNewActivity(existing);
    var phase = buildPhase();
    var form = buildNewActivityForm();
    form.setWorkProgrammeActivityDateOption(WorkProgrammeActivityDateOption.WITHIN_A_PHASE);
    form.setLicenceSchedulePhaseId(phase.getId().toString());
    when(licenceSchedulePhaseService.getPhaseByIdOrThrow(phase.getId())).thenReturn(phase);

    recordWorkProgrammeAmendmentDetailsService.saveNewActivity(form, applicationDetail, licenceScheduleDetail, existing.getId());

    var expected = buildNewActivity();
    expected.setId(existing.getId());
    expected.setDateOption(WorkProgrammeActivityDateOption.WITHIN_A_PHASE);
    expected.setLicenceSchedulePhase(phase);
    assertThat(captureSavedNewActivity()).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void removeNewActivity_whenOtherDecisionsRemain_keepsTheSummaryAnswer() {
    var newActivity = buildNewActivity();
    mockExistingNewActivity(newActivity);
    when(recordOfDecisionWorkProgrammeRepository.existsByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(true);

    recordWorkProgrammeAmendmentDetailsService.removeNewActivity(applicationDetail, newActivity.getId());

    verify(recordOfDecisionNewWorkProgrammeRepository).delete(newActivity);
    verify(recordOfDecisionService, never()).clearWorkProgrammeSummaryOption(applicationDetail);
  }

  @Test
  void removeNewActivity_whenLastDecisionRemoved_clearsTheSummaryAnswer() {
    var newActivity = buildNewActivity();
    mockExistingNewActivity(newActivity);
    when(recordOfDecisionWorkProgrammeRepository.existsByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(false);
    when(recordOfDecisionNewWorkProgrammeRepository.existsByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(false);

    var description = recordWorkProgrammeAmendmentDetailsService.removeNewActivity(applicationDetail, newActivity.getId());

    assertThat(description).isEqualTo(newActivity.getDescription());
    verify(recordOfDecisionNewWorkProgrammeRepository).delete(newActivity);
    verify(recordOfDecisionService).clearWorkProgrammeSummaryOption(applicationDetail);
  }

  @Test
  void getNewActivityView_whenNotOnThisApplication_throwsNotFound() {
    var newActivityId = UUID.randomUUID();
    when(recordOfDecisionNewWorkProgrammeRepository
        .findByIdAndScheduleWorkProgrammeApplicationDetail(newActivityId, applicationDetail))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> recordWorkProgrammeAmendmentDetailsService
        .getNewActivityView(applicationDetail, newActivityId))
        .isInstanceOf(LmsEntityNotFoundException.class);
  }

  @Test
  void getRecordedAmendmentViews_whenNoDecisionsRecorded_returnsEmptyList() {
    mockRecordedWorkProgrammes();

    assertThat(recordWorkProgrammeAmendmentDetailsService.getRecordedAmendmentViews(applicationDetail)).isEmpty();
  }

  @Test
  void getRecordedAmendmentView_whenDecisionRecorded_returnsTheView() {
    var workProgramme = workProgrammeWithActivity(workProgrammeActivity);
    workProgramme.setDecision(WorkProgrammeAmendmentDecision.WAIVE);
    mockExistingWorkProgramme(workProgramme);
    mockActivityView(workProgrammeActivity, "Drill well to 3,000m");

    var view = recordWorkProgrammeAmendmentDetailsService
        .getRecordedAmendmentView(applicationDetail, workProgrammeActivity);

    assertThat(view).isEqualTo(new RecordWorkProgrammeAmendmentSummaryView(
        "Drill well to 3,000m",
        "27 July 2026",
        WorkProgrammeAmendmentDecision.WAIVE.getDisplayName(),
        null,
        null, null, null, null, false,
        changeUrl(workProgrammeActivity),
        removeUrl(workProgrammeActivity)));
  }

  @Test
  void getRecordedAmendmentView_whenNoDecisionRecorded_throwsNotFound() {
    mockNoExistingWorkProgramme();

    assertThatThrownBy(() -> recordWorkProgrammeAmendmentDetailsService
        .getRecordedAmendmentView(applicationDetail, workProgrammeActivity))
        .isInstanceOf(LmsEntityNotFoundException.class);
  }

  @Test
  void removeAmendmentDetails_whenOtherDecisionsRemain_deletesTheDecisionAndKeepsTheSummaryAnswer() {
    var workProgramme = workProgrammeWithActivity(workProgrammeActivity);
    var savedLicence = workProgrammeLicence(workProgramme, buildLicence(21, "P123"));
    mockExistingWorkProgramme(workProgramme);
    when(recordOfDecisionWorkProgrammeLicenceRepository.findAllByRecordOfDecisionWorkProgramme(workProgramme))
        .thenReturn(List.of(savedLicence));
    when(recordOfDecisionWorkProgrammeRepository.existsByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(true);

    recordWorkProgrammeAmendmentDetailsService.removeAmendmentDetails(applicationDetail, workProgrammeActivity);

    var inOrder = inOrder(recordOfDecisionWorkProgrammeLicenceRepository, recordOfDecisionWorkProgrammeRepository);
    inOrder.verify(recordOfDecisionWorkProgrammeLicenceRepository).deleteAll(List.of(savedLicence));
    inOrder.verify(recordOfDecisionWorkProgrammeRepository).delete(workProgramme);
    verify(recordOfDecisionService, never()).clearWorkProgrammeSummaryOption(applicationDetail);
  }

  @Test
  void removeAmendmentDetails_whenLastDecisionRemoved_clearsTheSummaryAnswer() {
    var workProgramme = workProgrammeWithActivity(workProgrammeActivity);
    mockExistingWorkProgramme(workProgramme);
    when(recordOfDecisionWorkProgrammeLicenceRepository.findAllByRecordOfDecisionWorkProgramme(workProgramme))
        .thenReturn(List.of());
    when(recordOfDecisionWorkProgrammeRepository.existsByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(false);

    recordWorkProgrammeAmendmentDetailsService.removeAmendmentDetails(applicationDetail, workProgrammeActivity);

    verify(recordOfDecisionWorkProgrammeRepository).delete(workProgramme);
    verify(recordOfDecisionService).clearWorkProgrammeSummaryOption(applicationDetail);
  }

  @Test
  void removeAmendmentDetails_whenNoDecisionRecorded_throwsNotFound() {
    mockNoExistingWorkProgramme();

    assertThatThrownBy(() -> recordWorkProgrammeAmendmentDetailsService
        .removeAmendmentDetails(applicationDetail, workProgrammeActivity))
        .isInstanceOf(LmsEntityNotFoundException.class);
  }

  private void mockScheduleActivityViews(WorkProgrammeActivityView... views) {
    when(scheduleWorkProgrammeApplicationService.getCurrentScheduleDetailFromApplicationDetail(applicationDetail))
        .thenReturn(licenceScheduleDetail);
    when(workProgrammeActivityService.getLicenceWorkProgramActivitiesViews(licenceScheduleDetail))
        .thenReturn(List.of(views));
  }

  private void mockRecordedWorkProgrammes(RecordOfDecisionWorkProgramme... workProgrammes) {
    when(recordOfDecisionWorkProgrammeRepository
        .findAllByScheduleWorkProgrammeApplicationDetail(applicationDetail))
        .thenReturn(List.of(workProgrammes));
  }

  private void mockExistingWorkProgramme(RecordOfDecisionWorkProgramme workProgramme) {
    when(recordOfDecisionWorkProgrammeRepository
        .findByScheduleWorkProgrammeApplicationDetailAndWorkProgrammeActivity(
            applicationDetail, workProgrammeActivity))
        .thenReturn(Optional.of(workProgramme));
  }

  private void mockNoExistingWorkProgramme() {
    when(recordOfDecisionWorkProgrammeRepository
        .findByScheduleWorkProgrammeApplicationDetailAndWorkProgrammeActivity(
            applicationDetail, workProgrammeActivity))
        .thenReturn(Optional.empty());
  }

  private RecordOfDecisionWorkProgramme workProgrammeWithActivity(WorkProgrammeActivity activity) {
    var workProgramme = new RecordOfDecisionWorkProgramme();
    workProgramme.setId(UUID.randomUUID());
    workProgramme.setScheduleWorkProgrammeApplicationDetail(applicationDetail);
    workProgramme.setWorkProgrammeActivity(activity);
    return workProgramme;
  }

  private RecordOfDecisionWorkProgrammeLicence workProgrammeLicence(
      RecordOfDecisionWorkProgramme workProgramme,
      Licence licence
  ) {
    var workProgrammeLicence = new RecordOfDecisionWorkProgrammeLicence();
    workProgrammeLicence.setId(UUID.randomUUID());
    workProgrammeLicence.setRecordOfDecisionWorkProgramme(workProgramme);
    workProgrammeLicence.setLicence(licence);
    return workProgrammeLicence;
  }

  private String changeUrl(WorkProgrammeActivity activity) {
    return ReverseRouter.route(on(RecordWorkProgrammeAmendmentDetailsController.class)
        .renderForm(applicationDetail.getId(), activity.getId(), null, null));
  }

  private String removeUrl(WorkProgrammeActivity activity) {
    return ReverseRouter.route(on(RecordWorkProgrammeAmendmentRemoveController.class)
        .renderForm(applicationDetail.getId(), activity.getId(), null, null));
  }

  private void mockActivityView(WorkProgrammeActivity activity, String description) {
    when(workProgrammeActivityService.createWorkProgrammeActivityView(activity))
        .thenReturn(buildActivityView(activity.getId().toString(), description));
  }

  private WorkProgrammeActivityView buildActivityView(String id, String description) {
    return new WorkProgrammeActivityView(
        id,
        "27 July 2026",
        WorkProgrammeActivityCategory.DRILL_WELL.getDisplayName(),
        description,
        "%s due by 27 July 2026".formatted(WorkProgrammeActivityCategory.DRILL_WELL.getDisplayName()),
        WorkProgrammeActivityCommitment.FIRM.getDisplayName(),
        WorkProgrammeStatus.OPEN);
  }

  private WorkProgrammeActivity buildActivity(UUID id, String description) {
    var activity = new WorkProgrammeActivity();
    activity.setId(id);
    activity.setDescription(description);
    activity.setCategory(WorkProgrammeActivityCategory.DRILL_WELL);
    activity.setCommitment(WorkProgrammeActivityCommitment.FIRM);
    activity.setDueDate(LocalDate.of(2026, Month.JULY, 27));
    return activity;
  }

  private void mockExistingNewActivity(RecordOfDecisionNewWorkProgramme newActivity) {
    when(recordOfDecisionNewWorkProgrammeRepository
        .findByIdAndScheduleWorkProgrammeApplicationDetail(newActivity.getId(), applicationDetail))
        .thenReturn(Optional.of(newActivity));
  }

  private RecordOfDecisionNewWorkProgramme captureSavedNewActivity() {
    var captor = ArgumentCaptor.forClass(RecordOfDecisionNewWorkProgramme.class);
    verify(recordOfDecisionNewWorkProgrammeRepository).save(captor.capture());
    return captor.getValue();
  }

  private RecordOfDecisionNewWorkProgramme buildNewActivity() {
    var newActivity = new RecordOfDecisionNewWorkProgramme();
    newActivity.setId(UUID.randomUUID());
    newActivity.setScheduleWorkProgrammeApplicationDetail(applicationDetail);
    newActivity.setCategory(WorkProgrammeActivityCategory.DRILL_WELL);
    newActivity.setDescription("Shoot 2D seismic");
    newActivity.setCommitment(WorkProgrammeActivityCommitment.FIRM);
    return newActivity;
  }

  private WorkProgrammeActivityForm buildNewActivityForm() {
    var form = new WorkProgrammeActivityForm();
    form.setWorkProgrammeActivityCategory(WorkProgrammeActivityCategory.DRILL_WELL);
    form.setDescription("Shoot 2D seismic");
    form.setWorkProgrammeActivityCommitment(WorkProgrammeActivityCommitment.FIRM);
    return form;
  }

  private LicenceScheduleTerm buildTerm() {
    return LicenceScheduleTermTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStartDate(LocalDate.of(2026, Month.JANUARY, 1))
        .withEndDate(LocalDate.of(2030, Month.DECEMBER, 31))
        .build();
  }

  private LicenceSchedulePhase buildPhase() {
    return LicenceSchedulePhaseTestUtil.builder()
        .withId(UUID.randomUUID())
        .withStartDate(LocalDate.of(2027, Month.JANUARY, 1))
        .withEndDate(LocalDate.of(2028, Month.DECEMBER, 31))
        .build();
  }

  private String newActivityChangeUrl(RecordOfDecisionNewWorkProgramme newActivity) {
    return ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
        .renderChangeForm(applicationDetail.getId(), newActivity.getId(), null));
  }

  private String newActivityRemoveUrl(RecordOfDecisionNewWorkProgramme newActivity) {
    return ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
        .renderRemove(applicationDetail.getId(), newActivity.getId(), null));
  }

  private Licence buildLicence(Integer id, String licenceReference) {
    return LicenceTestUtil.builder()
        .withId(id)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .withLicenceReference(licenceReference)
        .build();
  }
}
