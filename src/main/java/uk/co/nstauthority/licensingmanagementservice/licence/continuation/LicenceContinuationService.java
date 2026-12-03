package uk.co.nstauthority.licensingmanagementservice.licence.continuation;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import uk.co.fivium.digitalnotificationlibrary.core.notification.DomainReference;
import uk.co.fivium.digitalnotificationlibrary.core.notification.MergedTemplate;
import uk.co.fivium.digitalnotificationlibrary.core.notification.email.EmailRecipient;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseUpdateSubmittedPayload;
import uk.co.nstauthority.licensingmanagementservice.document.DocumentItemType;
import uk.co.nstauthority.licensingmanagementservice.email.EmailService;
import uk.co.nstauthority.licensingmanagementservice.email.GovukNotifyTemplate;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.application.Application;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationReferenceUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationUpdateSubmittedEmailService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.application.letter.ApplicationLetterService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.licenseeinformation.LicenseeInformationForm;
import uk.co.nstauthority.licensingmanagementservice.licence.application.withdraw.ApplicationWithdrawService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.LicenceContinuationApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.crosslicenceeventtracker.CrossLicenceEventTrackerService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleStateService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.ScheduleState;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailStatus;
import uk.co.nstauthority.licensingmanagementservice.mvc.LmsAbsoluteUrlUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryTeamService;
import uk.co.nstauthority.licensingmanagementservice.teams.management.view.TeamMemberView;
import uk.co.nstauthority.licensingmanagementservice.util.DateUtil;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.ClearDownWorkAreaLogService;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaDataItemType;

@Service
public class LicenceContinuationService {

  private static final Logger LOGGER = LoggerFactory.getLogger(LicenceContinuationService.class);

  private static final String APPLICATION_REFERENCE_FORMAT = "LMS/CA/%d/%d/1";

  private final IndustryRoleService industryRoleService;
  public static final String LICENCE_CONTINUATION_APPLICATION_DETAIL = "licence continuation application detail";
  public final LicenceContinuationApplicationDetailRepository licenceContinuationApplicationDetailRepository;
  private final LicenceContinuationApplicationRepository licenceContinuationApplicationRepository;
  private final LicenceScheduleDetailService licenceScheduleDetailService;
  private final Clock clock;
  private final ApplicationLetterService applicationLetterService;
  private final ApplicationWithdrawService applicationWithdrawService;
  private final OrganisationUnitQueryService organisationUnitQueryService;
  private final EmailService emailService;
  private final IndustryTeamService industryTeamService;
  private final ClearDownWorkAreaLogService clearDownWorkAreaLogService;
  private final LicenceScheduleStateService licenceScheduleStateService;
  private final CrossLicenceEventTrackerService crossLicenceEventTrackerService;
  private final LicenceContinuationApplicationDetailRequestCache licenceContinuationApplicationDetailRequestCache;
  private final LicenceContinuationScheduleDetailRequestCache licenceContinuationScheduleDetailRequestCache;
  private final ApplicationUpdateSubmittedEmailService applicationUpdateSubmittedEmailService;
  private final CaseEventService caseEventService;

  public LicenceContinuationService(
      LicenceContinuationApplicationDetailRepository licenceContinuationApplicationDetailRepository,
      LicenceContinuationApplicationRepository licenceContinuationApplicationRepository,
      LicenceScheduleDetailService licenceScheduleDetailService,
      Clock clock,
      IndustryRoleService industryRoleService,
      ApplicationLetterService applicationLetterService,
      ApplicationWithdrawService applicationWithdrawService,
      OrganisationUnitQueryService organisationUnitQueryService,
      EmailService emailService,
      IndustryTeamService industryTeamService,
      ClearDownWorkAreaLogService clearDownWorkAreaLogService,
      LicenceScheduleStateService licenceScheduleStateService,
      CrossLicenceEventTrackerService crossLicenceEventTrackerService,
      LicenceContinuationApplicationDetailRequestCache licenceContinuationApplicationDetailRequestCache,
      LicenceContinuationScheduleDetailRequestCache licenceContinuationScheduleDetailRequestCache,
      ApplicationUpdateSubmittedEmailService applicationUpdateSubmittedEmailService,
      CaseEventService caseEventService
  ) {
    this.licenceContinuationApplicationDetailRepository = licenceContinuationApplicationDetailRepository;
    this.licenceContinuationApplicationRepository = licenceContinuationApplicationRepository;
    this.licenceScheduleDetailService = licenceScheduleDetailService;
    this.clock = clock;
    this.industryRoleService = industryRoleService;
    this.applicationLetterService = applicationLetterService;
    this.applicationWithdrawService = applicationWithdrawService;
    this.organisationUnitQueryService = organisationUnitQueryService;
    this.emailService = emailService;
    this.industryTeamService = industryTeamService;
    this.clearDownWorkAreaLogService = clearDownWorkAreaLogService;
    this.licenceScheduleStateService = licenceScheduleStateService;
    this.crossLicenceEventTrackerService = crossLicenceEventTrackerService;
    this.licenceContinuationApplicationDetailRequestCache = licenceContinuationApplicationDetailRequestCache;
    this.licenceContinuationScheduleDetailRequestCache = licenceContinuationScheduleDetailRequestCache;
    this.applicationUpdateSubmittedEmailService = applicationUpdateSubmittedEmailService;
    this.caseEventService = caseEventService;
  }

