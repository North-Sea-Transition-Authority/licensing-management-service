package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action;

import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.function.SingletonSupplier;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.components.actions.ActionItemView;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CaseManagerRoles;
import uk.co.nstauthority.licensingmanagementservice.licence.application.DecisionIssuerRoles;
import uk.co.nstauthority.licensingmanagementservice.licence.application.StewardRoles;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailRepository;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRole;
import uk.co.nstauthority.licensingmanagementservice.util.StreamUtil;

@Service
public class ScheduleWorkProgrammeApplicationActionService {
  private static final Map<ScheduleWorkProgrammeApplicationActionItem,
      Function<ScheduleWorkProgrammeApplicationDetail, Set<Role>>> ACTIONS_TO_ROLES
      = new EnumMap<>(ScheduleWorkProgrammeApplicationActionItem.class);
  private static final Map<ApplicationStatus,
      Set<ScheduleWorkProgrammeApplicationActionItem>> STATUS_TO_ACTIONS
      = new EnumMap<>(ApplicationStatus.class);
  private static final Map<ScheduleWorkProgrammeApplicationActionItem,
      Function<ScheduleWorkProgrammeApplicationDetail, Long>> ACTIONS_TO_USER_GRANT_PREDICATES
      = new EnumMap<>(ScheduleWorkProgrammeApplicationActionItem.class);
  private static final Map<ScheduleWorkProgrammeApplicationActionItem,
      BiPredicate<ScheduleWorkProgrammeApplicationDetail, Set<Role>>> ACTIONS_TO_PRIMARY_PREDICATES
      = new EnumMap<>(ScheduleWorkProgrammeApplicationActionItem.class);

  private static final Set<ScheduleWorkProgrammeApplicationActionItem> ACTIONS_ALLOWED_WHEN_DRAFT_UPDATE_OPEN
      = EnumSet.noneOf(ScheduleWorkProgrammeApplicationActionItem.class);

  private final TeamQueryService teamQueryService;
  private final ScheduleWorkProgrammeApplicationDetailRepository detailRepository;
  private final FurtherInformationRequestService furtherInformationRequestService;

