package uk.co.nstauthority.licensingmanagementservice.licence.continuation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static uk.co.nstauthority.licensingmanagementservice.licence.continuation.letter.ContinuationApplicationDocumentActionsControllerTest.applicationId;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.digitalnotificationlibrary.core.notification.DomainReference;
import uk.co.fivium.digitalnotificationlibrary.core.notification.MergedTemplate;
import uk.co.fivium.digitalnotificationlibrary.core.notification.email.EmailRecipient;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.ApplicationWithdrawnPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseUpdateSubmittedPayload;
import uk.co.nstauthority.licensingmanagementservice.email.EmailService;
import uk.co.nstauthority.licensingmanagementservice.email.GovukNotifyTemplate;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.Application;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationSubmissionEmailService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.letter.ApplicationLetterService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.licenseeinformation.LicenseeInformationForm;
import uk.co.nstauthority.licensingmanagementservice.licence.application.withdraw.ApplicationWithdrawService;
import uk.co.nstauthority.licensingmanagementservice.licence.crosslicenceeventtracker.CrossLicenceEventTrackerService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleStateService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.ScheduleState;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulephase.LicenceSchedulePhase;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduleterm.LicenceScheduleTerm;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryTeamService;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.management.view.TeamMemberView;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.ClearDownWorkAreaLogService;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaDataItemType;

@ExtendWith(MockitoExtension.class)
class LicenceContinuationServiceTest {

  @Mock
  private LicenceContinuationApplicationDetailRepository licenceContinuationApplicationDetailRepository;

  @Mock
  private LicenceContinuationApplicationRepository licenceContinuationApplicationRepository;

  @Mock
  private LicenceScheduleDetailService licenceScheduleDetailService;

  @Mock
  private Clock clock;

  @Mock
  private IndustryRoleService industryRoleService;

  @Mock
  private ApplicationWithdrawService applicationWithdrawService;

  @Mock
  private ApplicationLetterService applicationLetterService;

  @Mock
  private EmailService emailService;

  @Mock
  private OrganisationUnitQueryService organisationUnitQueryService;

  @Mock
  private IndustryTeamService industryTeamService;

  @Mock
  private ClearDownWorkAreaLogService clearDownWorkAreaLogService;

  @Mock
  private LicenceScheduleStateService licenceScheduleStateService;

  @Mock
  private CrossLicenceEventTrackerService crossLicenceEventTrackerService;

  @Mock
  private ApplicationSubmissionEmailService applicationSubmissionEmailService;

  @Mock
  private CaseEventService caseEventService;

  @Mock
  private LicenceContinuationApplicationDetailRequestCache licenceContinuationApplicationDetailRequestCache;

  @Mock
  private LicenceContinuationScheduleDetailRequestCache licenceContinuationScheduleDetailRequestCache;

  @Mock
  private Application application;

  @Mock
  private MergedTemplate.MergedTemplateBuilder mergedTemplateBuilder;

  @Mock
  private MergedTemplate mergedTemplateMock;

  @InjectMocks
  private LicenceContinuationService licenceContinuationService;

  @Captor
  private ArgumentCaptor<LicenceContinuationApplication> licenceContinuationApplicationCaptor;

  @Captor
  private ArgumentCaptor<LicenceContinuationApplicationDetail> licenceContinuationApplicationDetailCaptor;

  private LicenceContinuationApplicationDetail licenceContinuationApplicationDetail; // Removed @Mock here to avoid confusion