  @Transactional
  public LicenceContinuationApplicationDetail createNewLicenceContinuationApplication(
      Licence licence,
      LicenseeInformationForm licenseeInformationForm,
      ServiceUserDetail user
  ) {
    var licenceScheduleDetail = licenceScheduleDetailService.getScheduleDetailByLicenceAndStatusOrThrow(
        licence,
        LicenceScheduleDetailStatus.ACTIVE
    );

    var licenceContinuationApplication = new LicenceContinuationApplication();
    licenceContinuationApplication.setLicenceSchedule(licenceScheduleDetail.getLicenceSchedule());

    licenceContinuationApplicationRepository.save(licenceContinuationApplication);

    var licenceContinuationApplicationDetail = new LicenceContinuationApplicationDetail();
    licenceContinuationApplicationDetail.setLicenceContinuationApplication(licenceContinuationApplication);
    licenceContinuationApplicationDetail.setVersionNumber(1);
    licenceContinuationApplicationDetail.setStatus(ApplicationStatus.DRAFT);
    licenceContinuationApplicationDetail.setCreatedDatetime(Instant.now(clock));
    licenceContinuationApplicationDetail.setCreatedByWuaId(user.wuaId());
    licenceContinuationApplicationDetail.setResponsibleOrganisationUnitId(
        licenseeInformationForm.getResponsibleOrganisationUnitId());
    licenceContinuationApplicationDetail.setAllLicenseesPermissionConfirmed(
        licenseeInformationForm.getAllLicenseesPermissionConfirmed());

    licenceContinuationApplicationDetailRepository.save(licenceContinuationApplicationDetail);

    return licenceContinuationApplicationDetail;
  }

  public LicenceContinuationApplicationDetail getLatestLicenceContinuationApplicationDetailByApplicationIdOrThrow(
      UUID applicationId
  ) {
    var licenceContinuationApplication = licenceContinuationApplicationRepository.findById(applicationId)
        .orElseThrow(() -> new LmsEntityNotFoundException(LICENCE_CONTINUATION_APPLICATION_DETAIL, applicationId));

    return licenceContinuationApplicationDetailRepository.findFirstByApplicationOrderByVersionNumberDesc(
            licenceContinuationApplication
        )
        .orElseThrow(() -> new LmsEntityNotFoundException(LICENCE_CONTINUATION_APPLICATION_DETAIL, applicationId));
  }

  public LicenceContinuationApplication getApplicationByIdOrThrow(UUID applicationId) {
    return licenceContinuationApplicationRepository.findById(applicationId)
        .orElseThrow(() -> new LmsEntityNotFoundException("licence continuation application", applicationId));
  }

  public LicenceContinuationApplicationDetail getDetailByIdOrThrow(UUID detailId) {
    // The access rules and the argument resolver all ask for the detail named in the URL, so within a web request it
    // is loaded once and shared
    return licenceContinuationApplicationDetailRequestCache.findById(detailId)
        .orElseThrow(() -> new LmsEntityNotFoundException(LICENCE_CONTINUATION_APPLICATION_DETAIL, detailId));
  }

  public List<LicenceContinuationApplicationDetail> getAllContinuationApplicationDetailsByStatus(
      ApplicationStatus status
  ) {
    return licenceContinuationApplicationDetailRepository.findAllByStatus(status);
  }

  public List<LicenceContinuationApplicationDetail> getAllContinuationApplicationDetailsByStatuses(
      Set<ApplicationStatus> statuses
  ) {
    return licenceContinuationApplicationDetailRepository.findAllByStatusIn(statuses);
  }

