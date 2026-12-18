package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication;

import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseUpdateSubmittedPayload;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationReferenceUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationSubmissionEmailService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.licenseeinformation.LicenseeInformationForm;
import uk.co.nstauthority.licensingmanagementservice.licence.crosslicenceeventtracker.CrossLicenceEventTrackerService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailStatus;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamScopeReference;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamType;
import uk.co.nstauthority.licensingmanagementservice.teams.management.TeamManagementService;
import uk.co.nstauthority.licensingmanagementservice.util.DateUtil;

@Service
public class ScheduleWorkProgrammeApplicationService {
  private static final String APPLICATION_REFERENCE_FORMAT = "LMS/EAA/%d/%d/1";

  private final ScheduleWorkProgrammeApplicationRepository scheduleWorkProgrammeApplicationRepository;
  private final ScheduleWorkProgrammeApplicationDetailRepository scheduleWorkProgrammeApplicationDetailRepository;
  private final LicenceScheduleDetailService licenceScheduleDetailService;
  private final Clock clock;
  private final IndustryRoleService industryRoleService;
  private final TeamManagementService teamManagementService;
  private final ApplicationSubmissionEmailService applicationSubmissionEmailService;
  private final CrossLicenceEventTrackerService crossLicenceEventTrackerService;
  private final CaseEventService caseEventService;
  private final ScheduleWorkProgrammeApplicationDetailRequestCache scheduleWorkProgrammeApplicationDetailRequestCache;

  public ScheduleWorkProgrammeApplicationService(
      ScheduleWorkProgrammeApplicationRepository scheduleWorkProgrammeApplicationRepository,
      ScheduleWorkProgrammeApplicationDetailRepository scheduleWorkProgrammeApplicationDetailRepository,
      LicenceScheduleDetailService licenceScheduleDetailService,
      Clock clock,
      IndustryRoleService industryRoleService,
      TeamManagementService teamManagementService,
      ApplicationSubmissionEmailService applicationSubmissionEmailService,
      CrossLicenceEventTrackerService crossLicenceEventTrackerService,
      CaseEventService caseEventService,
      ScheduleWorkProgrammeApplicationDetailRequestCache scheduleWorkProgrammeApplicationDetailRequestCache) {
    this.scheduleWorkProgrammeApplicationRepository = scheduleWorkProgrammeApplicationRepository;
    this.scheduleWorkProgrammeApplicationDetailRepository = scheduleWorkProgrammeApplicationDetailRepository;
    this.licenceScheduleDetailService = licenceScheduleDetailService;
    this.clock = clock;
    this.industryRoleService = industryRoleService;
    this.teamManagementService = teamManagementService;
    this.applicationSubmissionEmailService = applicationSubmissionEmailService;
    this.crossLicenceEventTrackerService = crossLicenceEventTrackerService;
    this.caseEventService = caseEventService;
    this.scheduleWorkProgrammeApplicationDetailRequestCache = scheduleWorkProgrammeApplicationDetailRequestCache;
  }

  @Transactional
  public ScheduleWorkProgrammeApplicationDetail createNewScheduleWorkProgrammeApplicationForLicence(
      @NotNull Licence licence,
      LicenseeInformationForm licenseeInformationForm,
      ServiceUserDetail user
  ) {
    var scheduleWorkProgrammeApplication = createScheduleWorkProgrammeApplication(licence);
    var responsibleOrganisationUnitId = licenseeInformationForm.getResponsibleOrganisationUnitId();
    var savedScheduleWorkProgrammeApplication = scheduleWorkProgrammeApplicationRepository.save(scheduleWorkProgrammeApplication);
    var scheduleWorkProgrammeApplicationDetail = createScheduleWorkProgrammeApplicationDetail(
        savedScheduleWorkProgrammeApplication,
        licenseeInformationForm.getAllLicenseesPermissionConfirmed(),
        responsibleOrganisationUnitId,
        user
    );

    scheduleWorkProgrammeApplicationDetailRepository.save(scheduleWorkProgrammeApplicationDetail);

    createExternalContributorsTeam(scheduleWorkProgrammeApplicationDetail);

    return scheduleWorkProgrammeApplicationDetail;
  }