  private static final Instant FIXED_INSTANT = Instant.now();
  private static final long WUA_ID = 1L;
  private static final int ORG_UNIT_ID = 1;
  private static final Licence LICENCE = LicenceTestUtil.builder().build();
  private static final LicenceScheduleDetail LICENCE_SCHEDULE_DETAIL
      = LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(LICENCE));

  private final int orgUnitId = 100;
  private final int orgGroupId = 200;
  private ServiceUserDetail organisationUser;

  @BeforeEach
  void setUp() {
    var licenceContinuationApplication = LicenceContinuationApplicationTestUtil.createLicenceContinuationApplication(LICENCE_SCHEDULE_DETAIL);
    licenceContinuationApplicationDetail = LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withLicenceContinuationApplication(licenceContinuationApplication)
        .withStatus(ApplicationStatus.DRAFT)
        .build();

    organisationUser = ServiceUserDetailTestUtil.newBuilder()
        .withWuaId(WUA_ID)
        .build();
  }

  @Test
  void createNewLicenceContinuationApplication_withValidLicence_createsAndSavesEntities() {
    when(licenceScheduleDetailService.getScheduleDetailByLicenceAndStatusOrThrow(LICENCE, LicenceScheduleDetailStatus.ACTIVE))
        .thenReturn(LICENCE_SCHEDULE_DETAIL);

    var licenseeInformationForm = new LicenseeInformationForm();
    licenseeInformationForm.setResponsibleOrganisationUnitId(1);
    licenseeInformationForm.setAllLicenseesPermissionConfirmed(true);

    var result = licenceContinuationService.createNewLicenceContinuationApplication(
        LICENCE, licenseeInformationForm, organisationUser);

    verify(licenceContinuationApplicationRepository).save(licenceContinuationApplicationCaptor.capture());
    var savedApplication = licenceContinuationApplicationCaptor.getValue();

    verify(licenceContinuationApplicationDetailRepository).save(licenceContinuationApplicationDetailCaptor.capture());
    var savedDetail = licenceContinuationApplicationDetailCaptor.getValue();

    assertThat(savedApplication.getLicenceSchedule()).isEqualTo(LICENCE_SCHEDULE_DETAIL.getLicenceSchedule());

    assertThat(savedDetail.getLicenceContinuationApplication()).isEqualTo(savedApplication);
    assertThat(savedDetail.getVersionNumber()).isEqualTo(1);
    assertThat(savedDetail.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
    assertThat(savedDetail.getResponsibleOrganisationUnitId()).isEqualTo(1);
    assertThat(savedDetail.getAllLicenseesPermissionConfirmed()).isTrue();
    assertThat(savedDetail.getCreatedByWuaId()).isEqualTo(WUA_ID);

    assertThat(result).isEqualTo(savedDetail);
  }

  @Test
  void getScheduleDetailFromApplicationDetail_whenDraft_returnsActiveDetail() {
    when(licenceContinuationScheduleDetailRequestCache.getActiveScheduleDetail(LICENCE)).thenReturn(LICENCE_SCHEDULE_DETAIL);

    var detail = LicenceContinuationApplicationTestUtil.createLicenceContinuationApplicationDetail(LICENCE_SCHEDULE_DETAIL);

    var result = licenceContinuationService.getScheduleDetailFromApplicationDetail(detail);

    assertThat(result).isEqualTo(LICENCE_SCHEDULE_DETAIL);
  }

  @Test
  void getScheduleDetailFromApplicationDetail_whenSubmitted_returnsFrozenDetail() {
    var frozenDetail = LicenceScheduleTestUtil.createLicenceScheduleDetail(LICENCE_SCHEDULE_DETAIL.getLicenceSchedule());
    var app = LicenceContinuationApplicationTestUtil.createLicenceContinuationApplication(LICENCE_SCHEDULE_DETAIL);
    app.setSubmittedLicenceScheduleDetail(frozenDetail);
    var detail = LicenceContinuationApplicationTestUtil.builder()
        .withLicenceContinuationApplication(app)
        .build();

    var result = licenceContinuationService.getScheduleDetailFromApplicationDetail(detail);

    assertThat(result).isEqualTo(frozenDetail);
    verifyNoInteractions(licenceContinuationScheduleDetailRequestCache);
  }

  @Test
  void resolveScheduleState_whenCurrentTermMaterialised_returnsStateFromDetailWithoutDeriving() {
    var currentTerm = mock(LicenceScheduleTerm.class);
    var currentPhase = mock(LicenceSchedulePhase.class);
    var nextTerm = mock(LicenceScheduleTerm.class);
    var nextPhase = mock(LicenceSchedulePhase.class);

    var detail = LicenceContinuationApplicationTestUtil.createLicenceContinuationApplicationDetail(LICENCE_SCHEDULE_DETAIL);
    detail.setCurrentTerm(currentTerm);
    detail.setCurrentPhase(currentPhase);
    detail.setNextTerm(nextTerm);
    detail.setNextPhase(nextPhase);

    var result = licenceContinuationService.resolveScheduleState(detail);

    assertThat(result).isEqualTo(new ScheduleState(currentTerm, currentPhase, nextTerm, nextPhase));
    verifyNoInteractions(licenceScheduleStateService, licenceScheduleDetailService);
  }

  @Test
  void resolveScheduleState_whenCurrentTermMaterialisedButNoNextTerm_stillReturnsMaterialisedState() {
    var currentTerm = mock(LicenceScheduleTerm.class);
    var currentPhase = mock(LicenceSchedulePhase.class);

    var detail = LicenceContinuationApplicationTestUtil.createLicenceContinuationApplicationDetail(LICENCE_SCHEDULE_DETAIL);
    detail.setCurrentTerm(currentTerm);
    detail.setCurrentPhase(currentPhase);

    var result = licenceContinuationService.resolveScheduleState(detail);

    assertThat(result).isEqualTo(new ScheduleState(currentTerm, currentPhase, null, null));
    verifyNoInteractions(licenceScheduleStateService, licenceScheduleDetailService);
  }

  @Test
  void resolveScheduleState_whenNoCurrentTerm_derivesStateFromActiveSchedule() {
    var detail = LicenceContinuationApplicationTestUtil.createLicenceContinuationApplicationDetail(LICENCE_SCHEDULE_DETAIL);

    var derivedState = new ScheduleState(mock(LicenceScheduleTerm.class), null, null, null);
    when(licenceContinuationScheduleDetailRequestCache.getActiveScheduleDetail(LICENCE)).thenReturn(LICENCE_SCHEDULE_DETAIL);
    when(licenceScheduleStateService.getScheduleState(LICENCE_SCHEDULE_DETAIL)).thenReturn(derivedState);

    var result = licenceContinuationService.resolveScheduleState(detail);

    assertThat(result).isEqualTo(derivedState);
  }

  @Test
  void getAllContinuationApplicationDetailsByStatus() {
    licenceContinuationService.getAllContinuationApplicationDetailsByStatus(
        ApplicationStatus.DRAFT);

    verify(licenceContinuationApplicationDetailRepository).findAllByStatus(ApplicationStatus.DRAFT);
  }

  @Test
  void getAllContinuationApplicationDetailsByStatuses() {
    var statusSet = Set.of(
        ApplicationStatus.DRAFT,
        ApplicationStatus.SUBMITTED
    );

    licenceContinuationService.getAllContinuationApplicationDetailsByStatuses(statusSet);

    verify(licenceContinuationApplicationDetailRepository).findAllByStatusIn(statusSet);
  }

  @Test
  void submitApplication_withValidDetail_setsReferenceStatusSubmitted() {
    when(clock.instant()).thenReturn(FIXED_INSTANT);
    when(clock.getZone()).thenReturn(ZoneId.systemDefault());

    int existingSubmissions = 5;
    when(licenceContinuationApplicationDetailRepository.countByVersionNumberAndSubmittedDatetimeBetween(
        eq(1),
        any(),
        any()
    )).thenReturn(existingSubmissions);

    when(licenceScheduleDetailService.getScheduleDetailByLicenceAndStatusOrThrow(LICENCE, LicenceScheduleDetailStatus.ACTIVE))
        .thenReturn(LICENCE_SCHEDULE_DETAIL);

    var currentTerm = mock(LicenceScheduleTerm.class);
    var currentPhase = mock(LicenceSchedulePhase.class);
    var nextTerm = mock(LicenceScheduleTerm.class);
    var nextPhase = mock(LicenceSchedulePhase.class);
    when(licenceScheduleStateService.getScheduleState(LICENCE_SCHEDULE_DETAIL))
        .thenReturn(new ScheduleState(currentTerm, currentPhase, nextTerm, nextPhase));

    var currentYear = LocalDate.now(clock).getYear();

    LicenceContinuationApplication result = licenceContinuationService.submitApplication(licenceContinuationApplicationDetail, organisationUser);

    verify(licenceContinuationApplicationRepository).save(licenceContinuationApplicationCaptor.capture());
    verify(licenceContinuationApplicationDetailRepository).save(licenceContinuationApplicationDetailCaptor.capture());

    LicenceContinuationApplication savedApp = licenceContinuationApplicationCaptor.getValue();
    LicenceContinuationApplicationDetail savedDetail = licenceContinuationApplicationDetailCaptor.getValue();

    assertThat(savedApp).isEqualTo(result);
    assertThat(savedApp.getApplicationReference()).isEqualTo(String.format("LMS/CA/%d/%d/1", currentYear, existingSubmissions + 1));
    assertThat(savedApp.getSubmittedLicenceScheduleDetail()).isEqualTo(LICENCE_SCHEDULE_DETAIL);

    assertThat(savedDetail.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
    assertThat(savedDetail.getSubmittedDatetime()).isEqualTo(FIXED_INSTANT);
    assertThat(savedDetail.getSubmittedByWuaId()).isEqualTo(WUA_ID);
    assertThat(savedDetail.getCurrentTerm()).isEqualTo(currentTerm);
    assertThat(savedDetail.getCurrentPhase()).isEqualTo(currentPhase);
    assertThat(savedDetail.getNextTerm()).isEqualTo(nextTerm);
    assertThat(savedDetail.getNextPhase()).isEqualTo(nextPhase);

    verify(crossLicenceEventTrackerService).refreshApplicationCache(savedApp);
    verify(caseEventService).recordCaseEvent(CaseEventType.APPLICATION_SUBMITTED, savedApp, null);
  }

  @Test
  void submitApplication_whenApplicationAlreadyHasReference_keepsReferenceAndUpdatesVersionSuffix() {
    when(clock.instant()).thenReturn(FIXED_INSTANT);
    when(licenceScheduleDetailService.getScheduleDetailByLicenceAndStatusOrThrow(LICENCE, LicenceScheduleDetailStatus.ACTIVE))
        .thenReturn(LICENCE_SCHEDULE_DETAIL);
    when(licenceScheduleStateService.getScheduleState(LICENCE_SCHEDULE_DETAIL))
        .thenReturn(new ScheduleState(null, null, null, null));
    licenceContinuationApplicationDetail.getLicenceContinuationApplication().setApplicationReference("LMS/CA/2024/5/2");
    licenceContinuationApplicationDetail.setVersionNumber(3);

    var result = licenceContinuationService.submitApplication(licenceContinuationApplicationDetail, organisationUser);

    assertThat(result.getApplicationReference()).isEqualTo("LMS/CA/2024/5/3");
    verify(licenceContinuationApplicationDetailRepository, never())
        .countByVersionNumberAndSubmittedDatetimeBetween(anyInt(), any(), any());
  }

  @Test
  void submitApplication_whenUpdateDraft_sendsUpdateSubmittedEmails() {
    when(clock.instant()).thenReturn(FIXED_INSTANT);
    when(licenceScheduleDetailService.getScheduleDetailByLicenceAndStatusOrThrow(LICENCE, LicenceScheduleDetailStatus.ACTIVE))
        .thenReturn(LICENCE_SCHEDULE_DETAIL);
    when(licenceScheduleStateService.getScheduleState(LICENCE_SCHEDULE_DETAIL))
        .thenReturn(new ScheduleState(null, null, null, null));
    licenceContinuationApplicationDetail.getLicenceContinuationApplication().setApplicationReference("LMS/CA/2024/5/1");
    licenceContinuationApplicationDetail.setVersionNumber(2);
    licenceContinuationApplicationDetail.setUpdateDeadlineDate(LocalDate.of(2024, Month.APRIL, 1));
    licenceContinuationApplicationDetail.setVersionNumber(2);

    licenceContinuationService.submitApplication(licenceContinuationApplicationDetail, organisationUser);

    verify(applicationSubmissionEmailService).sendUpdateSubmittedEmails(licenceContinuationApplicationDetail);
    verify(caseEventService).recordCaseEvent(
        CaseEventType.APPLICATION_UPDATE_SUBMITTED,
        licenceContinuationApplicationDetail.getLicenceContinuationApplication(),
        new CaseUpdateSubmittedPayload(2)
    );
    verify(caseEventService, never()).recordCaseEvent(eq(CaseEventType.APPLICATION_SUBMITTED), any(), any());
    verify(applicationSubmissionEmailService, never()).sendNewApplicationSubmittedEmails(any());
  }

  @Test
  void submitApplication_whenNotUpdateDraft_sendsNewApplicationSubmittedEmails() {
    when(clock.instant()).thenReturn(FIXED_INSTANT);
    when(licenceScheduleDetailService.getScheduleDetailByLicenceAndStatusOrThrow(LICENCE, LicenceScheduleDetailStatus.ACTIVE))
        .thenReturn(LICENCE_SCHEDULE_DETAIL);
    when(licenceScheduleStateService.getScheduleState(LICENCE_SCHEDULE_DETAIL))
        .thenReturn(new ScheduleState(null, null, null, null));
    licenceContinuationApplicationDetail.getLicenceContinuationApplication().setApplicationReference("LMS/CA/2024/5/1");

    licenceContinuationService.submitApplication(licenceContinuationApplicationDetail, organisationUser);

    verify(applicationSubmissionEmailService).sendNewApplicationSubmittedEmails(licenceContinuationApplicationDetail);
    verify(applicationSubmissionEmailService, never()).sendUpdateSubmittedEmails(any());
  }

  @Test
  void userCanSubmitApplication_returnsTrue_whenUserHasSubmitterRoleForOrg() {
    licenceContinuationApplicationDetail.setResponsibleOrganisationUnitId(ORG_UNIT_ID);

    when(industryRoleService.userIsSubmitterForOrganisationUnit(ORG_UNIT_ID, WUA_ID)).thenReturn(true);

    boolean result = licenceContinuationService.userCanSubmitApplication(licenceContinuationApplicationDetail, organisationUser);

    assertThat(result).isTrue();
    verify(industryRoleService).userIsSubmitterForOrganisationUnit(ORG_UNIT_ID, WUA_ID);
  }

  @Test
  void userCanSubmitApplication_returnsFalse_whenUserDoesNotHaveSubmitterRoleForOrg() {
    licenceContinuationApplicationDetail.setResponsibleOrganisationUnitId(ORG_UNIT_ID);

    when(industryRoleService.userIsSubmitterForOrganisationUnit(ORG_UNIT_ID, WUA_ID)).thenReturn(false);

    boolean result = licenceContinuationService.userCanSubmitApplication(licenceContinuationApplicationDetail, organisationUser);

    assertThat(result).isFalse();
    verify(industryRoleService).userIsSubmitterForOrganisationUnit(ORG_UNIT_ID, WUA_ID);
  }

  @Test
  void confirmContinuationChangeStatus(){
    licenceContinuationService.confirmContinuationChangeStatus(licenceContinuationApplicationDetail);
    verify(applicationLetterService).createDocumentInstance(licenceContinuationApplicationDetail.getLicenceContinuationApplication());
    assertThat(licenceContinuationApplicationDetail.getStatus()).isEqualTo(ApplicationStatus.ISSUE_DECISION);
    verify(caseEventService).recordCaseEvent(
        CaseEventType.CONTINUATION_CONFIRMED,
        licenceContinuationApplicationDetail.getLicenceContinuationApplication(),
        null
    );
  }

  @Test
  void issueContinuationLetterChangeStatus(){
    licenceContinuationApplicationDetail.setStatus(ApplicationStatus.COMPLETE);
    licenceContinuationService.licenceContinuationApplicationDetailRepository.save(licenceContinuationApplicationDetail);
    assertThat(licenceContinuationApplicationDetail.getStatus()).isEqualTo(ApplicationStatus.COMPLETE);
  }

  @Test
  void deleteLicenceContinuationApplication_setsStatusToDeletedAndSaves() {
    licenceContinuationApplicationDetail.setStatus(ApplicationStatus.DRAFT);

    licenceContinuationService.deleteLicenceContinuationApplication(licenceContinuationApplicationDetail);

    verify(licenceContinuationApplicationDetailRepository).save(licenceContinuationApplicationDetailCaptor.capture());
    var savedDetail = licenceContinuationApplicationDetailCaptor.getValue();
    assertThat(savedDetail.getStatus()).isEqualTo(ApplicationStatus.DELETED);
  }

  @Test
  void withdrawContinuationChangeStatus(){
    String reason = "User requested withdrawal";
    when(clock.instant()).thenReturn(FIXED_INSTANT);

    licenceContinuationApplicationDetail.setResponsibleOrganisationUnitId(orgUnitId);
    when(organisationUnitQueryService.findOrganisationGroupIdByUnitId(orgUnitId)).thenReturn(Optional.of(orgGroupId));

    List<TeamMemberView> teamMemberViews = List.of();
    when(industryTeamService.getSubmitterDetails(orgGroupId)).thenReturn(teamMemberViews);

    var continuationApplication = licenceContinuationApplicationDetail.getLicenceContinuationApplication();
    var updateDraft = new LicenceContinuationApplicationDetail(UUID.randomUUID());
    updateDraft.setStatus(ApplicationStatus.DRAFT);
    var deletedDraft = new LicenceContinuationApplicationDetail(UUID.randomUUID());
    deletedDraft.setStatus(ApplicationStatus.DELETED);
    when(licenceContinuationApplicationDetailRepository.findAllByApplication(continuationApplication))
        .thenReturn(List.of(licenceContinuationApplicationDetail, updateDraft, deletedDraft));

    licenceContinuationService.withdrawContinuationChangeStatus(licenceContinuationApplicationDetail, reason);

    verify(licenceContinuationApplicationDetailRepository).save(licenceContinuationApplicationDetail);
    assertThat(licenceContinuationApplicationDetail.getStatus()).isEqualTo(ApplicationStatus.WITHDRAWN);
    assertThat(updateDraft.getStatus()).isEqualTo(ApplicationStatus.WITHDRAWN);
    verify(licenceContinuationApplicationDetailRepository).save(updateDraft);
    assertThat(deletedDraft.getStatus()).isEqualTo(ApplicationStatus.DELETED);
    verify(licenceContinuationApplicationDetailRepository, never()).save(deletedDraft);

    verify(licenceContinuationApplicationRepository).save(continuationApplication);
    assertThat(continuationApplication.getWithdrawalReason()).isEqualTo(reason);
    assertThat(continuationApplication.getWithdrawnDatetime()).isEqualTo(FIXED_INSTANT);

    verify(caseEventService).recordCaseEvent(
        CaseEventType.APPLICATION_WITHDRAWN,
        continuationApplication,
        new ApplicationWithdrawnPayload(reason)
    );

    verify(applicationWithdrawService).sendApplicationWithdrawnEmails(
        reason,
        teamMemberViews,
        "CONTINUATION_WITHDRAWAL",
        licenceContinuationApplicationDetail.getLicenceContinuationApplication()
    );
  }

  @Test
  void sendContinuationIssuanceEmails_whenValidSubmittersExist() {
    setupEmailTemplateMocks(GovukNotifyTemplate.SEND_CONTINUATION_ISSUED_DOCUMENT_V1);
    when(application.getId()).thenReturn(applicationId);
    when(application.getApplicationReference()).thenReturn("CON/2026/1");

    licenceContinuationApplicationDetail.setResponsibleOrganisationUnitId(orgUnitId);
    when(organisationUnitQueryService.findOrganisationGroupIdByUnitId(orgUnitId)).thenReturn(Optional.of(orgGroupId));

    var submitter1 = new TeamMemberView(1L, "Mr", "test", "test", "test1@test.com", "123", UUID.randomUUID(), List.of(Role.APPLICATION_SUBMITTER), false);
    var submitter2 = new TeamMemberView(2L, "Ms", "test", "test", "test2@test.com", "456", UUID.randomUUID(), List.of(Role.APPLICATION_SUBMITTER), false);

    when(industryTeamService.getSubmitterDetails(orgGroupId)).thenReturn(List.of(submitter1, submitter2));

    licenceContinuationService.sendContinuationIssuanceEmails(
        application,
        licenceContinuationApplicationDetail
    );

    verify(mergedTemplateBuilder).withMailMergeField("APPLICATION_REFERENCE", "CON/2026/1");
    verify(emailService, times(2)).sendEmail(
        eq(mergedTemplateMock),
        any(EmailRecipient.class),
        any(DomainReference.class)
    );
  }

  @Test
  void sendContinuationIssuanceEmails_whenOrgGroupNotFound_throwsException() {
    licenceContinuationApplicationDetail.setResponsibleOrganisationUnitId(orgUnitId);
    when(organisationUnitQueryService.findOrganisationGroupIdByUnitId(orgUnitId)).thenReturn(Optional.empty());

    assertThrows(
        LmsEntityNotFoundException.class,
        () -> licenceContinuationService.sendContinuationIssuanceEmails(application, licenceContinuationApplicationDetail)
    );

    verifyNoInteractions(emailService);
  }

  private void setupEmailTemplateMocks(GovukNotifyTemplate template) {
    when(emailService.getTemplate(template)).thenReturn(mergedTemplateBuilder);
    when(mergedTemplateBuilder.withMailMergeField(anyString(), anyString())).thenReturn(mergedTemplateBuilder);
    when(mergedTemplateBuilder.merge()).thenReturn(mergedTemplateMock);
  }

  @Test
  void issueContinuationLetter_updatesStatusSavesRecordsCaseEventAndSendsEmails() {
    UUID appId = UUID.randomUUID();
    when(application.getId()).thenReturn(appId);

    var licenceContinuationApp = licenceContinuationApplicationDetail.getLicenceContinuationApplication();

    when(licenceContinuationApplicationRepository.findById(appId))
        .thenReturn(Optional.of(licenceContinuationApp));

    when(licenceContinuationApplicationDetailRepository.findFirstByApplicationOrderByVersionNumberDesc(licenceContinuationApp))
        .thenReturn(Optional.of(licenceContinuationApplicationDetail));

    licenceContinuationApplicationDetail.setResponsibleOrganisationUnitId(orgUnitId);
    when(organisationUnitQueryService.findOrganisationGroupIdByUnitId(orgUnitId))
        .thenReturn(Optional.of(orgGroupId));
    when(industryTeamService.getSubmitterDetails(orgGroupId)).thenReturn(List.of());

    licenceContinuationService.issueContinuationLetter(application);

    assertThat(licenceContinuationApplicationDetail.getStatus()).isEqualTo(ApplicationStatus.COMPLETE);
    verify(licenceContinuationApplicationDetailRepository).save(licenceContinuationApplicationDetail);
    verify(clearDownWorkAreaLogService).clearDownAllViewsFor(
        licenceContinuationApplicationDetail.getId(),
        WorkAreaDataItemType.LICENCE_CONTINUATION_APPLICATION
    );
    verify(caseEventService).recordCaseEvent(CaseEventType.CONTINUATION_ISSUED, application, null);
    verify(organisationUnitQueryService).findOrganisationGroupIdByUnitId(orgUnitId);
    verify(industryTeamService).getSubmitterDetails(orgGroupId);
  }

  @Test
  void issueContinuationLetter_throwsException_whenApplicationNotFound() {
    UUID appId = UUID.randomUUID();
    when(application.getId()).thenReturn(appId);
    when(licenceContinuationApplicationRepository.findById(appId)).thenReturn(Optional.empty());

    assertThrows(LmsEntityNotFoundException.class, () -> licenceContinuationService.issueContinuationLetter(application));

    verify(licenceContinuationApplicationDetailRepository, times(0)).save(any());
  }

  @Test
  void issueContinuationLetter_throwsException_whenApplicationDetailNotFound() {
    UUID appId = UUID.randomUUID();
    when(application.getId()).thenReturn(appId);

    var licenceContinuationApp = licenceContinuationApplicationDetail.getLicenceContinuationApplication();

    when(licenceContinuationApplicationRepository.findById(appId))
        .thenReturn(Optional.of(licenceContinuationApp));

    when(licenceContinuationApplicationDetailRepository.findFirstByApplicationOrderByVersionNumberDesc(licenceContinuationApp))
        .thenReturn(Optional.empty());

    assertThrows(LmsEntityNotFoundException.class, () -> licenceContinuationService.issueContinuationLetter(application));

    verify(licenceContinuationApplicationDetailRepository, times(0)).save(any());
  }

  @Test
  void getDetailByIdOrThrow_whenDetailFound_thenReturnsIt() {
    var detail = new LicenceContinuationApplicationDetail(UUID.randomUUID());
    when(licenceContinuationApplicationDetailRequestCache.findById(detail.getId())).thenReturn(Optional.of(detail));

    var result = licenceContinuationService.getDetailByIdOrThrow(detail.getId());

    assertThat(result).isEqualTo(detail);
  }

  @Test
  void getDetailByIdOrThrow_whenDetailNotFound_thenThrows() {
    var detailId = UUID.randomUUID();
    when(licenceContinuationApplicationDetailRequestCache.findById(detailId)).thenReturn(Optional.empty());

    assertThrows(LmsEntityNotFoundException.class, () -> licenceContinuationService.getDetailByIdOrThrow(detailId));
  }
}
