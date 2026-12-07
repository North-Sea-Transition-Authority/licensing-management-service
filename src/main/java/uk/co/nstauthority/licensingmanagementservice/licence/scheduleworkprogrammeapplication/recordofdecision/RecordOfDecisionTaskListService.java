package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.DspChanges;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.EnergyPortalUserJson;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.EnergyPortalUserService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.WebUserAccountId;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileService;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.decision.ApplicationDecisionDetailService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationContext;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp.UploadDspFileUsage;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp.UploadDspService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListSection;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListSectionService;

@Service
public class RecordOfDecisionTaskListService {

  static final String SIGNED_DSP_HEADING = "Signed DSP";
  static final String DSP_ADDENDUMS_HEADING = "DSP addendums";
  static final String DSP_CORRECTED_CHANGE = "The DSP was replaced with a corrected version.";
  static final String ONE_DSP_ADDENDUM_ADDED_CHANGE = "1 DSP addendum was added.";
  static final String DSP_ADDENDUMS_ADDED_CHANGE = "%d DSP addendums were added.";
  static final String ONE_DSP_ADDENDUM_CORRECTED_CHANGE = "1 DSP addendum was corrected.";
  static final String DSP_ADDENDUMS_CORRECTED_CHANGE = "%d DSP addendums were corrected.";
  static final String SUBMITTED_BY_USER_PURPOSE = "Fetch submitted by user for record of decision task list";
  static final String STEWARD_USER_PURPOSE = "Fetch steward user for record of decision task list";

  private final List<TaskListSectionService<RecordOfDecisionTaskListContext>> taskListSectionServices;
  private final ApplicationFileService applicationFileService;
  private final LicenceService licenceService;
  private final EnergyPortalUserService energyPortalUserService;
  private final ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService;
  private final ApplicationDecisionDetailService applicationDecisionDetailService;
  private final CaseEventService caseEventService;
  private final UploadDspService uploadDspService;

  @Autowired
  public RecordOfDecisionTaskListService(
      List<TaskListSectionService<RecordOfDecisionTaskListContext>> taskListSectionServices,
      ApplicationFileService applicationFileService,
      LicenceService licenceService,
      EnergyPortalUserService energyPortalUserService,
      ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService,
      ApplicationDecisionDetailService applicationDecisionDetailService,
      CaseEventService caseEventService,
      UploadDspService uploadDspService
  ) {
    this.taskListSectionServices = taskListSectionServices;
    this.applicationFileService = applicationFileService;
    this.licenceService = licenceService;
    this.energyPortalUserService = energyPortalUserService;
    this.scheduleWorkProgrammeApplicationService = scheduleWorkProgrammeApplicationService;
    this.applicationDecisionDetailService = applicationDecisionDetailService;
    this.caseEventService = caseEventService;
    this.uploadDspService = uploadDspService;
  }

  public List<TaskListSection> getTaskListSections(RecordOfDecisionTaskListContext context, ServiceUserDetail user) {
    return taskListSectionServices.stream()
        .map(taskListSectionService -> taskListSectionService.getSection(context, user))
        .flatMap(Optional::stream)
        .sorted(Comparator.comparing(TaskListSection::displayOrder))
        .toList();
  }

  public boolean isSubmittable(RecordOfDecisionTaskListContext context, ServiceUserDetail user) {
    return getTaskListSections(context, user)
        .stream()
        .allMatch(TaskListSection::isCompleted);
  }

  @Transactional
  public void startDecision(ScheduleWorkProgrammeApplicationDetail applicationDetail, ServiceUserDetail user) {
    var application = applicationDetail.getScheduleWorkProgrammeApplication();

    if (applicationDecisionDetailService.findDraftDecision(application).isPresent()) {
      return;
    }

    applicationDecisionDetailService.createDraftDecision(application, user);
    scheduleWorkProgrammeApplicationService.draftDecisionCreated(application);
    caseEventService.recordCaseEvent(CaseEventType.DRAFT_DECISION_STARTED, application, null);
  }

  @Transactional
  public void submit(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    var application = applicationDetail.getScheduleWorkProgrammeApplication();
    scheduleWorkProgrammeApplicationService.decisionRecorded(applicationDetail);
    applicationDecisionDetailService.completeDraftDecision(application);
    caseEventService.recordCaseEvent(CaseEventType.DECISION_RECORDED, application, null);
  }