  private void createExternalContributorsTeam(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    var scopeRef = TeamScopeReference.from(
        applicationDetail.getScheduleWorkProgrammeApplication().getId().toString(),
        ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.name()
    );

    teamManagementService.createScopedTeam(
        TeamType.EXTERNAL_CONTRIBUTORS.getDisplayName(),
        TeamType.EXTERNAL_CONTRIBUTORS,
        scopeRef
    );
  }

  public LicenceScheduleDetail getScheduleDetailFromApplicationDetail(
      ScheduleWorkProgrammeApplicationDetail detail
  ) {
    var app = detail.getScheduleWorkProgrammeApplication();
    if (app.getSubmittedLicenceScheduleDetail() != null) {
      return app.getSubmittedLicenceScheduleDetail();
    }
    return licenceScheduleDetailService.getScheduleDetailByLicenceAndStatusOrThrow(
        detail.getLicence(), LicenceScheduleDetailStatus.ACTIVE);
  }

  public LicenceScheduleDetail getCurrentScheduleDetailFromApplicationDetail(
      ScheduleWorkProgrammeApplicationDetail detail
  ) {
    return licenceScheduleDetailService.getScheduleDetailByLicenceAndStatusOrThrow(
        detail.getLicence(), LicenceScheduleDetailStatus.ACTIVE);
  }

  private ScheduleWorkProgrammeApplication createScheduleWorkProgrammeApplication(Licence licence) {
    var licenceScheduleDetail = licenceScheduleDetailService.getScheduleDetailByLicenceAndStatusOrThrow(
        licence,
        LicenceScheduleDetailStatus.ACTIVE
    );

    var scheduleWorkProgrammeApplication = new ScheduleWorkProgrammeApplication();
    scheduleWorkProgrammeApplication.setLicenceSchedule(licenceScheduleDetail.getLicenceSchedule());
    return scheduleWorkProgrammeApplication;
  }

  private ScheduleWorkProgrammeApplicationDetail createScheduleWorkProgrammeApplicationDetail(
      ScheduleWorkProgrammeApplication scheduleWorkProgrammeApplication,
      Boolean allLicenseesPermissionConfirmed,
      Integer responsibleOrganisationUnitId,
      ServiceUserDetail user
  ) {
    var scheduleWorkProgrammeApplicationDetail = new ScheduleWorkProgrammeApplicationDetail();
    scheduleWorkProgrammeApplicationDetail.setScheduleWorkProgrammeApplication(scheduleWorkProgrammeApplication);
    scheduleWorkProgrammeApplicationDetail.setVersionNumber(1);
    scheduleWorkProgrammeApplicationDetail.setStatus(ApplicationStatus.DRAFT);
    scheduleWorkProgrammeApplicationDetail.setCreatedDatetime(Instant.now(clock));
    scheduleWorkProgrammeApplicationDetail.setCreatedByWuaId(user.wuaId());
    scheduleWorkProgrammeApplicationDetail.setAllLicenseesPermissionConfirmed(allLicenseesPermissionConfirmed);
    scheduleWorkProgrammeApplicationDetail.setResponsibleOrganisationUnitId(responsibleOrganisationUnitId);

    return scheduleWorkProgrammeApplicationDetail;
  }

  @Transactional
  public void deleteScheduleWorkProgrammeApplication(
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail
  ) {
    scheduleWorkProgrammeApplicationDetail.setStatus(ApplicationStatus.DELETED);
    scheduleWorkProgrammeApplicationDetailRepository.save(scheduleWorkProgrammeApplicationDetail);
  }

