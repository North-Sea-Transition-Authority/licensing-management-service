package uk.co.nstauthority.licensingmanagementservice.licence.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import uk.co.fivium.digitalnotificationlibrary.core.notification.DomainReference;
import uk.co.fivium.digitalnotificationlibrary.core.notification.MailMergeField;
import uk.co.fivium.digitalnotificationlibrary.core.notification.MergedTemplate;
import uk.co.fivium.digitalnotificationlibrary.core.notification.Template;
import uk.co.fivium.digitalnotificationlibrary.core.notification.TemplateType;
import uk.co.nstauthority.licensingmanagementservice.email.EmailService;
import uk.co.nstauthority.licensingmanagementservice.email.GovukNotifyTemplate;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.EnergyPortalUserJson;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.EnergyPortalUserService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.WebUserAccountId;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.LicenceContinuationApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.mvc.LmsAbsoluteUrlUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRoleTestUtil;

@ExtendWith(MockitoExtension.class)
class ApplicationSubmissionEmailServiceTest {

  private static final String NEW_APPLICATION_TEMPLATE_ID = "0d07824b-5b09-4ab9-9999-bbdee063d46a";
  private static final String UPDATE_SUBMITTED_TEMPLATE_ID = "079d1ea5-2c3e-4cc7-86b3-42c8843bb1d4";
  private static final String FIR_RESPONDED_TEMPLATE_ID = "fir-responded-template-id";
  private static final long CASE_MANAGER_WUA_ID = 100L;
  private static final long OTHER_CASE_MANAGER_WUA_ID = 200L;
  private static final long STEWARD_WUA_ID = 300L;
  private static final EnergyPortalUserJson CASE_MANAGER = new EnergyPortalUserJson(
      CASE_MANAGER_WUA_ID, null, "Jane", "Doe", "jane.doe@test.com", null, true, null, false);
  private static final EnergyPortalUserJson OTHER_CASE_MANAGER = new EnergyPortalUserJson(
      OTHER_CASE_MANAGER_WUA_ID, null, "John", "Smith", "john.smith@test.com", null, true, null, false);
  private static final EnergyPortalUserJson STEWARD = new EnergyPortalUserJson(
      STEWARD_WUA_ID, null, "Sam", "Steward", "sam.steward@test.com", null, true, null, false);

  @Mock
  private EmailService emailService;

  @Mock
  private TeamQueryService teamQueryService;

  @Mock
  private EnergyPortalUserService energyPortalUserService;

  @InjectMocks
  private ApplicationSubmissionEmailService service;

  @Captor
  private ArgumentCaptor<MergedTemplate> mergedTemplateCaptor;

  @Captor
  private ArgumentCaptor<DomainReference> domainReferenceCaptor;

  @BeforeEach
  void setUp() {
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
  }

  @AfterEach
  void tearDown() {
    RequestContextHolder.resetRequestAttributes();
  }

  @Test
  void sendNewApplicationSubmittedEmails_forScheduleApplication_sendsNewApplicationEmailToCaseManager() {
    var detail = scheduleDetail(LicenceType.SEAWARD_PRODUCTION);
    givenTemplate(GovukNotifyTemplate.NEW_APPLICATION_SUBMITTED_V1, NEW_APPLICATION_TEMPLATE_ID);
    givenRecipients(
        List.of(CASE_MANAGER_WUA_ID),
        ApplicationSubmissionEmailService.NEW_APPLICATION_LOOKUP_PURPOSE,
        List.of(CASE_MANAGER)
    );

    service.sendNewApplicationSubmittedEmails(detail);

    verify(emailService).sendEmail(
        mergedTemplateCaptor.capture(),
        argThat(recipient -> "jane.doe@test.com".equals(recipient.getEmailAddress())),
        domainReferenceCaptor.capture()
    );
    var expectedUrl = ReverseRouter.route(
        on(ScheduleWorkProgrammeApplicationOverviewController.class).renderOverview(detail.getId(), null, null, null, null));
    var email = mergedTemplateCaptor.getValue();
    assertThat(email.getTemplate().notifyTemplateId()).isEqualTo(NEW_APPLICATION_TEMPLATE_ID);
    assertThat(email.getMailMergeFields())
        .extracting(MailMergeField::name, MailMergeField::value)
        .containsExactlyInAnyOrder(
            tuple("APPLICATION_TYPE", ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getDisplayName().toLowerCase()),
            tuple("APPLICATION_REFERENCE", "LMS/EAA/2024/5/1"),
            tuple("LICENCE_REFERENCE", "P1234"),
            tuple("APPLICATION_LINK", LmsAbsoluteUrlUtil.getAbsoluteUrl(expectedUrl)),
            tuple("USER_NAME", "Jane Doe")
        );
    assertThat(domainReferenceCaptor.getValue())
        .extracting(DomainReference::getDomainId, DomainReference::getDomainType)
        .containsExactly(
            detail.getScheduleWorkProgrammeApplication().getId().toString(),
            ApplicationEmailDomainReference.DOMAIN_TYPE
        );
  }