  public ScheduleWorkProgrammeApplicationActionService(
      TeamQueryService teamQueryService,
      ScheduleWorkProgrammeApplicationDetailRepository detailRepository,
      FurtherInformationRequestService furtherInformationRequestService
  ) {
    this.teamQueryService = teamQueryService;
    this.detailRepository = detailRepository;
    this.furtherInformationRequestService = furtherInformationRequestService;

    var registeredActions = ScheduleWorkProgrammeApplicationActionBuilder.newBuilder()
        .registerAction(ScheduleWorkProgrammeApplicationActionItem.PREPARE_DECISION_LETTER)
          .requiresAnyStatusFrom(ApplicationStatus.ISSUE_DECISION)
          .requiresAnyRoleFrom(detail -> StreamUtil.toSet(decisionIssuerRole(detail)))
          .isPrimaryButton(true)
          .allowWhenDraftUpdateOpen(false)
        .registerAction(ScheduleWorkProgrammeApplicationActionItem.SEND_BACK_TO_RECORD_DECISION)
          .requiresAnyStatusFrom(ApplicationStatus.ISSUE_DECISION)
          .requiresAnyRoleFrom(detail -> StreamUtil.toSet(decisionIssuerRole(detail)))
          .isPrimaryButton(false)
          .allowWhenDraftUpdateOpen(false)
        .registerAction(ScheduleWorkProgrammeApplicationActionItem.ALLOCATE_STEWARD)
          .requiresAnyStatusFrom(ApplicationStatus.SUBMITTED)
          .requiresAnyRoleFrom(detail -> StreamUtil.toSet(stewardRole(detail), caseManagerRole(detail)))
          .isPrimaryButton((detail, userRoles) ->
              hasRole(caseManagerRole(detail), userRoles)
              && !stewardIsAllocated(detail)
          )
          .allowWhenDraftUpdateOpen(true)
        .registerAction(ScheduleWorkProgrammeApplicationActionItem.UPLOAD_DSP)
          .requiresAnyStatusFrom(
              ApplicationStatus.SUBMITTED, ApplicationStatus.DSP_UPLOADED, ApplicationStatus.DRAFT_DECISION)
          .requiresAnyRoleFrom(detail -> StreamUtil.toSet(caseManagerRole(detail)))
            .orGrantedToUser(detail -> detail.getScheduleWorkProgrammeApplication().getStewardWuaId())
          .isPrimaryButton((detail, userRoles) ->
              detail.getStatus() == ApplicationStatus.SUBMITTED
              && hasRole(stewardRole(detail), userRoles)
              && stewardIsAllocated(detail)
          )
          .allowWhenDraftUpdateOpen(false)
        .registerAction(ScheduleWorkProgrammeApplicationActionItem.RECORD_DECISION)
          .requiresAnyStatusFrom(ApplicationStatus.DSP_UPLOADED)
          .requiresAnyRoleFrom(detail -> StreamUtil.toSet(caseManagerRole(detail)))
          .isPrimaryButton(true)
          .allowWhenDraftUpdateOpen(false)
        .registerAction(ScheduleWorkProgrammeApplicationActionItem.RESUME_DRAFT_DECISION)
          .requiresAnyStatusFrom(ApplicationStatus.DRAFT_DECISION)
          .requiresAnyRoleFrom(detail -> StreamUtil.toSet(caseManagerRole(detail)))
          .isPrimaryButton(true)
          .allowWhenDraftUpdateOpen(false)
        .registerAction(ScheduleWorkProgrammeApplicationActionItem.REQUEST_UPDATE)
          .requiresAnyStatusFrom(ApplicationStatus.SUBMITTED)
          .requiresAnyRoleFrom(detail -> StreamUtil.toSet(stewardRole(detail), caseManagerRole(detail)))
          .isPrimaryButton(false)
          .allowWhenDraftUpdateOpen(false)
        .registerAction(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE)
          .requiresAnyStatusFrom(
              ApplicationStatus.SUBMITTED,
              ApplicationStatus.DSP_UPLOADED,
              ApplicationStatus.DRAFT_DECISION,
              ApplicationStatus.ISSUE_DECISION,
              ApplicationStatus.COMPLETE,
              ApplicationStatus.WITHDRAWN
          )
          .requiresAnyRoleFrom(ScheduleWorkProgrammeApplicationActionService::getCaseNoteRoles)
          .isPrimaryButton(false)
          .allowWhenDraftUpdateOpen(true)
        .build();

    ACTIONS_TO_ROLES.putAll(registeredActions.roleMap);
    STATUS_TO_ACTIONS.putAll(registeredActions.statusMap);
    ACTIONS_TO_USER_GRANT_PREDICATES.putAll(registeredActions.userGrantPredicateMap);
    ACTIONS_TO_PRIMARY_PREDICATES.putAll(registeredActions.primaryActionPredicateMap);
    ACTIONS_ALLOWED_WHEN_DRAFT_UPDATE_OPEN.addAll(registeredActions.draftUpdateOpenActions);
  }

  public List<ActionItemView> getAvailableUserActionItems(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      ServiceUserDetail user
  ) {
    var userRoles = getUserRoles(user);

    return getAvailableActions(applicationDetail, user, userRoles).stream()
        .map(actionItem -> actionItem.toActionItemView(applicationDetail, isPrimary(applicationDetail, actionItem, userRoles)))
        .sorted(Comparator.comparing(ActionItemView::displayOrder))
        .toList();
  }

  public boolean userCanUseAnyAction(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      ServiceUserDetail user,
      Collection<ScheduleWorkProgrammeApplicationActionItem> actionItems
  ) {
    return CollectionUtils.containsAny(getAvailableActions(applicationDetail, user, getUserRoles(user)), actionItems);
  }