  @Transactional
  public void withdraw(
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail,
      String withdrawalReason
  ) {
    var application = scheduleWorkProgrammeApplicationDetail.getScheduleWorkProgrammeApplication();
    scheduleWorkProgrammeApplicationDetailRepository.findAllByApplicationOrderByVersionNumberDesc(application).stream()
        .filter(detail -> detail.getStatus() != ApplicationStatus.DELETED)
        .forEach(detail -> {
          detail.setStatus(ApplicationStatus.WITHDRAWN);
          scheduleWorkProgrammeApplicationDetailRepository.save(detail);
        });

    application.setWithdrawalReason(withdrawalReason);
    application.setWithdrawnDatetime(Instant.now(clock));
    scheduleWorkProgrammeApplicationRepository.save(application);
  }

  @Transactional
  public void decisionRecorded(
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail
  ) {
    scheduleWorkProgrammeApplicationDetail.setStatus(ApplicationStatus.ISSUE_DECISION);
    scheduleWorkProgrammeApplicationDetailRepository.save(scheduleWorkProgrammeApplicationDetail);
  }

  @Transactional
  public void draftDecisionCreated(ScheduleWorkProgrammeApplication application) {
    var latestDetail = scheduleWorkProgrammeApplicationDetailRepository
        .findFirstByApplicationAndStatusNotOrderByVersionNumberDesc(
            application,
            ApplicationStatus.DELETED
        )
        .orElseThrow(() -> new LmsEntityNotFoundException(
            "schedule work programme application detail",
            application.getId()
        ));

    latestDetail.setStatus(ApplicationStatus.DRAFT_DECISION);
    scheduleWorkProgrammeApplicationDetailRepository.save(latestDetail);
  }

  public ScheduleWorkProgrammeApplication getApplicationByIdOrThrow(UUID applicationId) {
    return scheduleWorkProgrammeApplicationRepository.findById(applicationId)
        .orElseThrow(() -> new LmsEntityNotFoundException("schedule work programme application detail", applicationId));
  }

  public ScheduleWorkProgrammeApplicationDetail getDetailByIdOrThrow(UUID detailId) {
    // The access rules and the argument resolver all ask for the detail named in the URL, so within a web request it
    // is loaded once and shared
    return scheduleWorkProgrammeApplicationDetailRequestCache.findById(detailId).orElseThrow(
        () -> new LmsEntityNotFoundException("schedule work programme application detail", detailId));
  }

  public ScheduleWorkProgrammeApplicationDetail getFirstByApplicationOrderByVersionNumberDesc(
      ScheduleWorkProgrammeApplication scheduleWorkProgrammeApplication
  ) {
    return scheduleWorkProgrammeApplicationDetailRepository
        .getFirstByApplicationOrderByVersionNumberDesc(scheduleWorkProgrammeApplication)
        .orElseThrow(() -> new LmsEntityNotFoundException(
            "Schedule Work Programme Application Details not found",
            scheduleWorkProgrammeApplication.getId()
        ));
  }

  public ScheduleWorkProgrammeApplicationDetail getLatestScheduleWorkProgrammeDetailByApplicationIdOrThrow(UUID applicationId) {
    var scheduleWorkProgrammeApplication = scheduleWorkProgrammeApplicationRepository.findById(applicationId)
        .orElseThrow(() -> new LmsEntityNotFoundException("schedule work programme application", applicationId));

    return scheduleWorkProgrammeApplicationDetailRepository.getFirstByApplicationOrderByVersionNumberDesc(
        scheduleWorkProgrammeApplication
        )
        .orElseThrow(() -> new LmsEntityNotFoundException("schedule work programme application detail", applicationId));
  }

  public ScheduleWorkProgrammeApplication getScheduleWorkProgrammeApplicationById(UUID scheduleWorkProgrammeApplicationId) {
    return scheduleWorkProgrammeApplicationRepository.findById(scheduleWorkProgrammeApplicationId)
        .orElseThrow(() -> new LmsEntityNotFoundException(
            "Schedule Work Programme Application not found",
            scheduleWorkProgrammeApplicationId
        ));
  }