  public List<String> getDspChangesSinceDecisionStarted(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    var application = applicationDetail.getScheduleWorkProgrammeApplication();

    return applicationDecisionDetailService.findDraftDecision(application)
        .map(draftDecision -> caseEventService.getDspChangesSince(application, draftDecision.getCreatedDatetime()))
        .map(RecordOfDecisionTaskListService::describeDspChanges)
        .orElse(List.of());
  }

  private static List<String> describeDspChanges(DspChanges dspChanges) {
    var changes = new ArrayList<String>();
    if (dspChanges.corrections() > 0) {
      changes.add(DSP_CORRECTED_CHANGE);
    }
    addCountedChange(
        changes, dspChanges.addendumsAdded(), ONE_DSP_ADDENDUM_ADDED_CHANGE, DSP_ADDENDUMS_ADDED_CHANGE);
    addCountedChange(
        changes, dspChanges.addendumsCorrected(), ONE_DSP_ADDENDUM_CORRECTED_CHANGE, DSP_ADDENDUMS_CORRECTED_CHANGE);
    return changes;
  }

  private static void addCountedChange(List<String> changes, int count, String oneMessage, String manyMessage) {
    if (count == 1) {
      changes.add(oneMessage);
    } else if (count > 1) {
      changes.add(manyMessage.formatted(count));
    }
  }

  // TODO: placeholder for the signed DSP
  public Optional<SummaryItem> getSignedDspSummaryItem(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    var uploadedFiles = applicationFileService.getUploadedFiles(
        UploadDspFileUsage.fromApplication(applicationDetail.getScheduleWorkProgrammeApplication()));

    if (uploadedFiles.isEmpty()) {
      return Optional.empty();
    }

    var fileViews = uploadedFiles.stream()
        .map(file -> SummaryFileView.newFromUploadedFile(
            file.getKey(),
            file,
            ReverseRouter.route(on(RecordOfDecisionTaskListController.class)
                .downloadSignedDsp(file.getId(), applicationDetail.getId(), null, null))))
        .toList();

    var cards = new ArrayList<SummaryCard>();
    cards.add(SummaryCard.filesSummaryCardWithHeading(SIGNED_DSP_HEADING, fileViews));

    var addendumFileViews = uploadDspService.getOrderedAddendumFiles(applicationDetail.getScheduleWorkProgrammeApplication())
        .stream()
        .map(file -> SummaryFileView.newFromUploadedFile(
            file.getKey(),
            file,
            ReverseRouter.route(on(RecordOfDecisionTaskListController.class)
                .downloadDspAddendum(file.getId(), applicationDetail.getId(), null, null))))
        .toList();
    if (!addendumFileViews.isEmpty()) {
      cards.add(SummaryCard.filesSummaryCardWithHeading(DSP_ADDENDUMS_HEADING, addendumFileViews));
    }

    return Optional.of(SummaryItem.withCards(null, cards));
  }

  public ScheduleWorkProgrammeApplicationContext getApplicationContext(
      ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    var licence = applicationDetail.getLicence();

    var submittedByUser = energyPortalUserService.getByWuaId(
        WebUserAccountId.from(applicationDetail.getSubmittedByWuaId()),
        SUBMITTED_BY_USER_PURPOSE);

    var summaryDataView = SummaryDataView.newBuilder()
        .addStringValue("Submitted by", submittedByUser.displayNameAndEmail())
        .addStringValue("Submission date",
            DateFormatUtil.convertToDisplayTextWithTime(applicationDetail.getSubmittedDatetime()))
        .addStringValue("Steward", getStewardName(applicationDetail.getScheduleWorkProgrammeApplication()))
        .build();

    return new ScheduleWorkProgrammeApplicationContext(
        applicationDetail.getScheduleWorkProgrammeApplication().getApplicationReference(),
        licenceService.getLicencePageCaption(licence),
        List.of(summaryDataView));
  }

  private String getStewardName(ScheduleWorkProgrammeApplication application) {
    return Optional.ofNullable(application.getStewardWuaId())
        .map(wuaId -> WebUserAccountId.from(application.getStewardWuaId()))
        .flatMap(webUserAccountId -> energyPortalUserService.findByWuaId(webUserAccountId, STEWARD_USER_PURPOSE))
        .map(EnergyPortalUserJson::displayName)
        .orElse("Not allocated");
  }
}