  private Set<Role> getUserRoles(ServiceUserDetail user) {
    return teamQueryService.getTeamRolesForUser(user.wuaId()).stream()
        .map(TeamRole::getRole)
        .collect(Collectors.toSet());
  }

  private Set<ScheduleWorkProgrammeApplicationActionItem> getAvailableActions(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      ServiceUserDetail user,
      Set<Role> userRoles
  ) {
    var hasLaterVersion = SingletonSupplier.of(() -> hasLaterVersion(applicationDetail));
    var hasOpenFurtherInformationRequest = SingletonSupplier.of(() -> furtherInformationRequestService
        .hasOpenRequest(applicationDetail.getScheduleWorkProgrammeApplication().getId()));

    return EnumSet.allOf(ScheduleWorkProgrammeApplicationActionItem.class).stream()
        .filter(STATUS_TO_ACTIONS.getOrDefault(applicationDetail.getStatus(), Set.of())::contains)
        .filter(action -> {
          var grantedUserId = ACTIONS_TO_USER_GRANT_PREDICATES
              .getOrDefault(action, detail -> null)
              .apply(applicationDetail);
          var requiredRoles = ACTIONS_TO_ROLES
              .getOrDefault(action, detail -> Set.<Role>of())
              .apply(applicationDetail);
          return CollectionUtils.containsAny(requiredRoles, userRoles)
              || Objects.equals(grantedUserId, user.wuaId());
        })
        .filter(action -> ACTIONS_ALLOWED_WHEN_DRAFT_UPDATE_OPEN.contains(action) || !hasLaterVersion.get())
        .filter(action -> action != ScheduleWorkProgrammeApplicationActionItem.REQUEST_UPDATE
            || !hasOpenFurtherInformationRequest.get())
        .collect(Collectors.toCollection(() -> EnumSet.noneOf(ScheduleWorkProgrammeApplicationActionItem.class)));
  }

  private boolean hasLaterVersion(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    return detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getScheduleWorkProgrammeApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    );
  }

  private static boolean isPrimary(
      ScheduleWorkProgrammeApplicationDetail applicationDetail,
      ScheduleWorkProgrammeApplicationActionItem actionItem,
      Set<Role> userRoles
  ) {
    return ACTIONS_TO_PRIMARY_PREDICATES.getOrDefault(actionItem, (detail, roles) -> false)
        .test(applicationDetail, userRoles);
  }

  private static boolean hasRole(Optional<Role> requiredRole, Set<Role> userRoles) {
    return requiredRole.map(userRoles::contains).orElse(false);
  }

  private static Optional<Role> caseManagerRole(ScheduleWorkProgrammeApplicationDetail detail) {
    return CaseManagerRoles.getRequiredRoleForLicenceType(detail.getLicence().getType());
  }

  private static Optional<Role> decisionIssuerRole(ScheduleWorkProgrammeApplicationDetail detail) {
    return DecisionIssuerRoles.getRequiredRoleForLicenceType(detail.getLicence().getType());
  }

  private static Optional<Role> stewardRole(ScheduleWorkProgrammeApplicationDetail detail) {
    return StewardRoles.getRequiredRoleForLicenceType(detail.getLicence().getType());
  }

  private static Set<Role> getCaseNoteRoles(ScheduleWorkProgrammeApplicationDetail detail) {
    var roles = new HashSet<>(RegulatorRoleService.DECISION_ISSUER_ROLES);
    roles.add(Role.DECISION_EXECUTOR);
    caseManagerRole(detail).ifPresent(roles::add);
    stewardRole(detail).ifPresent(roles::add);
    return roles;
  }

  private static boolean stewardIsAllocated(ScheduleWorkProgrammeApplicationDetail detail) {
    return detail.getScheduleWorkProgrammeApplication().getStewardWuaId() != null;
  }
}