  public List<ScheduleWorkProgrammeApplicationDetail> getAllScheduleWorkProgrammeApplicationDetailsByStatuses(
      Set<ApplicationStatus> statuses
  ) {
    return scheduleWorkProgrammeApplicationDetailRepository.findAllByStatusIn(statuses);
  }

  @Transactional
  public ScheduleWorkProgrammeApplication submitApplication(
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail,
      ServiceUserDetail user) {
    var scheduleWorkProgrammeApplication = scheduleWorkProgrammeApplicationDetail.getScheduleWorkProgrammeApplication();
    scheduleWorkProgrammeApplication.setApplicationReference(getApplicationReference(
        scheduleWorkProgrammeApplication,
        scheduleWorkProgrammeApplicationDetail
    ));

    var activeDetail = licenceScheduleDetailService.getScheduleDetailByLicenceAndStatusOrThrow(
        scheduleWorkProgrammeApplicationDetail.getLicence(),
        LicenceScheduleDetailStatus.ACTIVE);
    scheduleWorkProgrammeApplication.setSubmittedLicenceScheduleDetail(activeDetail);

    scheduleWorkProgrammeApplicationRepository.save(scheduleWorkProgrammeApplication);

    scheduleWorkProgrammeApplicationDetail.setStatus(ApplicationStatus.SUBMITTED);
    scheduleWorkProgrammeApplicationDetail.setSubmittedDatetime(Instant.now(clock));
    scheduleWorkProgrammeApplicationDetail.setSubmittedByWuaId(user.wuaId());

    scheduleWorkProgrammeApplicationDetailRepository.save(scheduleWorkProgrammeApplicationDetail);

    crossLicenceEventTrackerService.refreshApplicationCache(scheduleWorkProgrammeApplication);

    if (scheduleWorkProgrammeApplicationDetail.isApplicationUpdate()) {
      caseEventService.recordCaseEvent(
          CaseEventType.APPLICATION_UPDATE_SUBMITTED,
          scheduleWorkProgrammeApplication,
          new CaseUpdateSubmittedPayload(scheduleWorkProgrammeApplicationDetail.getVersionNumber())
      );
      applicationSubmissionEmailService.sendUpdateSubmittedEmails(scheduleWorkProgrammeApplicationDetail);
    } else {
      caseEventService.recordCaseEvent(CaseEventType.APPLICATION_SUBMITTED, scheduleWorkProgrammeApplication, null);
      applicationSubmissionEmailService.sendNewApplicationSubmittedEmails(scheduleWorkProgrammeApplicationDetail);
    }

    return scheduleWorkProgrammeApplication;
  }

  // The first submission gets a new reference. Resubmitting an update keeps it and only changes the version suffix.
  private String getApplicationReference(
      ScheduleWorkProgrammeApplication application,
      ScheduleWorkProgrammeApplicationDetail applicationDetail
  ) {
    if (application.getApplicationReference() == null) {
      return generateApplicationReference();
    }
    return ApplicationReferenceUtil.withVersionNumber(
        application.getApplicationReference(),
        applicationDetail.getVersionNumber()
    );
  }

  private String generateApplicationReference() {
    var currentYear = LocalDate.now(clock).getYear();
    var submissionsForYear = getSubmissionsForYear(currentYear);

    return String.format(APPLICATION_REFERENCE_FORMAT, currentYear, submissionsForYear + 1);
  }

  private int getSubmissionsForYear(int currentYear) {
    var startOfYear = DateUtil.getStartOfYear(clock, currentYear);
    var endOfYear = DateUtil.getEndOfYear(clock, currentYear);

    return scheduleWorkProgrammeApplicationDetailRepository.countByVersionNumberAndSubmittedDatetimeBetween(
        1,
        startOfYear,
        endOfYear
    );
  }

  public boolean userCanSubmitApplication(ScheduleWorkProgrammeApplicationDetail applicationDetail, ServiceUserDetail user) {
    return industryRoleService.userIsSubmitterForOrganisationUnit(
        applicationDetail.getResponsibleOrganisationUnitId(),
        user.wuaId()
    );
  }
}
