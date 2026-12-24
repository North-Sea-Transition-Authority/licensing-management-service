package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.commons.lang3.BooleanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.nstauthority.licensingmanagementservice.components.duration.ThreeFieldDurationDisplayUtil;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.internalapi.LicenceJson;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.calculation.LicenceScheduleCalculationService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulephase.LicenceSchedulePhaseService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduleterm.LicenceScheduleTermService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivity;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityCategory;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityForm;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.amendjourney.WorkProgrammeActivityView;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Service
public class RecordWorkProgrammeAmendmentDetailsService {

  private final RecordOfDecisionWorkProgrammeRepository recordOfDecisionWorkProgrammeRepository;
  private final RecordOfDecisionWorkProgrammeLicenceRepository recordOfDecisionWorkProgrammeLicenceRepository;
  private final ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService;
  private final WorkProgrammeActivityService workProgrammeActivityService;
  private final LicenceService licenceService;
  private final RecordOfDecisionService recordOfDecisionService;
  private final RecordOfDecisionNewWorkProgrammeRepository recordOfDecisionNewWorkProgrammeRepository;
  private final LicenceScheduleTermService licenceScheduleTermService;
  private final LicenceSchedulePhaseService licenceSchedulePhaseService;
  private final LicenceScheduleCalculationService licenceScheduleCalculationService;

  public RecordWorkProgrammeAmendmentDetailsService(
      RecordOfDecisionWorkProgrammeRepository recordOfDecisionWorkProgrammeRepository,
      RecordOfDecisionWorkProgrammeLicenceRepository recordOfDecisionWorkProgrammeLicenceRepository,
      ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService,
      WorkProgrammeActivityService workProgrammeActivityService,
      LicenceService licenceService,
      RecordOfDecisionService recordOfDecisionService,
      RecordOfDecisionNewWorkProgrammeRepository recordOfDecisionNewWorkProgrammeRepository,
      LicenceScheduleTermService licenceScheduleTermService,
      LicenceSchedulePhaseService licenceSchedulePhaseService,
      LicenceScheduleCalculationService licenceScheduleCalculationService
  ) {
    this.recordOfDecisionWorkProgrammeRepository = recordOfDecisionWorkProgrammeRepository;
    this.recordOfDecisionWorkProgrammeLicenceRepository = recordOfDecisionWorkProgrammeLicenceRepository;
    this.scheduleWorkProgrammeApplicationService = scheduleWorkProgrammeApplicationService;
    this.workProgrammeActivityService = workProgrammeActivityService;
    this.licenceService = licenceService;
    this.recordOfDecisionService = recordOfDecisionService;
    this.recordOfDecisionNewWorkProgrammeRepository = recordOfDecisionNewWorkProgrammeRepository;
    this.licenceScheduleTermService = licenceScheduleTermService;
    this.licenceSchedulePhaseService = licenceSchedulePhaseService;
    this.licenceScheduleCalculationService = licenceScheduleCalculationService;
  }

  public boolean hasAmendmentDetails(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    return hasExistingActivityDecisions(applicationDetail)
        || recordOfDecisionNewWorkProgrammeRepository.existsByScheduleWorkProgrammeApplicationDetail(applicationDetail);
  }

  boolean hasExistingActivityDecisions(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    return recordOfDecisionWorkProgrammeRepository.existsByScheduleWorkProgrammeApplicationDetail(applicationDetail);
  }

