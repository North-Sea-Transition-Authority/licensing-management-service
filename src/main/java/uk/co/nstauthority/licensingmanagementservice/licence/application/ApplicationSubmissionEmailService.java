package uk.co.nstauthority.licensingmanagementservice.licence.application;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import uk.co.fivium.digitalnotificationlibrary.core.notification.DomainReference;
import uk.co.fivium.digitalnotificationlibrary.core.notification.email.EmailRecipient;
import uk.co.nstauthority.licensingmanagementservice.email.EmailService;
import uk.co.nstauthority.licensingmanagementservice.email.GovukNotifyTemplate;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.EnergyPortalUserService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.WebUserAccountId;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.LicenceContinuationApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.mvc.LmsAbsoluteUrlUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRole;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaDataItemType;

@Service
public class ApplicationSubmissionEmailService {

  static final String NEW_APPLICATION_LOOKUP_PURPOSE = "Notify case managers of a new application";
  static final String UPDATE_LOOKUP_PURPOSE = "Notify case managers of a submitted application update";

  private static final Logger LOGGER = LoggerFactory.getLogger(ApplicationSubmissionEmailService.class);

  private final EmailService emailService;
  private final TeamQueryService teamQueryService;
  private final EnergyPortalUserService energyPortalUserService;

  public ApplicationSubmissionEmailService(
      EmailService emailService,
      TeamQueryService teamQueryService,
      EnergyPortalUserService energyPortalUserService
  ) {
    this.emailService = emailService;
    this.teamQueryService = teamQueryService;
    this.energyPortalUserService = energyPortalUserService;
  }

  public void sendNewApplicationSubmittedEmails(ApplicationDetail applicationDetail) {
    sendToCaseManagers(
        applicationDetail,
        GovukNotifyTemplate.NEW_APPLICATION_SUBMITTED_V1,
        List.of(),
        NEW_APPLICATION_LOOKUP_PURPOSE
    );
  }

  public void sendUpdateSubmittedEmails(ApplicationDetail applicationDetail) {
    sendToCaseManagers(
        applicationDetail,
        GovukNotifyTemplate.APPLICATION_UPDATE_SUBMITTED_V1,
        getAssignedStewardWuaId(applicationDetail.getApplication()).stream().toList(),
        UPDATE_LOOKUP_PURPOSE
    );
  }

  private void sendToCaseManagers(
      ApplicationDetail applicationDetail,
      GovukNotifyTemplate notifyTemplate,
      List<Long> additionalRecipientWuaIds,
      String lookupPurpose
  ) {
    var application = applicationDetail.getApplication();
    var licence = applicationDetail.getLicence();

    var requiredRole = CaseManagerRoles.getRequiredRoleForLicenceType(licence.getType());
    if (requiredRole.isEmpty()) {
      return;
    }

    var wuaIds = Stream.concat(
            teamQueryService.getAllTeamRolesWithRoles(Set.of(requiredRole.get())).stream()
                .map(TeamRole::getWuaId),
            additionalRecipientWuaIds.stream()
        )
        .map(WebUserAccountId::from)
        .distinct()
        .toList();

    var recipients = energyPortalUserService.findByWuaIds(wuaIds, lookupPurpose);
    if (recipients.isEmpty()) {
      LOGGER.warn("No {} users found to send {} for Application ID: {}",
          requiredRole.get().getName(), notifyTemplate, application.getId());
      return;
    }

    var applicationType = application.getApplicationType();
    var template = emailService.getTemplate(notifyTemplate)
        .withMailMergeField("APPLICATION_TYPE", applicationType.getDisplayName().toLowerCase())
        .withMailMergeField("APPLICATION_REFERENCE", application.getApplicationReference())
        .withMailMergeField("LICENCE_REFERENCE", licence.getLicenceReference())
        .withMailMergeField("APPLICATION_LINK", getApplicationUrl(applicationDetail));

    var domainType = getDomainType(applicationType);

    for (var recipient : recipients) {
      var mergedTemplate = template.withMailMergeField("USER_NAME", recipient.displayName()).merge();

      try {
        emailService.sendEmail(
            mergedTemplate,
            EmailRecipient.directEmailAddress(recipient.emailAddress()),
            DomainReference.from(application.getId().toString(), domainType.name())
        );
      } catch (Exception e) {
        LOGGER.error("Failed to send {} to WUA ID {} for Application ID: {}",
            notifyTemplate, recipient.webUserAccountId(), application.getId(), e);
      }
    }
  }

  private Optional<Long> getAssignedStewardWuaId(Application application) {
    if (application instanceof ScheduleWorkProgrammeApplication scheduleWorkProgrammeApplication) {
      return Optional.ofNullable(scheduleWorkProgrammeApplication.getStewardWuaId());
    }
    return Optional.empty();
  }

  private String getApplicationUrl(ApplicationDetail applicationDetail) {
    var id = applicationDetail.getId();
    var overviewUrl = switch (applicationDetail.getApplication().getApplicationType()) {
      case SCHEDULE_AMENDMENT_APPLICATION -> ReverseRouter.route(
          on(ScheduleWorkProgrammeApplicationOverviewController.class).renderOverview(id, null, null, null));
      case CONTINUATION_APPLICATION -> ReverseRouter.route(
          on(LicenceContinuationApplicationOverviewController.class).renderOverview(id, null, null, null));
      case LICENCE_ASSIGNMENT_APPLICATION ->
          throw new IllegalStateException("Licence assignment applications cannot be submitted yet");
    };
    return LmsAbsoluteUrlUtil.getAbsoluteUrl(overviewUrl);
  }

  private WorkAreaDataItemType getDomainType(ApplicationType applicationType) {
    return switch (applicationType) {
      case SCHEDULE_AMENDMENT_APPLICATION -> WorkAreaDataItemType.SCHEDULE_WORK_PROGRAMME_APPLICATION;
      case CONTINUATION_APPLICATION -> WorkAreaDataItemType.LICENCE_CONTINUATION_APPLICATION;
      case LICENCE_ASSIGNMENT_APPLICATION ->
          throw new IllegalStateException("Licence assignment applications are not in the work area yet");
    };
  }
}