  @Test
  void sendNewApplicationSubmittedEmails_forContinuationApplication_linksToContinuationOverview() {
    var detail = continuationDetail();
    givenTemplate(GovukNotifyTemplate.NEW_APPLICATION_SUBMITTED_V1, NEW_APPLICATION_TEMPLATE_ID);
    givenRecipients(
        List.of(CASE_MANAGER_WUA_ID),
        ApplicationSubmissionEmailService.NEW_APPLICATION_LOOKUP_PURPOSE,
        List.of(CASE_MANAGER)
    );

    service.sendNewApplicationSubmittedEmails(detail);

    verify(emailService).sendEmail(mergedTemplateCaptor.capture(), any(), domainReferenceCaptor.capture());
    var expectedUrl = ReverseRouter.route(
        on(LicenceContinuationApplicationOverviewController.class).renderOverview(detail.getId(), null, null, null, null));
    assertThat(mergedTemplateCaptor.getValue().getMailMergeFields())
        .extracting(MailMergeField::name, MailMergeField::value)
        .containsExactlyInAnyOrder(
            tuple("APPLICATION_TYPE", ApplicationType.CONTINUATION_APPLICATION.getDisplayName().toLowerCase()),
            tuple("APPLICATION_REFERENCE", "LMS/CA/2024/5/1"),
            tuple("LICENCE_REFERENCE", "P1234"),
            tuple("APPLICATION_LINK", LmsAbsoluteUrlUtil.getAbsoluteUrl(expectedUrl)),
            tuple("USER_NAME", "Jane Doe")
        );
    assertThat(domainReferenceCaptor.getValue())
        .extracting(DomainReference::getDomainId, DomainReference::getDomainType)
        .containsExactly(
            detail.getLicenceContinuationApplication().getId().toString(),
            ApplicationEmailDomainReference.DOMAIN_TYPE
        );
  }

  @Test
  void sendNewApplicationSubmittedEmails_whenStewardAssigned_doesNotEmailSteward() {
    var detail = scheduleDetail(LicenceType.SEAWARD_PRODUCTION);
    detail.getScheduleWorkProgrammeApplication().setStewardWuaId(STEWARD_WUA_ID);
    givenTemplate(GovukNotifyTemplate.NEW_APPLICATION_SUBMITTED_V1, NEW_APPLICATION_TEMPLATE_ID);
    givenRecipients(
        List.of(CASE_MANAGER_WUA_ID),
        ApplicationSubmissionEmailService.NEW_APPLICATION_LOOKUP_PURPOSE,
        List.of(CASE_MANAGER)
    );

    service.sendNewApplicationSubmittedEmails(detail);

    verify(emailService).sendEmail(
        any(MergedTemplate.class),
        argThat(recipient -> "jane.doe@test.com".equals(recipient.getEmailAddress())),
        any(DomainReference.class)
    );
  }

  @Test
  void sendUpdateSubmittedEmails_whenStewardAssigned_sendsUpdateEmailToCaseManagerAndSteward() {
    var detail = scheduleDetail(LicenceType.SEAWARD_PRODUCTION);
    detail.getScheduleWorkProgrammeApplication().setStewardWuaId(STEWARD_WUA_ID);
    givenTemplate(GovukNotifyTemplate.APPLICATION_UPDATE_SUBMITTED_V1, UPDATE_SUBMITTED_TEMPLATE_ID);
    givenRecipients(
        List.of(CASE_MANAGER_WUA_ID, STEWARD_WUA_ID),
        ApplicationSubmissionEmailService.UPDATE_LOOKUP_PURPOSE,
        List.of(CASE_MANAGER, STEWARD)
    );

    service.sendUpdateSubmittedEmails(detail);

    verify(emailService).sendEmail(
        any(MergedTemplate.class),
        argThat(recipient -> "jane.doe@test.com".equals(recipient.getEmailAddress())),
        any(DomainReference.class)
    );
    verify(emailService).sendEmail(
        mergedTemplateCaptor.capture(),
        argThat(recipient -> "sam.steward@test.com".equals(recipient.getEmailAddress())),
        any(DomainReference.class)
    );
    var email = mergedTemplateCaptor.getValue();
    assertThat(email.getTemplate().notifyTemplateId()).isEqualTo(UPDATE_SUBMITTED_TEMPLATE_ID);
    assertThat(email.getMailMergeFields())
        .extracting(MailMergeField::name, MailMergeField::value)
        .contains(tuple("USER_NAME", "Sam Steward"));
  }

