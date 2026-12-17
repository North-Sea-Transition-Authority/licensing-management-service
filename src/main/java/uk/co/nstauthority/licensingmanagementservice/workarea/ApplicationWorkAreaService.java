package uk.co.nstauthority.licensingmanagementservice.workarea;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import uk.co.fivium.energyportal.serviceproviders.epmq.ScopeType;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.Application;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequest;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.query.SearchResultItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.Team;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRole;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamType;

@Service
public class ApplicationWorkAreaService {

  private static final String UPDATE_REQUESTED_TAG_TEXT = "Update requested";
  private static final String FURTHER_INFORMATION_REQUESTED_TAG_TEXT = "Further information requested";

  private static final Set<Role> EXTERNAL_CONTRIBUTOR_ROLES = Set.of(
      Role.EXTERNAL_APPLICATION_EDITOR,
      Role.EXTERNAL_APPLICATION_VIEWER
  );

  private final RegulatorRoleService regulatorRoleService;
  private final FurtherInformationRequestService furtherInformationRequestService;

  public ApplicationWorkAreaService(
      RegulatorRoleService regulatorRoleService,
      FurtherInformationRequestService furtherInformationRequestService
  ) {
    this.regulatorRoleService = regulatorRoleService;
    this.furtherInformationRequestService = furtherInformationRequestService;
  }

  // One query for all the listed applications, so the work area does not query per application.
  public Map<UUID, FurtherInformationRequest> getOpenFurtherInformationRequests(
      List<ApplicationDetail> applicationDetails
  ) {
    return furtherInformationRequestService.getOpenRequestsByApplicationId(applicationDetails.stream()
        .map(applicationDetail -> applicationDetail.getApplication().getId())
        .toList());
  }

  // Earlier versions are superseded by the latest one the user can see, so only the highest visible version of each
  // application is listed. This is applied after the access check so that a user who cannot see an update draft
  // (e.g. a regulator) still sees the latest submitted version.
  public static <T extends ApplicationDetail> List<T> latestVersionsOnly(List<T> applicationDetails) {
    return applicationDetails.stream()
        .collect(Collectors.toMap(
            applicationDetail -> applicationDetail.getApplication().getId(),
            Function.identity(),
            BinaryOperator.maxBy(Comparator.comparing(
                ApplicationDetail::getVersionNumber,
                Comparator.nullsFirst(Comparator.<Integer>naturalOrder())
            )),
            LinkedHashMap::new
        ))
        .values()
        .stream()
        .toList();
  }

  // An update draft is a later version of a submitted application with a deadline set by the regulator.
  public static boolean isUpdateRequested(ApplicationDetail applicationDetail) {
    return applicationDetail.getStatus() == ApplicationStatus.DRAFT && applicationDetail.getUpdateDeadlineDate() != null;
  }

  public static void addRequestDeadlines(
      SummaryDataView.Builder dataItemRowBuilder,
      ApplicationDetail applicationDetail,
      Map<UUID, FurtherInformationRequest> openRequestsByApplicationId
  ) {
    if (isUpdateRequested(applicationDetail)) {
      dataItemRowBuilder.addStringValue(
          "Update deadline",
          DateFormatUtil.convertToDisplayText(applicationDetail.getUpdateDeadlineDate())
      );
    }

    var openRequest = openRequestsByApplicationId.get(applicationDetail.getApplication().getId());
    if (openRequest != null) {
      dataItemRowBuilder.addStringValue(
          "Request deadline",
          DateFormatUtil.convertToDisplayText(openRequest.getDeadlineDate())
      );
    }
  }

  public static OverviewTab getOverviewTab(
      ApplicationDetail applicationDetail,
      Map<UUID, FurtherInformationRequest> openRequestsByApplicationId
  ) {
    return openRequestsByApplicationId.containsKey(applicationDetail.getApplication().getId())
        ? OverviewTab.FURTHER_INFORMATION_REQUESTS
        : null;
  }

  public static boolean hasOutstandingRequest(
      ApplicationDetail applicationDetail,
      Map<UUID, FurtherInformationRequest> openRequestsByApplicationId
  ) {
    return isUpdateRequested(applicationDetail)
        || openRequestsByApplicationId.containsKey(applicationDetail.getApplication().getId());
  }