  public boolean isActivityAlreadyDecided(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      String workProgrammeActivityId
  ) {
    if (workProgrammeActivityId == null) {
      return false;
    }

    try {
      return recordOfDecisionWorkProgrammeRepository
          .existsByScheduleWorkProgrammeApplicationDetailAndWorkProgrammeActivityId(
              applicationDetail, UUID.fromString(workProgrammeActivityId));
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  public List<WorkProgrammeActivityView> getSelectableActivityViews(
      ScheduleWorkProgrammeApplicationDetail applicationDetail
  ) {
    var alreadyRecordedIds = recordOfDecisionWorkProgrammeRepository
        .findAllByScheduleWorkProgrammeApplicationDetail(applicationDetail)
        .stream()
        .map(workProgramme -> workProgramme.getWorkProgrammeActivity().getId().toString())
        .collect(Collectors.toSet());

    var licenceScheduleDetail = scheduleWorkProgrammeApplicationService
        .getCurrentScheduleDetailFromApplicationDetail(applicationDetail);

    return workProgrammeActivityService.getLicenceWorkProgramActivitiesViews(licenceScheduleDetail)
        .stream()
        .filter(view -> !alreadyRecordedIds.contains(view.id()))
        .toList();
  }

  public List<RecordWorkProgrammeAmendmentSummaryView> getRecordedAmendmentViews(
      ScheduleWorkProgrammeApplicationDetail applicationDetail
  ) {
    var existingActivityViews = recordOfDecisionWorkProgrammeRepository
        .findAllByScheduleWorkProgrammeApplicationDetail(applicationDetail)
        .stream()
        .map(this::toSummaryView);

    return Stream.concat(existingActivityViews, getNewActivityViews(applicationDetail).stream()).toList();
  }

  public List<RecordWorkProgrammeAmendmentSummaryView> getNewActivityViews(
      ScheduleWorkProgrammeApplicationDetail applicationDetail
  ) {
    return recordOfDecisionNewWorkProgrammeRepository
        .findAllByScheduleWorkProgrammeApplicationDetail(applicationDetail)
        .stream()
        .map(this::toSummaryView)
        .toList();
  }

  public RecordWorkProgrammeAmendmentSummaryView getNewActivityView(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      UUID newWorkProgrammeId
  ) {
    return toSummaryView(getNewWorkProgrammeOrThrow(applicationDetail, newWorkProgrammeId));
  }

  public WorkProgrammeActivityForm getFilledNewActivityForm(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      UUID newWorkProgrammeId
  ) {
    var newWorkProgramme = getNewWorkProgrammeOrThrow(applicationDetail, newWorkProgrammeId);

    var form = new WorkProgrammeActivityForm();
    form.setWorkProgrammeActivityCategory(newWorkProgramme.getCategory());
    form.setOtherCategoryName(newWorkProgramme.getOtherCategoryName());
    form.setDescription(newWorkProgramme.getDescription());
    form.setWorkProgrammeActivityCommitment(newWorkProgramme.getCommitment());
    form.setWorkProgrammeActivityDateOption(newWorkProgramme.getDateOption());
    form.setComments(newWorkProgramme.getComments());

    var termId = Optional.ofNullable(newWorkProgramme.getLicenceScheduleTerm())
        .map(term -> term.getId().toString())
        .orElse(null);
    var phaseId = Optional.ofNullable(newWorkProgramme.getLicenceSchedulePhase())
        .map(phase -> phase.getId().toString())
        .orElse(null);

    switch (newWorkProgramme.getDateOption()) {
      case WITHIN_A_TERM -> form.setLicenceScheduleTermId(termId);
      case WITHIN_A_PHASE -> form.setLicenceSchedulePhaseId(phaseId);
      default -> {
        form.setRelativeEventId(termId != null ? termId : phaseId);
        form.getRelativeDuration().setFromThreeFieldDuration(newWorkProgramme.getRelativeDuration());
      }
    }

    return form;
  }

  @Transactional
  public void saveNewActivity(
      WorkProgrammeActivityForm form,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      LicenceScheduleDetail licenceScheduleDetail,
      UUID newWorkProgrammeId
  ) {
    var newWorkProgramme = newWorkProgrammeId == null
        ? new RecordOfDecisionNewWorkProgramme()
        : getNewWorkProgrammeOrThrow(applicationDetail, newWorkProgrammeId);

    newWorkProgramme.setScheduleWorkProgrammeApplicationDetail(applicationDetail);
    newWorkProgramme.setCategory(form.getWorkProgrammeActivityCategory());
    newWorkProgramme.setOtherCategoryName(
        form.getWorkProgrammeActivityCategory() == WorkProgrammeActivityCategory.OTHER_ACTIVITY
            ? form.getOtherCategoryName()
            : null);
    newWorkProgramme.setDescription(form.getDescription());
    newWorkProgramme.setCommitment(form.getWorkProgrammeActivityCommitment());
    newWorkProgramme.setDateOption(form.getWorkProgrammeActivityDateOption());
    newWorkProgramme.setComments(form.getComments());
    newWorkProgramme.setLicenceScheduleTerm(null);
    newWorkProgramme.setLicenceSchedulePhase(null);
    newWorkProgramme.setRelativeDuration(null);

    switch (form.getWorkProgrammeActivityDateOption()) {
      case WITHIN_A_TERM -> newWorkProgramme.setLicenceScheduleTerm(
          licenceScheduleTermService.getTermByIdOrThrow(UUID.fromString(form.getLicenceScheduleTermId())));
      case WITHIN_A_PHASE -> newWorkProgramme.setLicenceSchedulePhase(
          licenceSchedulePhaseService.getPhaseByIdOrThrow(UUID.fromString(form.getLicenceSchedulePhaseId())));
      default -> {
        setRelativeEvent(newWorkProgramme, form, licenceScheduleDetail);
        newWorkProgramme.setRelativeDuration(form.getRelativeDuration().toThreeFieldDuration());
      }
    }

    recordOfDecisionNewWorkProgrammeRepository.save(newWorkProgramme);
  }

  @Transactional
  public String removeNewActivity(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      UUID newWorkProgrammeId
  ) {
    var newWorkProgramme = getNewWorkProgrammeOrThrow(applicationDetail, newWorkProgrammeId);
    recordOfDecisionNewWorkProgrammeRepository.delete(newWorkProgramme);

    if (!hasAmendmentDetails(applicationDetail)) {
      recordOfDecisionService.clearWorkProgrammeSummaryOption(applicationDetail);
    }

    return newWorkProgramme.getDescription();
  }

  // Relative event options mix terms and phases, so the id has to be matched against the terms first
  private void setRelativeEvent(
      RecordOfDecisionNewWorkProgramme newWorkProgramme,
      WorkProgrammeActivityForm form,
      LicenceScheduleDetail licenceScheduleDetail
  ) {
    var eventId = UUID.fromString(form.getRelativeEventId());

    licenceScheduleTermService.getTermsByLicenceScheduleDetail(licenceScheduleDetail)
        .stream()
        .filter(term -> term.getId().equals(eventId))
        .findFirst()
        .ifPresentOrElse(
            newWorkProgramme::setLicenceScheduleTerm,
            () -> newWorkProgramme.setLicenceSchedulePhase(licenceSchedulePhaseService.getPhaseByIdOrThrow(eventId)));
  }

  private RecordWorkProgrammeAmendmentSummaryView toSummaryView(RecordOfDecisionNewWorkProgramme newWorkProgramme) {
    var applicationDetailId = newWorkProgramme.getScheduleWorkProgrammeApplicationDetail().getId();

    var category = newWorkProgramme.getCategory() == WorkProgrammeActivityCategory.OTHER_ACTIVITY
        ? newWorkProgramme.getOtherCategoryName()
        : newWorkProgramme.getCategory().getDisplayName();

    return RecordWorkProgrammeAmendmentSummaryView.forNewActivity(
        newWorkProgramme.getDescription(),
        DateFormatUtil.convertToDisplayText(resolveDueDate(newWorkProgramme)),
        category,
        newWorkProgramme.getCommitment().getDisplayName(),
        newWorkProgramme.getComments(),
        ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
            .renderChangeForm(applicationDetailId, newWorkProgramme.getId(), null)),
        ReverseRouter.route(on(RecordNewWorkProgrammeActivityController.class)
            .renderRemove(applicationDetailId, newWorkProgramme.getId(), null)));
  }

  private LocalDate resolveDueDate(RecordOfDecisionNewWorkProgramme newWorkProgramme) {
    var term = newWorkProgramme.getLicenceScheduleTerm();
    var phase = newWorkProgramme.getLicenceSchedulePhase();

    return switch (newWorkProgramme.getDateOption()) {
      case WITHIN_A_TERM -> term.getEndDate();
      case WITHIN_A_PHASE -> phase.getEndDate();
      case RELATIVE_DATE -> licenceScheduleCalculationService.calculateRelativeStartDueDate(
          term != null ? term.getStartDate() : phase.getStartDate(),
          newWorkProgramme.getRelativeDuration());
    };
  }

  private RecordOfDecisionNewWorkProgramme getNewWorkProgrammeOrThrow(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      UUID newWorkProgrammeId
  ) {
    return recordOfDecisionNewWorkProgrammeRepository
        .findByIdAndScheduleWorkProgrammeApplicationDetail(newWorkProgrammeId, applicationDetail)
        .orElseThrow(() -> new LmsEntityNotFoundException(
            "New work programme activity %s not found".formatted(newWorkProgrammeId)));
  }

  public RecordWorkProgrammeAmendmentSummaryView getRecordedAmendmentView(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      WorkProgrammeActivity workProgrammeActivity
  ) {
    return toSummaryView(getWorkProgrammeOrThrow(applicationDetail, workProgrammeActivity));
  }

  private RecordWorkProgrammeAmendmentSummaryView toSummaryView(RecordOfDecisionWorkProgramme workProgramme) {
    var activityView = workProgrammeActivityService
        .createWorkProgrammeActivityView(workProgramme.getWorkProgrammeActivity());

    var amendedDuration = Boolean.TRUE.equals(workProgramme.getAmendDuration())
        ? ThreeFieldDurationDisplayUtil.convertToDisplayText(workProgramme.getAmendedDuration())
        : null;

    var amendedText = Boolean.TRUE.equals(workProgramme.getAmendText())
        ? workProgramme.getAmendedText()
        : null;

    return RecordWorkProgrammeAmendmentSummaryView.forDecision(
        workProgramme.getWorkProgrammeActivity().getDescription(),
        activityView.dueDate(),
        workProgramme.getDecision().getDisplayName(),
        amendedDuration,
        amendedText,
        buildChangeUrl(workProgramme),
        buildRemoveUrl(workProgramme));
  }

  private String buildChangeUrl(RecordOfDecisionWorkProgramme workProgramme) {
    return ReverseRouter.route(on(RecordWorkProgrammeAmendmentDetailsController.class).renderForm(
        workProgramme.getScheduleWorkProgrammeApplicationDetail().getId(),
        workProgramme.getWorkProgrammeActivity().getId(),
        null,
        null));
  }

  private String buildRemoveUrl(RecordOfDecisionWorkProgramme workProgramme) {
    return ReverseRouter.route(on(RecordWorkProgrammeAmendmentRemoveController.class).renderForm(
        workProgramme.getScheduleWorkProgrammeApplicationDetail().getId(),
        workProgramme.getWorkProgrammeActivity().getId(),
        null,
        null));
  }

  public RecordWorkProgrammeAmendmentDetailsForm getFilledForm(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      WorkProgrammeActivity workProgrammeActivity
  ) {
    var form = new RecordWorkProgrammeAmendmentDetailsForm();

    findWorkProgramme(applicationDetail, workProgrammeActivity).ifPresent(workProgramme -> {
      form.setDecision(workProgramme.getDecision());
      form.setAmendDuration(workProgramme.getAmendDuration());
      form.setAmendText(workProgramme.getAmendText());
      form.setAmendedText(workProgramme.getAmendedText());

      if (workProgramme.getAmendedDuration() != null) {
        form.getAmendedDuration().setFromThreeFieldDuration(workProgramme.getAmendedDuration());
      }

      form.setTargetLicenceIds(recordOfDecisionWorkProgrammeLicenceRepository
          .findAllByRecordOfDecisionWorkProgramme(workProgramme)
          .stream()
          .map(workProgrammeLicence -> workProgrammeLicence.getLicence().getId().toString())
          .toList());
    });

    return form;
  }

  public List<LicenceJson> getTargetLicenceSelections(List<String> targetLicenceIds) {
    return getTargetLicences(targetLicenceIds)
        .stream()
        .map(licence -> new LicenceJson(licence.getId(), licence.getLicenceReference()))
        .toList();
  }

  @Transactional
  public void saveAmendmentDetails(
      RecordWorkProgrammeAmendmentDetailsForm form,
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      WorkProgrammeActivity workProgrammeActivity
  ) {
    var workProgramme = findWorkProgramme(applicationDetail, workProgrammeActivity)
        .orElseGet(RecordOfDecisionWorkProgramme::new);

    workProgramme.setScheduleWorkProgrammeApplicationDetail(applicationDetail);
    workProgramme.setWorkProgrammeActivity(workProgrammeActivity);
    workProgramme.setDecision(form.getDecision());

    setAmendmentAnswers(workProgramme, form);

    recordOfDecisionWorkProgrammeRepository.save(workProgramme);

    saveTargetLicences(workProgramme, form);
  }

  @Transactional
  public void removeAmendmentDetails(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      WorkProgrammeActivity workProgrammeActivity
  ) {
    var workProgramme = getWorkProgrammeOrThrow(applicationDetail, workProgrammeActivity);

    recordOfDecisionWorkProgrammeLicenceRepository.deleteAll(
        recordOfDecisionWorkProgrammeLicenceRepository.findAllByRecordOfDecisionWorkProgramme(workProgramme));
    recordOfDecisionWorkProgrammeRepository.delete(workProgramme);

    if (!hasAmendmentDetails(applicationDetail)) {
      recordOfDecisionService.clearWorkProgrammeSummaryOption(applicationDetail);
    }
  }

  private void setAmendmentAnswers(
      RecordOfDecisionWorkProgramme workProgramme,
      RecordWorkProgrammeAmendmentDetailsForm form
  ) {
    if (form.getDecision() != WorkProgrammeAmendmentDecision.AMEND) {
      workProgramme.setAmendDuration(null);
      workProgramme.setAmendText(null);
      workProgramme.setAmendedDuration(null);
      workProgramme.setAmendedText(null);
      return;
    }

    var amendDuration = BooleanUtils.isTrue(form.getAmendDuration());
    var amendText = BooleanUtils.isTrue(form.getAmendText());

    workProgramme.setAmendDuration(amendDuration);
    workProgramme.setAmendText(amendText);
    workProgramme.setAmendedDuration(amendDuration ? form.getAmendedDuration().toThreeFieldDuration() : null);
    workProgramme.setAmendedText(amendText ? form.getAmendedText() : null);
  }

  private void saveTargetLicences(
      RecordOfDecisionWorkProgramme workProgramme,
      RecordWorkProgrammeAmendmentDetailsForm form
  ) {
    var targetLicences = form.getDecision() == WorkProgrammeAmendmentDecision.COMPLETE_ON_ANOTHER_LICENCE
        ? getTargetLicences(form.getTargetLicenceIds())
        : List.<Licence>of();

    var targetLicenceIds = targetLicences.stream()
        .map(Licence::getId)
        .collect(Collectors.toSet());

    var savedWorkProgrammeLicences = recordOfDecisionWorkProgrammeLicenceRepository
        .findAllByRecordOfDecisionWorkProgramme(workProgramme);

    savedWorkProgrammeLicences.stream()
        .filter(workProgrammeLicence -> !targetLicenceIds.contains(workProgrammeLicence.getLicence().getId()))
        .forEach(recordOfDecisionWorkProgrammeLicenceRepository::delete);

    var savedLicenceIds = savedWorkProgrammeLicences.stream()
        .map(workProgrammeLicence -> workProgrammeLicence.getLicence().getId())
        .collect(Collectors.toSet());

    var newWorkProgrammeLicences = targetLicences.stream()
        .filter(licence -> !savedLicenceIds.contains(licence.getId()))
        .map(licence -> {
          var workProgrammeLicence = new RecordOfDecisionWorkProgrammeLicence();
          workProgrammeLicence.setRecordOfDecisionWorkProgramme(workProgramme);
          workProgrammeLicence.setLicence(licence);
          return workProgrammeLicence;
        })
        .toList();

    recordOfDecisionWorkProgrammeLicenceRepository.saveAll(newWorkProgrammeLicences);
  }

  private List<Licence> getTargetLicences(List<String> targetLicenceIds) {
    if (targetLicenceIds == null || targetLicenceIds.isEmpty()) {
      return List.of();
    }

    var licenceIds = targetLicenceIds.stream()
        .map(Integer::valueOf)
        .toList();

    return licenceService.getLicencesByIds(licenceIds);
  }

  private RecordOfDecisionWorkProgramme getWorkProgrammeOrThrow(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      WorkProgrammeActivity workProgrammeActivity
  ) {
    return findWorkProgramme(applicationDetail, workProgrammeActivity)
        .orElseThrow(() -> new LmsEntityNotFoundException(
            "Work programme amendment decision for activity %s not found".formatted(workProgrammeActivity.getId())));
  }

  private Optional<RecordOfDecisionWorkProgramme> findWorkProgramme(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      WorkProgrammeActivity workProgrammeActivity
  ) {
    return recordOfDecisionWorkProgrammeRepository
        .findByScheduleWorkProgrammeApplicationDetailAndWorkProgrammeActivity(applicationDetail, workProgrammeActivity);
  }
}