  @Test
  void sendUpdateSubmittedEmails_forContinuationApplication_sendsUpdateEmailToCaseManager() {
    var detail = continuationDetail();
    givenTemplate(GovukNotifyTemplate.APPLICATION_UPDATE_SUBMITTED_V1, UPDATE_SUBMITTED_TEMPLATE_ID);
    givenRecipients(
        List.of(CASE_MANAGER_WUA_ID),
        ApplicationSubmissionEmailService.UPDATE_LOOKUP_PURPOSE,
        List.of(CASE_MANAGER)
    );

    service.sendUpdateSubmittedEmails(detail);

    verify(emailService).sendEmail(
        mergedTemplateCaptor.capture(),
        argThat(recipient -> "jane.doe@test.com".equals(recipient.getEmailAddress())),
        any(DomainReference.class)
    );
    assertThat(mergedTemplateCaptor.getValue().getTemplate().notifyTemplateId())
        .isEqualTo(UPDATE_SUBMITTED_TEMPLATE_ID);
  }


  @Test
  void sendFurtherInformationRespondedEmails_forContinuationApplication_sendsSameFieldsAsUpdateEmailLinkingToFirTab() {
    var detail = continuationDetail();
    givenTemplate(GovukNotifyTemplate.APPLICATION_FIR_RESPONDED_V1, FIR_RESPONDED_TEMPLATE_ID);
    givenRecipients(
        List.of(CASE_MANAGER_WUA_ID),
        ApplicationSubmissionEmailService.FIR_RESPONDED_LOOKUP_PURPOSE,
        List.of(CASE_MANAGER)
    );

    service.sendFurtherInformationRespondedEmails(detail);

    verify(emailService).sendEmail(mergedTemplateCaptor.capture(), any(), domainReferenceCaptor.capture());
    var expectedUrl = ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class)
        .renderOverview(detail.getId(), null, null, OverviewTab.FURTHER_INFORMATION_REQUESTS, null));
    assertThat(mergedTemplateCaptor.getValue().getTemplate().notifyTemplateId()).isEqualTo(FIR_RESPONDED_TEMPLATE_ID);
    assertThat(mergedTemplateCaptor.getValue().getMailMergeFields())
        .extracting(MailMergeField::name, MailMergeField::value)
        .containsExactlyInAnyOrder(
            tuple("APPLICATION_TYPE", ApplicationType.CONTINUATION_APPLICATION.getDisplayName().toLowerCase()),
            tuple("APPLICATION_REFERENCE", "LMS/CA/2024/5/1"),
            tuple("LICENCE_REFERENCE", "P1234"),
            tuple("APPLICATION_LINK", LmsAbsoluteUrlUtil.getAbsoluteUrl(expectedUrl)),
            tuple("USER_NAME", "Jane Doe")
        );
  }

  @Test
  void sendFurtherInformationRespondedEmails_whenStewardAssigned_sendsToCaseManagerAndSteward() {
    var detail = scheduleDetail(LicenceType.SEAWARD_PRODUCTION);
    detail.getScheduleWorkProgrammeApplication().setStewardWuaId(STEWARD_WUA_ID);
    givenTemplate(GovukNotifyTemplate.APPLICATION_FIR_RESPONDED_V1, FIR_RESPONDED_TEMPLATE_ID);
    givenRecipients(
        List.of(CASE_MANAGER_WUA_ID, STEWARD_WUA_ID),
        ApplicationSubmissionEmailService.FIR_RESPONDED_LOOKUP_PURPOSE,
        List.of(CASE_MANAGER, STEWARD)
    );

    service.sendFurtherInformationRespondedEmails(detail);

    verify(emailService).sendEmail(
        any(MergedTemplate.class),
        argThat(recipient -> "jane.doe@test.com".equals(recipient.getEmailAddress())),
        any(DomainReference.class)
    );
    verify(emailService).sendEmail(
        any(MergedTemplate.class),
        argThat(recipient -> "sam.steward@test.com".equals(recipient.getEmailAddress())),
        any(DomainReference.class)
    );
  }
  @Test
  void sendNewApplicationSubmittedEmails_whenLicenceTypeHasNoCaseManagerRole_sendsNothing() {
    service.sendNewApplicationSubmittedEmails(scheduleDetail(LicenceType.GAS_STORAGE));

    verifyNoInteractions(emailService, teamQueryService, energyPortalUserService);
  }

  @Test
  void sendNewApplicationSubmittedEmails_whenNoCaseManagersFound_sendsNothing() {
    when(teamQueryService.getAllTeamRolesWithRoles(Set.of(Role.CASE_MANAGER_OFFSHORE))).thenReturn(List.of());
    when(energyPortalUserService.findByWuaIds(List.of(), ApplicationSubmissionEmailService.NEW_APPLICATION_LOOKUP_PURPOSE))
        .thenReturn(List.of());

    service.sendNewApplicationSubmittedEmails(scheduleDetail(LicenceType.SEAWARD_PRODUCTION));

    verifyNoInteractions(emailService);
  }

  @Test
  void sendNewApplicationSubmittedEmails_whenSendFailsForOneRecipient_continuesToNextRecipient() {
    var detail = scheduleDetail(LicenceType.SEAWARD_PRODUCTION);
    givenTemplate(GovukNotifyTemplate.NEW_APPLICATION_SUBMITTED_V1, NEW_APPLICATION_TEMPLATE_ID);
    givenRecipients(
        List.of(CASE_MANAGER_WUA_ID, OTHER_CASE_MANAGER_WUA_ID),
        ApplicationSubmissionEmailService.NEW_APPLICATION_LOOKUP_PURPOSE,
        List.of(CASE_MANAGER, OTHER_CASE_MANAGER)
    );
    when(emailService.sendEmail(
        any(MergedTemplate.class),
        argThat(recipient -> "jane.doe@test.com".equals(recipient.getEmailAddress())),
        any(DomainReference.class)
    )).thenThrow(new RuntimeException("Notify unavailable"));

    service.sendNewApplicationSubmittedEmails(detail);

    verify(emailService).sendEmail(
        mergedTemplateCaptor.capture(),
        argThat(recipient -> "john.smith@test.com".equals(recipient.getEmailAddress())),
        any(DomainReference.class)
    );
    assertThat(mergedTemplateCaptor.getValue().getMailMergeFields())
        .extracting(MailMergeField::name, MailMergeField::value)
        .contains(tuple("USER_NAME", "John Smith"));
  }

  private void givenTemplate(GovukNotifyTemplate notifyTemplate, String templateId) {
    var template = new Template(
        templateId,
        TemplateType.EMAIL,
        Set.of(),
        Template.VerificationStatus.CONFIRMED_NOTIFY_TEMPLATE
    );
    when(emailService.getTemplate(notifyTemplate)).thenReturn(MergedTemplate.builder(template));
  }

  private void givenRecipients(
      List<Long> expectedWuaIds,
      String lookupPurpose,
      List<EnergyPortalUserJson> recipients
  ) {
    var caseManagerRoles = expectedWuaIds.stream()
        .filter(wuaId -> wuaId != STEWARD_WUA_ID)
        .map(wuaId -> TeamRoleTestUtil.newBuilder().withWuaId(wuaId).withRole(Role.CASE_MANAGER_OFFSHORE).build())
        .toList();
    when(teamQueryService.getAllTeamRolesWithRoles(Set.of(Role.CASE_MANAGER_OFFSHORE))).thenReturn(caseManagerRoles);
    when(energyPortalUserService.findByWuaIds(
        expectedWuaIds.stream().map(WebUserAccountId::from).toList(), lookupPurpose))
        .thenReturn(recipients);
  }

  private ScheduleWorkProgrammeApplicationDetail scheduleDetail(LicenceType licenceType) {
    var licenceScheduleDetail = LicenceScheduleTestUtil.createLicenceScheduleDetail(
        LicenceScheduleTestUtil.createLicenceSchedule(licenceTestObject(licenceType)));
    var application = ScheduleWorkProgrammeApplicationDetailTestUtil
        .createScheduleWorkProgrammeApplication(licenceScheduleDetail);
    return ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withScheduleWorkProgrammeApplication(application)
        .withApplicationReference("LMS/EAA/2024/5/1")
        .build();
  }

  private LicenceContinuationApplicationDetail continuationDetail() {
    var licenceScheduleDetail = LicenceScheduleTestUtil.createLicenceScheduleDetail(
        LicenceScheduleTestUtil.createLicenceSchedule(licenceTestObject(LicenceType.SEAWARD_PRODUCTION)));
    return LicenceContinuationApplicationTestUtil.builder()
        .withId(UUID.randomUUID())
        .withLicenceContinuationApplication(
            LicenceContinuationApplicationTestUtil.createLicenceContinuationApplication(licenceScheduleDetail))
        .withApplicationReference("LMS/CA/2024/5/1")
        .build();
  }

  private Licence licenceTestObject(LicenceType licenceType) {
    return LicenceTestUtil.builder()
        .withLicenceType(licenceType)
        .withLicenceReference("P1234")
        .build();
  }
}
