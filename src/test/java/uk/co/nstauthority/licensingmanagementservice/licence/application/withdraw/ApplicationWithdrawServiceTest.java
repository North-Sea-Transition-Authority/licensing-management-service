package uk.co.nstauthority.licensingmanagementservice.licence.application.withdraw;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.digitalnotificationlibrary.core.notification.DomainReference;
import uk.co.fivium.digitalnotificationlibrary.core.notification.MergedTemplate;
import uk.co.fivium.digitalnotificationlibrary.core.notification.email.EmailRecipient;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.ApplicationWithdrawnPayload;
import uk.co.nstauthority.licensingmanagementservice.email.EmailService;
import uk.co.nstauthority.licensingmanagementservice.email.GovukNotifyTemplate;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicantEmailRecipientService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationEmailDomainReference;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;

@ExtendWith(MockitoExtension.class)
class ApplicationWithdrawServiceTest {

  private static final String WITHDRAWAL_REASON = "The licensee no longer needs the extension";

  @Mock
  private EmailService emailService;

  @Mock
  private MergedTemplate.MergedTemplateBuilder mergedTemplateBuilder;

  @Mock
  private MergedTemplate mergedTemplateMock;

  @Mock
  private CaseEventService caseEventService;

  @Mock
  private ApplicantEmailRecipientService applicantEmailRecipientService;

  @Mock
  private ApplicationTypeHandler applicationTypeHandler;

  @InjectMocks
  private ApplicationWithdrawService applicationWithdrawService;

  @Test
  void withdraw_thenWithdrawsRecordsCaseEventAndEmailsSubmittersAndLicenceContactWithoutAName() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withApplicationReference("LMS/EAA/2026/1")
        .build();
    when(applicantEmailRecipientService.getRecipientEmails(applicationDetail))
        .thenReturn(new LinkedHashSet<>(List.of("bob@test.com", "contact@test.com")));
    setupEmailTemplateMocks(GovukNotifyTemplate.APPLICATION_WITHDRAWAL_V1);

    applicationWithdrawService.withdraw(applicationTypeHandler, applicationDetail, WITHDRAWAL_REASON);

    verify(applicationTypeHandler).withdraw(applicationDetail, WITHDRAWAL_REASON);
    verify(caseEventService).recordCaseEvent(
        CaseEventType.APPLICATION_WITHDRAWN,
        applicationDetail.getApplication(),
        new ApplicationWithdrawnPayload(WITHDRAWAL_REASON)
    );
    verify(mergedTemplateBuilder).withMailMergeField(
        "APPLICATION_TYPE",
        "schedule and work programme extension and amendment application"
    );
    verify(mergedTemplateBuilder).withMailMergeField("APPLICATION_REFERENCE", "LMS/EAA/2026/1");
    verify(mergedTemplateBuilder).withMailMergeField("WITHDRAWAL_REASON", WITHDRAWAL_REASON);
    verify(mergedTemplateBuilder, never()).withMailMergeField(eq("USER_NAME"), anyString());

    var recipientCaptor = ArgumentCaptor.forClass(EmailRecipient.class);
    var domainReferenceCaptor = ArgumentCaptor.forClass(DomainReference.class);
    verify(emailService, times(2))
        .sendEmail(eq(mergedTemplateMock), recipientCaptor.capture(), domainReferenceCaptor.capture());
    assertThat(recipientCaptor.getAllValues())
        .extracting(EmailRecipient::getEmailAddress)
        .containsExactly("bob@test.com", "contact@test.com");
    assertThat(domainReferenceCaptor.getValue())
        .extracting(DomainReference::getDomainId, DomainReference::getDomainType)
        .containsExactly(
            applicationDetail.getApplication().getId().toString(),
            ApplicationEmailDomainReference.DOMAIN_TYPE
        );
  }

  @Test
  void withdraw_whenNoRecipients_thenWithdrawsWithoutSendingEmails() {
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder().build();
    when(applicantEmailRecipientService.getRecipientEmails(applicationDetail)).thenReturn(Set.of());

    applicationWithdrawService.withdraw(applicationTypeHandler, applicationDetail, WITHDRAWAL_REASON);

    verify(applicationTypeHandler).withdraw(applicationDetail, WITHDRAWAL_REASON);
    verifyNoInteractions(emailService);
  }

  private void setupEmailTemplateMocks(GovukNotifyTemplate template) {
    when(emailService.getTemplate(template)).thenReturn(mergedTemplateBuilder);
    when(mergedTemplateBuilder.withMailMergeField(anyString(), anyString())).thenReturn(mergedTemplateBuilder);
    when(mergedTemplateBuilder.merge()).thenReturn(mergedTemplateMock);
  }
}