package uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate;

import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import uk.co.fivium.digitalnotificationlibrary.core.notification.email.EmailRecipient;
import uk.co.nstauthority.licensingmanagementservice.email.EmailService;
import uk.co.nstauthority.licensingmanagementservice.email.GovukNotifyTemplate;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicantEmailRecipientService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationEmailDomainReference;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequest;

@Service
public class RequestUpdateEmailService {

  private static final Logger LOGGER = LoggerFactory.getLogger(RequestUpdateEmailService.class);

  private final EmailService emailService;
  private final ApplicantEmailRecipientService applicantEmailRecipientService;

  public RequestUpdateEmailService(
      EmailService emailService,
      ApplicantEmailRecipientService applicantEmailRecipientService
  ) {
    this.emailService = emailService;
    this.applicantEmailRecipientService = applicantEmailRecipientService;
  }

  public void sendUpdateRequestedEmails(ApplicationDetail updateDetail) {
    sendRequestedEmails(
        updateDetail,
        GovukNotifyTemplate.APPLICATION_UPDATE_REQUESTED_V1,
        updateDetail.getUpdateDeadlineDate(),
        updateDetail.getUpdateReason(),
        "update request"
    );
  }

  public void sendFurtherInformationRequestedEmails(
      ApplicationDetail applicationDetail,
      FurtherInformationRequest furtherInformationRequest
  ) {
    sendRequestedEmails(
        applicationDetail,
        GovukNotifyTemplate.APPLICATION_FIR_REQUESTED_V1,
        furtherInformationRequest.getDeadlineDate(),
        furtherInformationRequest.getRequestReason(),
        "further information request"
    );
  }

  private void sendRequestedEmails(
      ApplicationDetail updateDetail,
      GovukNotifyTemplate notifyTemplate,
      LocalDate deadlineDate,
      String reason,
      String requestName
  ) {
    var application = updateDetail.getApplication();

    var recipientEmails = applicantEmailRecipientService.getRecipientEmails(updateDetail);
    if (recipientEmails.isEmpty()) {
      LOGGER.warn("No recipients found to notify of {} for Application ID: {}", requestName, application.getId());
      return;
    }

    var template = emailService.getTemplate(notifyTemplate)
        .withMailMergeField("APPLICATION_TYPE", application.getApplicationType().getDisplayName().toLowerCase())
        .withMailMergeField("APPLICATION_REFERENCE", application.getApplicationReference())
        .withMailMergeField("REQUEST_DEADLINE", DateFormatUtil.convertToDisplayText(deadlineDate))
        .withMailMergeField("REQUEST_REASON", reason);

    var mergedTemplate = template.merge();

    recipientEmails.forEach(email -> {
      try {
        emailService.sendEmail(
            mergedTemplate,
            EmailRecipient.directEmailAddress(email),
            ApplicationEmailDomainReference.from(application)
        );
      } catch (Exception e) {
        LOGGER.error("Failed to send {} email to {} for Application ID: {}",
            requestName, email, application.getId(), e);
      }
    });
  }
}
