package uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.Month;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.digitalnotificationlibrary.core.notification.DomainReference;
import uk.co.fivium.digitalnotificationlibrary.core.notification.MergedTemplate;
import uk.co.fivium.digitalnotificationlibrary.core.notification.email.EmailRecipient;
import uk.co.nstauthority.licensingmanagementservice.email.EmailService;
import uk.co.nstauthority.licensingmanagementservice.email.GovukNotifyTemplate;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicantEmailRecipientService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.Application;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationEmailDomainReference;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequest;

@ExtendWith(MockitoExtension.class)
class RequestUpdateEmailServiceTest {

  private static final LocalDate DEADLINE = LocalDate.of(2026, Month.DECEMBER, 1);
  private static final Set<String> RECIPIENTS = new LinkedHashSet<>(List.of("submitter@example.com", "contact@example.com"));

  @Mock
  private EmailService emailService;

  @Mock
  private ApplicantEmailRecipientService applicantEmailRecipientService;

  @Mock
  private MergedTemplate.MergedTemplateBuilder mergedTemplateBuilder;

  @Mock
  private MergedTemplate mergedTemplate;

  @InjectMocks
  private RequestUpdateEmailService service;

  private ApplicationDetail updateDetail;
  private Application application;
  private UUID applicationId;

  @BeforeEach
  void setUp() {
    application = mock(Application.class);
    applicationId = UUID.randomUUID();
    updateDetail = mock(ApplicationDetail.class);
    when(updateDetail.getApplication()).thenReturn(application);
  }

  @Test
  void sendUpdateRequestedEmails_sendsToEveryRecipient() {
    givenApplicationAndTemplate(GovukNotifyTemplate.APPLICATION_UPDATE_REQUESTED_V1);
    when(updateDetail.getUpdateDeadlineDate()).thenReturn(DEADLINE);
    when(updateDetail.getUpdateReason()).thenReturn("Further information is needed");
    when(applicantEmailRecipientService.getRecipientEmails(updateDetail)).thenReturn(RECIPIENTS);

    service.sendUpdateRequestedEmails(updateDetail);

    var recipientCaptor = ArgumentCaptor.forClass(EmailRecipient.class);
    var domainReferenceCaptor = ArgumentCaptor.forClass(DomainReference.class);
    verify(emailService, times(2)).sendEmail(eq(mergedTemplate), recipientCaptor.capture(), domainReferenceCaptor.capture());
    assertThat(recipientCaptor.getAllValues())
        .extracting(EmailRecipient::getEmailAddress)
        .containsExactly("submitter@example.com", "contact@example.com");
    assertThat(domainReferenceCaptor.getAllValues())
        .extracting(DomainReference::getDomainId, DomainReference::getDomainType)
        .containsOnly(tuple(applicationId.toString(), ApplicationEmailDomainReference.DOMAIN_TYPE));
    verify(mergedTemplateBuilder).withMailMergeField("APPLICATION_TYPE", "licence continuation application");
    verify(mergedTemplateBuilder).withMailMergeField("REQUEST_DEADLINE", DateFormatUtil.convertToDisplayText(DEADLINE));
    verify(mergedTemplateBuilder).withMailMergeField("REQUEST_REASON", "Further information is needed");
  }

  @Test
  void sendFurtherInformationRequestedEmails_usesFirTemplateWithRequestDetails() {
    var furtherInformationRequest = new FurtherInformationRequest();
    furtherInformationRequest.setDeadlineDate(DEADLINE);
    furtherInformationRequest.setRequestReason("More detail is needed");
    givenApplicationAndTemplate(GovukNotifyTemplate.APPLICATION_FIR_REQUESTED_V1);
    when(applicantEmailRecipientService.getRecipientEmails(updateDetail)).thenReturn(RECIPIENTS);

    service.sendFurtherInformationRequestedEmails(updateDetail, furtherInformationRequest);

    var recipientCaptor = ArgumentCaptor.forClass(EmailRecipient.class);
    var domainReferenceCaptor = ArgumentCaptor.forClass(DomainReference.class);
    verify(emailService, times(2)).sendEmail(eq(mergedTemplate), recipientCaptor.capture(), domainReferenceCaptor.capture());
    assertThat(recipientCaptor.getAllValues())
        .extracting(EmailRecipient::getEmailAddress)
        .containsExactly("submitter@example.com", "contact@example.com");
    assertThat(domainReferenceCaptor.getAllValues())
        .extracting(DomainReference::getDomainId, DomainReference::getDomainType)
        .containsOnly(tuple(applicationId.toString(), ApplicationEmailDomainReference.DOMAIN_TYPE));
    verify(mergedTemplateBuilder).withMailMergeField("APPLICATION_TYPE", "licence continuation application");
    verify(mergedTemplateBuilder).withMailMergeField("REQUEST_DEADLINE", DateFormatUtil.convertToDisplayText(DEADLINE));
    verify(mergedTemplateBuilder).withMailMergeField("REQUEST_REASON", "More detail is needed");
  }

  @Test
  void sendUpdateRequestedEmails_whenNoRecipients_sendsNothing() {
    when(application.getId()).thenReturn(applicationId);
    when(applicantEmailRecipientService.getRecipientEmails(updateDetail)).thenReturn(Set.of());

    service.sendUpdateRequestedEmails(updateDetail);

    verifyNoInteractions(emailService);
  }

  private void givenApplicationAndTemplate(GovukNotifyTemplate template) {
    when(application.getId()).thenReturn(applicationId);
    when(application.getApplicationType()).thenReturn(ApplicationType.CONTINUATION_APPLICATION);
    when(application.getApplicationReference()).thenReturn("LMS/CA/2026/1/1");
    when(emailService.getTemplate(template)).thenReturn(mergedTemplateBuilder);
    when(mergedTemplateBuilder.withMailMergeField(anyString(), anyString())).thenReturn(mergedTemplateBuilder);
    when(mergedTemplateBuilder.merge()).thenReturn(mergedTemplate);
  }
}