  public LicenceScheduleDetail getScheduleDetailFromApplicationDetail(
      LicenceContinuationApplicationDetail detail
  ) {
    var app = detail.getLicenceContinuationApplication();
    if (app.getSubmittedLicenceScheduleDetail() != null) {
      return app.getSubmittedLicenceScheduleDetail();
    }
    return licenceContinuationScheduleDetailRequestCache.getActiveScheduleDetail(detail.getLicence());
  }

  public ScheduleState resolveScheduleState(LicenceContinuationApplicationDetail detail) {
    if (detail.getCurrentTerm() != null) {
      return new ScheduleState(
          detail.getCurrentTerm(),
          detail.getCurrentPhase(),
          detail.getNextTerm(),
          detail.getNextPhase()
      );
    }

    return licenceScheduleStateService.getScheduleState(getScheduleDetailFromApplicationDetail(detail));
  }

  @Transactional
  public LicenceContinuationApplication submitApplication(
      LicenceContinuationApplicationDetail licenceContinuationApplicationDetail,
      ServiceUserDetail user
  ) {
    var licenceContinuationApplication = licenceContinuationApplicationDetail.getLicenceContinuationApplication();
    licenceContinuationApplication.setApplicationReference(getApplicationReference(
        licenceContinuationApplication,
        licenceContinuationApplicationDetail
    ));

    var activeDetail = licenceScheduleDetailService.getScheduleDetailByLicenceAndStatusOrThrow(
        licenceContinuationApplicationDetail.getLicence(),
        LicenceScheduleDetailStatus.ACTIVE);
    licenceContinuationApplication.setSubmittedLicenceScheduleDetail(activeDetail);

    licenceContinuationApplicationRepository.save(licenceContinuationApplication);

    var scheduleState = licenceScheduleStateService.getScheduleState(activeDetail);

    licenceContinuationApplicationDetail.setStatus(ApplicationStatus.SUBMITTED);
    licenceContinuationApplicationDetail.setSubmittedDatetime(Instant.now(clock));
    licenceContinuationApplicationDetail.setSubmittedByWuaId(user.wuaId());
    licenceContinuationApplicationDetail.setCurrentTerm(scheduleState.currentTerm());
    licenceContinuationApplicationDetail.setCurrentPhase(scheduleState.currentPhase());
    licenceContinuationApplicationDetail.setNextTerm(scheduleState.nextTerm());
    licenceContinuationApplicationDetail.setNextPhase(scheduleState.nextPhase());

    licenceContinuationApplicationDetailRepository.save(licenceContinuationApplicationDetail);

    crossLicenceEventTrackerService.refreshApplicationCache(licenceContinuationApplication);

    if (licenceContinuationApplicationDetail.isApplicationUpdate()) {
      caseEventService.recordCaseEvent(
          CaseEventType.APPLICATION_UPDATE_SUBMITTED,
          licenceContinuationApplication,
          new CaseUpdateSubmittedPayload(licenceContinuationApplicationDetail.getVersionNumber())
      );
      applicationUpdateSubmittedEmailService.sendUpdateSubmittedEmails(licenceContinuationApplicationDetail);
    } else {
      caseEventService.recordCaseEvent(CaseEventType.APPLICATION_SUBMITTED, licenceContinuationApplication, null);
    }

    return licenceContinuationApplication;
  }

  @Transactional
  public void confirmContinuationChangeStatus(
      LicenceContinuationApplicationDetail licenceContinuationApplicationDetail
  ) {
    applicationLetterService.createDocumentInstance(
        licenceContinuationApplicationDetail.getLicenceContinuationApplication()
    );
    licenceContinuationApplicationDetail.setStatus(ApplicationStatus.ISSUE_DECISION);
    licenceContinuationApplicationDetailRepository.save(licenceContinuationApplicationDetail);
  }

  // The first submission gets a new reference. Resubmitting an update keeps it and only changes the version suffix.
  private String getApplicationReference(
      LicenceContinuationApplication application,
      LicenceContinuationApplicationDetail applicationDetail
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

    return licenceContinuationApplicationDetailRepository.countByVersionNumberAndSubmittedDatetimeBetween(
        1,
        startOfYear,
        endOfYear
    );
  }

  public boolean userCanSubmitApplication(LicenceContinuationApplicationDetail applicationDetail, ServiceUserDetail user) {
    return industryRoleService.userIsSubmitterForOrganisationUnit(
        applicationDetail.getResponsibleOrganisationUnitId(),
        user.wuaId()
    );
  }

