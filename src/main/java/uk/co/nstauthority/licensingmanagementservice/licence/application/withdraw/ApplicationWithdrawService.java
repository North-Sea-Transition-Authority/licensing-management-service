package uk.co.nstauthority.licensingmanagementservice.licence.application.withdraw;

import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import uk.co.fivium.digitalnotificationlibrary.core.notification.MergedTemplate;
import uk.co.fivium.digitalnotificationlibrary.core.notification.email.EmailRecipient;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventType;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.ApplicationWithdrawnPayload;
import uk.co.nstauthority.licensingmanagementservice.email.EmailService;
import uk.co.nstauthority.licensingmanagementservice.email.GovukNotifyTemplate;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicantEmailRecipientService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.Application;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationEmailDomainReference;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.teams.management.view.TeamMemberView;

@Service
public class ApplicationWithdrawService {

  private static final Logger LOGGER = LoggerFactory.getLogger(ApplicationWithdrawService.class);

  private final EmailService emailService;
  private final CaseEventService caseEventService;
  private final ApplicantEmailRecipientService applicantEmailRecipientService;

  public ApplicationWithdrawService(
      EmailService emailService,
      CaseEventService caseEventService,
      ApplicantEmailRecipientService applicantEmailRecipientService
  ) {
    this.emailService = emailService;
    this.caseEventService = caseEventService;
    this.applicantEmailRecipientService = applicantEmailRecipientService;
  }

  @Transactional
  public void withdraw(ApplicationTypeHandler handler, ApplicationDetail applicationDetail, String withdrawalReason) {
    handler.withdraw(applicationDetail, withdrawalReason);

    var application = applicationDetail.getApplication();
    caseEventService.recordCaseEvent(
        CaseEventType.APPLICATION_WITHDRAWN,
        application,
        new ApplicationWithdrawnPayload(withdrawalReason)
    );

    sendWithdrawnEmails(
        withdrawalReason,
        applicantEmailRecipientService.getRecipientEmails(applicationDetail),
        application
    );
  }

  public void sendApplicationWithdrawnEmails(
      String withdrawalReason,
      List<TeamMemberView> submitters,
      Application application
  ) {
    if (submitters == null || submitters.isEmpty()) {
      return;
    }

    var template = getWithdrawnTemplate(withdrawalReason, application);

    for (TeamMemberView submitter : submitters) {
      var mergedTemplate = template.withMailMergeField("USER_NAME", submitter.getDisplayName()).merge();
      sendWithdrawnEmail(mergedTemplate, submitter.email(), application);
    }
  }

  private void sendWithdrawnEmails(String withdrawalReason, Set<String> recipientEmails, Application application) {
    if (recipientEmails.isEmpty()) {
      LOGGER.warn("No recipients found to notify of withdrawal for Application ID: {}", application.getId());
      return;
    }

    var mergedTemplate = getWithdrawnTemplate(withdrawalReason, application).merge();

    for (var email : recipientEmails) {
      sendWithdrawnEmail(mergedTemplate, email, application);
    }
  }

  private MergedTemplate.MergedTemplateBuilder getWithdrawnTemplate(String withdrawalReason, Application application) {
    return emailService.getTemplate(GovukNotifyTemplate.APPLICATION_WITHDRAWAL_V1)
        .withMailMergeField("APPLICATION_TYPE", application.getApplicationType().getDisplayName().toLowerCase())
        .withMailMergeField("APPLICATION_REFERENCE", application.getApplicationReference())
        .withMailMergeField("WITHDRAWAL_REASON", withdrawalReason);
  }

  private void sendWithdrawnEmail(MergedTemplate mergedTemplate, String email, Application application) {
    try {
      emailService.sendEmail(
          mergedTemplate,
          EmailRecipient.directEmailAddress(email),
          ApplicationEmailDomainReference.from(application)
      );
    } catch (Exception e) {
      LOGGER.error("Failed to send {} withdrawn email to {} for Application ID: {}",
          application.getApplicationType().getDisplayName(), email, application.getId(), e);
    }
  }
}
