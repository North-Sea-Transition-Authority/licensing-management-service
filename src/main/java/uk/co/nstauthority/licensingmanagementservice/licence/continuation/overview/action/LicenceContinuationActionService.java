package uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action;

import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.function.SingletonSupplier;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.components.actions.ActionItemView;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ContinuationReviewerRoles;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetailRepository;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRole;
import uk.co.nstauthority.licensingmanagementservice.util.StreamUtil;

@Service
public class LicenceContinuationActionService {
  private static final Set<Role> CASE_NOTE_ROLES = Stream.of(
          RegulatorRoleService.CONTINUATION_REVIEWER_ROLES,
          RegulatorRoleService.DECISION_ISSUER_ROLES,
          Set.of(Role.CONTINUATION_ISSUER, Role.DECISION_EXECUTOR)
      )
      .flatMap(Set::stream)
      .collect(Collectors.toUnmodifiableSet());
  private static final Map<LicenceContinuationActionItem,
      Function<LicenceContinuationApplicationDetail, Set<Role>>> ACTIONS_TO_ROLES
      = new EnumMap<>(LicenceContinuationActionItem.class);
  private static final Map<ApplicationStatus,
      Set<LicenceContinuationActionItem>> STATUS_TO_ACTIONS
      = new EnumMap<>(ApplicationStatus.class);
  private static final Set<LicenceContinuationActionItem> ACTIONS_ALLOWED_WHEN_DRAFT_UPDATE_OPEN
      = EnumSet.noneOf(LicenceContinuationActionItem.class);
  private static final Map<LicenceContinuationActionItem,
      Predicate<LicenceContinuationApplicationDetail>> ACTIONS_TO_PRIMARY_PREDICATES =
      new EnumMap<>(LicenceContinuationActionItem.class);
  private final TeamQueryService teamQueryService;
  private final LicenceContinuationApplicationDetailRepository detailRepository;
  private final FurtherInformationRequestService furtherInformationRequestService;

  public LicenceContinuationActionService(
      TeamQueryService teamQueryService,
      LicenceContinuationApplicationDetailRepository detailRepository,
      FurtherInformationRequestService furtherInformationRequestService
  ) {
    this.teamQueryService = teamQueryService;
    this.detailRepository = detailRepository;
    this.furtherInformationRequestService = furtherInformationRequestService;

    var registeredActions = LicenceContinuationActionBuilder.newBuilder()
        .registerAction(LicenceContinuationActionItem.CONFIRM_CONTINUATION)
          .requiresAnyRoleFrom(LicenceContinuationActionService::continuationReviewerRoles)
          .requiresAnyStatusFrom(ApplicationStatus.SUBMITTED)
          .isPrimaryButton(true)
          .allowWhenDraftUpdateOpen(false)
        .registerAction(LicenceContinuationActionItem.WITHDRAW_CONTINUATION)
          .requiresAnyRoleFrom(LicenceContinuationActionService::continuationReviewerRoles)
          .requiresAnyStatusFrom(ApplicationStatus.SUBMITTED)
          .allowWhenDraftUpdateOpen(true)
        .registerAction(LicenceContinuationActionItem.REQUEST_UPDATE)
          .requiresAnyRoleFrom(LicenceContinuationActionService::continuationReviewerRoles)
          .requiresAnyStatusFrom(ApplicationStatus.SUBMITTED)
          .allowWhenDraftUpdateOpen(false)
        .registerAction(LicenceContinuationActionItem.ADD_CASE_NOTE)
          .requiresAnyRoleFrom(CASE_NOTE_ROLES)
          .requiresAnyStatusFrom(
              ApplicationStatus.SUBMITTED,
              ApplicationStatus.ISSUE_DECISION,
              ApplicationStatus.COMPLETE,
              ApplicationStatus.WITHDRAWN
          )
          .allowWhenDraftUpdateOpen(true)
        .build();

    ACTIONS_TO_ROLES.putAll(registeredActions.roleMap);
    STATUS_TO_ACTIONS.putAll(registeredActions.statusMap);
    ACTIONS_TO_PRIMARY_PREDICATES.putAll(registeredActions.primaryActionPredicateMap);
    ACTIONS_ALLOWED_WHEN_DRAFT_UPDATE_OPEN.addAll(registeredActions.draftUpdateOpenActions);
  }

  public List<ActionItemView> getAvailableUserActionItems(
      LicenceContinuationApplicationDetail applicationDetail,
      ServiceUserDetail user
  ) {
    return getAvailableActions(applicationDetail, user).stream()
        .map(actionItem -> actionItem.toActionItemView(applicationDetail, isPrimary(applicationDetail, actionItem)))
        .sorted(Comparator.comparing(ActionItemView::displayOrder))
        .toList();
  }

  public boolean userCanUseAnyAction(
      LicenceContinuationApplicationDetail applicationDetail,
      ServiceUserDetail user,
      Collection<LicenceContinuationActionItem> actionItems
  ) {
    return CollectionUtils.containsAny(getAvailableActions(applicationDetail, user), actionItems);
  }

  private Set<LicenceContinuationActionItem> getAvailableActions(
      LicenceContinuationApplicationDetail applicationDetail,
      ServiceUserDetail user
  ) {
    var userRoles = teamQueryService.getTeamRolesForUser(user.wuaId()).stream()
        .map(TeamRole::getRole)
        .collect(Collectors.toSet());

    var hasLaterVersion = SingletonSupplier.of(() -> hasLaterVersion(applicationDetail));
    var hasOpenFurtherInformationRequest = SingletonSupplier.of(() -> furtherInformationRequestService
        .hasOpenRequest(applicationDetail.getLicenceContinuationApplication().getId()));

    return EnumSet.allOf(LicenceContinuationActionItem.class).stream()
        .filter(STATUS_TO_ACTIONS.getOrDefault(applicationDetail.getStatus(), Set.of())::contains)
        .filter(action -> CollectionUtils.containsAny(ACTIONS_TO_ROLES.get(action).apply(applicationDetail), userRoles))
        .filter(action -> ACTIONS_ALLOWED_WHEN_DRAFT_UPDATE_OPEN.contains(action) || !hasLaterVersion.get())
        .filter(action -> action != LicenceContinuationActionItem.REQUEST_UPDATE
            || !hasOpenFurtherInformationRequest.get())
        .collect(Collectors.toCollection(() -> EnumSet.noneOf(LicenceContinuationActionItem.class)));
  }

  private static Set<Role> continuationReviewerRoles(LicenceContinuationApplicationDetail applicationDetail) {
    return StreamUtil.toSet(ContinuationReviewerRoles.getRequiredRoleForLicenceType(applicationDetail.getLicence().getType()));
  }

  private boolean hasLaterVersion(LicenceContinuationApplicationDetail applicationDetail) {
    return detailRepository.existsByApplicationAndVersionNumberGreaterThanAndStatusNot(
        applicationDetail.getLicenceContinuationApplication(),
        applicationDetail.getVersionNumber(),
        ApplicationStatus.DELETED
    );
  }

  private static boolean isPrimary(
      LicenceContinuationApplicationDetail applicationDetail,
      LicenceContinuationActionItem actionItem
  ) {
    return ACTIONS_TO_PRIMARY_PREDICATES.getOrDefault(actionItem, detail -> false)
        .test(applicationDetail);
  }
}