  // An update request takes precedence over a further information request when both are outstanding.
  public static void addRequestTag(
      SearchResultItem.Builder builder,
      ApplicationDetail applicationDetail,
      Map<UUID, FurtherInformationRequest> openRequestsByApplicationId
  ) {
    if (isUpdateRequested(applicationDetail)) {
      builder.withTagText(UPDATE_REQUESTED_TAG_TEXT);
    } else if (openRequestsByApplicationId.containsKey(applicationDetail.getApplication().getId())) {
      builder.withTagText(FURTHER_INFORMATION_REQUESTED_TAG_TEXT);
    }
  }

  public boolean isRegulatorMyWork(ApplicationDetail applicationDetail, Long userWuaId, Set<TeamRole> userTeamRoles) {
    return switch (applicationDetail) {
      case ScheduleWorkProgrammeApplicationDetail scheduleDetail ->
          isScheduleApplicationMyWork(scheduleDetail, userWuaId, userTeamRoles);
      case LicenceContinuationApplicationDetail continuationDetail ->
          isContinuationApplicationMyWork(continuationDetail, userTeamRoles);
      default -> false;
    };
  }

  public boolean isRegulatorAllWork(ApplicationDetail applicationDetail, Long userWuaId, Set<TeamRole> userTeamRoles) {
    return switch (applicationDetail) {
      case ScheduleWorkProgrammeApplicationDetail scheduleDetail ->
          isScheduleApplicationAllWork(scheduleDetail, userWuaId, userTeamRoles);
      case LicenceContinuationApplicationDetail continuationDetail ->
          isContinuationApplicationAllWork(continuationDetail, userTeamRoles);
      default -> false;
    };
  }

  public boolean isIndustryMyWork(
      ApplicationDetail applicationDetail,
      Map<Integer, Integer> licenseeIdToGroupId,
      Long userWuaId,
      Set<TeamRole> userTeamRoles
  ) {
    var createdByUser = Objects.equals(applicationDetail.getCreatedByWuaId(), userWuaId);
    var isAppEditorOrSubmitter = hasRoleInLicenseeGroups(
        applicationDetail, licenseeIdToGroupId, userTeamRoles, IndustryRoleService.EDITOR_SUBMITTER_ROLES);
    // An update draft is created by the regulator who requested the update, so it is work for every editor or submitter.
    var isOpenUpdateDraft = applicationDetail.isApplicationUpdate() && !applicationDetail.hasBeenSubmitted();
    if (isAppEditorOrSubmitter && (createdByUser || isOpenUpdateDraft)) {
      return true;
    }

    if (isExternalEditorOrViewerOnApplication(applicationDetail, userTeamRoles)) {
      return true;
    }

    var submittedByUser = Objects.equals(applicationDetail.getSubmittedByWuaId(), userWuaId);
    var isAppSubmitter = hasRoleInLicenseeGroups(
        applicationDetail, licenseeIdToGroupId, userTeamRoles, Set.of(Role.APPLICATION_SUBMITTER));
    return submittedByUser && isAppSubmitter;
  }

  private boolean isScheduleApplicationMyWork(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      Long userWuaId,
      Set<TeamRole> userTeamRoles
  ) {
    var licenceType = applicationDetail.getLicence().getType();
    var status = applicationDetail.getStatus();
    var stewardWuaId = applicationDetail.getScheduleWorkProgrammeApplication().getStewardWuaId();

    if (regulatorRoleService.isCaseManagerFor(userTeamRoles, licenceType)
        && (isDspUploadedOrDraftDecision(status) || (status == ApplicationStatus.SUBMITTED && stewardWuaId == null))) {
      return true;
    }

    if (regulatorRoleService.isStewardFor(userTeamRoles, licenceType)
        && status == ApplicationStatus.SUBMITTED
        && Objects.equals(stewardWuaId, userWuaId)) {
      return true;
    }

    return regulatorRoleService.isDecisionIssuer(userTeamRoles) && status == ApplicationStatus.ISSUE_DECISION;
  }