  public void sendContinuationIssuanceEmails(
      Application application,
      LicenceContinuationApplicationDetail licenceContinuationApplicationDetail
  ) {
    var orgGroupId = getOrgGroupIdForContinuationApplication(licenceContinuationApplicationDetail);

    var submitters = industryTeamService.getSubmitterDetails(orgGroupId);

    if (submitters == null || submitters.isEmpty()) {
      return;
    }

    var documentOverviewUrl = ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class).renderOverview(
        licenceContinuationApplicationDetail.getId(),
        null,
        null,
        OverviewTab.LETTER
    ));

    MergedTemplate.MergedTemplateBuilder template = emailService.getTemplate(
        GovukNotifyTemplate.SEND_CONTINUATION_ISSUED_DOCUMENT_V1
        )
        .withMailMergeField("APPLICATION_REFERENCE", application.getApplicationReference())
        .withMailMergeField("DOCUMENT_OVERVIEW_LINK", LmsAbsoluteUrlUtil.getAbsoluteUrl(documentOverviewUrl));

    for (TeamMemberView submitter : submitters) {
      var mergedTemplate =  template.withMailMergeField("USER_NAME", submitter.getDisplayName()).merge();

      try {
        emailService.sendEmail(
            mergedTemplate,
            EmailRecipient.directEmailAddress(submitter.email()),
            DomainReference.from(application.getId().toString(), DocumentItemType.CONTINUATION_LETTER.name())
        );
      } catch (Exception e) {
        LOGGER.error("Failed to send Continuation issuance email to {} for Application ID: {}",
                     submitter.email(), application.getId(), e);
      }
    }
  }

  @Transactional
  public void withdrawContinuationChangeStatus(
      LicenceContinuationApplicationDetail licenceContinuationApplicationDetail,
      String withdrawalReason
  ) {
    var application = licenceContinuationApplicationDetail.getLicenceContinuationApplication();
    licenceContinuationApplicationDetailRepository.findAllByApplication(application).stream()
        .filter(detail -> detail.getStatus() != ApplicationStatus.DELETED)
        .forEach(detail -> {
          detail.setStatus(ApplicationStatus.WITHDRAWN);
          licenceContinuationApplicationDetailRepository.save(detail);
        });

    application.setWithdrawalReason(withdrawalReason);
    application.setWithdrawnDatetime(Instant.now(clock));
    licenceContinuationApplicationRepository.save(application);

    var orgGroupId = getOrgGroupIdForContinuationApplication(licenceContinuationApplicationDetail);

    var submitters = industryTeamService.getSubmitterDetails(orgGroupId);

    applicationWithdrawService.sendApplicationWithdrawnEmails(
        application.getWithdrawalReason(),
        submitters,
        "CONTINUATION_WITHDRAWAL",
        application
    );

  }

  @Transactional
  public void deleteLicenceContinuationApplication(LicenceContinuationApplicationDetail licenceContinuationApplicationDetail) {
    licenceContinuationApplicationDetail.setStatus(ApplicationStatus.DELETED);
    licenceContinuationApplicationDetailRepository.save(licenceContinuationApplicationDetail);
  }

  @Transactional
  public void issueContinuationLetter(Application application) {
    var continuationApplicationDetail = getLatestLicenceContinuationApplicationDetailByApplicationIdOrThrow(application.getId());

    continuationApplicationDetail.setStatus(ApplicationStatus.COMPLETE);
    licenceContinuationApplicationDetailRepository.save(continuationApplicationDetail);

    clearDownWorkAreaLogService.clearDownAllViewsFor(
        continuationApplicationDetail.getId(),
        WorkAreaDataItemType.LICENCE_CONTINUATION_APPLICATION
    );

    sendContinuationIssuanceEmails(application, continuationApplicationDetail);
  }

  private Integer getOrgGroupIdForContinuationApplication(
      LicenceContinuationApplicationDetail licenceContinuationApplicationDetail
  ) {
    var orgGroupId = organisationUnitQueryService.findOrganisationGroupIdByUnitId(
        licenceContinuationApplicationDetail.getResponsibleOrganisationUnitId()
    );

    if (orgGroupId.isPresent()) {
      return orgGroupId.get();
    } else {
      throw new LmsEntityNotFoundException(
          "organisation group",
          licenceContinuationApplicationDetail.getResponsibleOrganisationUnitId()
      );
    }
  }
}
