package uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action;

import java.util.Arrays;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import org.apache.commons.collections4.CollectionUtils;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;

public class LicenceContinuationActionBuilder {

  static RegisterAnAction newBuilder() {
    return new Builder();
  }

  static class Builder implements SetRolesForAnAction, SetStatusForAnAction, RegisterAnAction {
    public final Map<ApplicationStatus, Set<LicenceContinuationActionItem>> statusMap =
        new EnumMap<>(ApplicationStatus.class);
    public final Map<LicenceContinuationActionItem, Function<LicenceContinuationApplicationDetail, Set<Role>>> roleMap =
        new EnumMap<>(LicenceContinuationActionItem.class);
    private final Deque<LicenceContinuationActionItem> actionItems = new LinkedList<>();
    public final Set<LicenceContinuationActionItem> draftUpdateOpenActions =
        EnumSet.noneOf(LicenceContinuationActionItem.class);
    public final Map<LicenceContinuationActionItem, Predicate<LicenceContinuationApplicationDetail>> primaryActionPredicateMap =
        new EnumMap<>(LicenceContinuationActionItem.class);

    private Builder() {
    }

    @Override
    public SetRolesForAnAction registerAction(LicenceContinuationActionItem actionItem) {
      if (actionItems.contains(actionItem)) {
        throw new IllegalStateException("You cannot register %s as it has already been registered".formatted(actionItem));
      }

      this.actionItems.push(actionItem);
      return this;
    }

    @Override
    public SetStatusForAnAction requiresAnyRoleFrom(Set<Role> roles) {
      return requiresAnyRoleFrom(detail -> roles);
    }

    @Override
    public SetStatusForAnAction requiresAnyRoleFrom(Function<LicenceContinuationApplicationDetail, Set<Role>> roleResolver) {
      roleMap.put(actionItems.peek(), roleResolver);
      return this;
    }

    @Override
    public RegisterAnAction requiresAnyStatusFrom(ApplicationStatus... statuses) {
      for (ApplicationStatus status : statuses) {
        statusMap.merge(
            status,
            Set.of(Objects.requireNonNull(actionItems.peek())),
            Builder::merge
        );
      }
      return this;
    }

    @Override
    public RegisterAnAction requiresAnyStatus() {
      var statuses = Arrays.stream(ApplicationStatus.values()).toList();
      for (ApplicationStatus status : statuses) {
        statusMap.merge(
            status,
            Set.of(Objects.requireNonNull(actionItems.peek())),
            Builder::merge
        );
      }
      return this;
    }

    @Override
    public RegisterAnAction isPrimaryButton(Predicate<LicenceContinuationApplicationDetail> condition) {
      primaryActionPredicateMap.put(actionItems.peek(), condition);
      return this;
    }

    @Override
    public RegisterAnAction allowWhenDraftUpdateOpen(boolean allowWhenDraftUpdateOpen) {
      if (allowWhenDraftUpdateOpen) {
        draftUpdateOpenActions.add(Objects.requireNonNull(actionItems.peek()));
      }
      return this;
    }

    @Override
    public RegisterAnAction isPrimaryButton(boolean isPrimary) {
      return isPrimaryButton(detail -> isPrimary);
    }

    @Override
    public Builder build() {
      var missingActions = CollectionUtils.disjunction(
          actionItems,
          Arrays.stream(LicenceContinuationActionItem.values()).toList()
      );
      if (!CollectionUtils.isEmpty(missingActions)) {
        throw new IllegalStateException("Missing registration for following actions %s".formatted(missingActions));
      }
      return this;
    }

    private static <T> Set<T> merge(Set<T> a, Set<T> b) {
      var mergedSet = new HashSet<>(a);
      mergedSet.addAll(b);
      return mergedSet;
    }
  }

  interface SetRolesForAnAction {
    SetStatusForAnAction requiresAnyRoleFrom(Set<Role> roles);

    SetStatusForAnAction requiresAnyRoleFrom(Function<LicenceContinuationApplicationDetail, Set<Role>> roleResolver);
  }

  interface SetStatusForAnAction {
    RegisterAnAction requiresAnyStatusFrom(ApplicationStatus... statuses);

    RegisterAnAction requiresAnyStatus();
  }

  interface RegisterAnAction {
    SetRolesForAnAction registerAction(LicenceContinuationActionItem actionItem);

    RegisterAnAction isPrimaryButton(Predicate<LicenceContinuationApplicationDetail> condition);

    RegisterAnAction isPrimaryButton(boolean isPrimary);

    RegisterAnAction allowWhenDraftUpdateOpen(boolean allowWhenDraftUpdateOpen);

    Builder build();
  }
}