  private boolean isScheduleApplicationAllWork(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      Long userWuaId,
      Set<TeamRole> userTeamRoles
  ) {
    var licenceType = applicationDetail.getLicence().getType();
    var status = applicationDetail.getStatus();
    var stewardWuaId = applicationDetail.getScheduleWorkProgrammeApplication().getStewardWuaId();

    if (regulatorRoleService.isCaseManagerFor(userTeamRoles, licenceType) && applicationDetail.hasBeenSubmitted()) {
      return true;
    }

    if (regulatorRoleService.isStewardFor(userTeamRoles, licenceType)) {
      var isAllocatedSteward = Objects.equals(stewardWuaId, userWuaId);
      if (status == ApplicationStatus.SUBMITTED || (isDspUploadedOrDraftDecision(status) && isAllocatedSteward)) {
        return true;
      }
    }

    return regulatorRoleService.isDecisionIssuer(userTeamRoles) && status == ApplicationStatus.ISSUE_DECISION;
  }

  private static boolean isDspUploadedOrDraftDecision(ApplicationStatus status) {
    return status == ApplicationStatus.DSP_UPLOADED || status == ApplicationStatus.DRAFT_DECISION;
  }

  private boolean isContinuationApplicationMyWork(
      LicenceContinuationApplicationDetail applicationDetail,
      Set<TeamRole> userTeamRoles
  ) {
    var status = applicationDetail.getStatus();
    var isReviewerForLicenceType = regulatorRoleService.isContinuationReviewerFor(
        userTeamRoles,
        applicationDetail.getLicence().getType()
    );

    return (isReviewerForLicenceType && status == ApplicationStatus.SUBMITTED)
        || (regulatorRoleService.isContinuationIssuer(userTeamRoles) && status == ApplicationStatus.ISSUE_DECISION);
  }

  private boolean isContinuationApplicationAllWork(
      LicenceContinuationApplicationDetail applicationDetail,
      Set<TeamRole> userTeamRoles
  ) {
    var status = applicationDetail.getStatus();
    var isReviewerForLicenceType = regulatorRoleService.isContinuationReviewerFor(
        userTeamRoles,
        applicationDetail.getLicence().getType()
    );

    return (isReviewerForLicenceType && applicationDetail.hasBeenSubmitted())
        || (regulatorRoleService.isContinuationIssuer(userTeamRoles)
        && (status == ApplicationStatus.ISSUE_DECISION || status == ApplicationStatus.COMPLETE));
  }

  private boolean isExternalEditorOrViewerOnApplication(ApplicationDetail applicationDetail, Set<TeamRole> userTeamRoles) {
    var application = applicationDetail.getApplication();

    return userTeamRoles.stream()
        .filter(teamRole -> EXTERNAL_CONTRIBUTOR_ROLES.contains(teamRole.getRole()))
        .anyMatch(teamRole -> isExternalContributor(teamRole.getTeam(), application));
  }

  private boolean hasRoleInLicenseeGroups(
      ApplicationDetail applicationDetail,
      Map<Integer, Integer> licenseeIdToGroupId,
      Set<TeamRole> userTeamRoles,
      Set<Role> roles
  ) {
    var licenseeGroupIds = getApplicationLicenseeGroupIds(applicationDetail, licenseeIdToGroupId);

    return userTeamRoles.stream()
        .filter(teamRole -> roles.contains(teamRole.getRole()))
        .anyMatch(teamRole -> isLicenseeOrgGroupMember(teamRole.getTeam(), licenseeGroupIds));
  }

  private Set<String> getApplicationLicenseeGroupIds(
      ApplicationDetail applicationDetail,
      Map<Integer, Integer> licenseeIdToGroupId
  ) {
    if (applicationDetail.hasBeenSubmitted()) {
      return licenseeIdToGroupId.values().stream()
          .map(String::valueOf)
          .collect(Collectors.toSet());
    }

    return Optional.ofNullable(applicationDetail.getResponsibleOrganisationUnitId())
        .map(licenseeIdToGroupId::get)
        .map(groupId -> Set.of(String.valueOf(groupId)))
        .orElse(Set.of());
  }

  private boolean isLicenseeOrgGroupMember(Team team, Set<String> organisationGroupIds) {
    return team.getTeamType() == TeamType.ORGANISATION
        && ScopeType.ORGANISATION_GROUP.name().equals(team.getScopeType())
        && organisationGroupIds.contains(team.getScopeId());
  }

  private boolean isExternalContributor(Team team, Application application) {
    return team.getTeamType() == TeamType.EXTERNAL_CONTRIBUTORS
        && application.getId().toString().equals(team.getScopeId())
        && team.getScopeType().equals(application.getApplicationType().name());
  }
}
