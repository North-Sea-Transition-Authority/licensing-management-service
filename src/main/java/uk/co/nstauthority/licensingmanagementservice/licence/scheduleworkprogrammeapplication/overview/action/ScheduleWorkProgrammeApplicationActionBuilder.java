package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action;

import java.util.Arrays;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import org.apache.commons.collections4.CollectionUtils;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;

public class ScheduleWorkProgrammeApplicationActionBuilder {

  static RegisterAnAction newBuilder() {
    return new Builder();
  }

  static class Builder implements SetRolesForAnAction, SetStatusForAnAction, RegisterAnAction {
    public final Map<ApplicationStatus, Set<ScheduleWorkProgrammeApplicationActionItem>> statusMap =
        new EnumMap<>(ApplicationStatus.class);
    public final Map<ScheduleWorkProgrammeApplicationActionItem,
        Function<ScheduleWorkProgrammeApplicationDetail, Set<Role>>> roleMap =
        new EnumMap<>(ScheduleWorkProgrammeApplicationActionItem.class);
    public final Map<ScheduleWorkProgrammeApplicationActionItem,
        Function<ScheduleWorkProgrammeApplicationDetail, Long>> userGrantPredicateMap =
        new EnumMap<>(ScheduleWorkProgrammeApplicationActionItem.class);
    private final Deque<ScheduleWorkProgrammeApplicationActionItem> actionItems = new LinkedList<>();
    public final Set<ScheduleWorkProgrammeApplicationActionItem> draftUpdateOpenActions =
        EnumSet.noneOf(ScheduleWorkProgrammeApplicationActionItem.class);
    public final Map<ScheduleWorkProgrammeApplicationActionItem,
        BiPredicate<ScheduleWorkProgrammeApplicationDetail, Set<Role>>> primaryActionPredicateMap
        = new EnumMap<>(ScheduleWorkProgrammeApplicationActionItem.class);
    public final Map<ScheduleWorkProgrammeApplicationActionItem,
        Predicate<ScheduleWorkProgrammeApplicationDetail>> availabilityPredicateMap
        = new EnumMap<>(ScheduleWorkProgrammeApplicationActionItem.class);

    private Builder() {
    }

    @Override
    public SetStatusForAnAction registerAction(ScheduleWorkProgrammeApplicationActionItem actionItem) {
      if (actionItems.contains(actionItem)) {
        throw new IllegalStateException("You cannot register %s as it has already been registered".formatted(actionItem));
      }

      this.actionItems.push(actionItem);
      return this;
    }

    @Override
    public RegisterAnAction requiresAnyRoleFrom(Function<ScheduleWorkProgrammeApplicationDetail, Set<Role>> roleResolver) {
      roleMap.put(actionItems.peek(), roleResolver);
      return this;
    }

    @Override
    public SetRolesForAnAction requiresAnyStatusFrom(ApplicationStatus... statuses) {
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
    public RegisterAnAction orGrantedToUser(
        Function<ScheduleWorkProgrammeApplicationDetail, Long> userExtractor) {
      userGrantPredicateMap.put(actionItems.peek(), userExtractor);
      return this;
    }

    @Override
    public SetRolesForAnAction requiresAnyStatus() {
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
    public RegisterAnAction isPrimaryButton(BiPredicate<ScheduleWorkProgrammeApplicationDetail, Set<Role>> condition) {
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
    public RegisterAnAction onlyWhen(Predicate<ScheduleWorkProgrammeApplicationDetail> condition) {
      availabilityPredicateMap.put(actionItems.peek(), condition);
      return this;
    }

    @Override
    public RegisterAnAction isPrimaryButton(boolean isPrimary) {
      return isPrimaryButton((detail, userRoles) -> isPrimary);
    }

    @Override
    public Builder build() {
      var missingActions = CollectionUtils.disjunction(
          actionItems,
          Arrays.stream(ScheduleWorkProgrammeApplicationActionItem.values()).toList()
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

  interface SetStatusForAnAction {
    SetRolesForAnAction requiresAnyStatusFrom(ApplicationStatus... statuses);

    SetRolesForAnAction requiresAnyStatus();
  }

  interface SetRolesForAnAction {
    RegisterAnAction requiresAnyRoleFrom(Function<ScheduleWorkProgrammeApplicationDetail, Set<Role>> roleResolver);
  }

  interface RegisterAnAction {
    SetStatusForAnAction registerAction(ScheduleWorkProgrammeApplicationActionItem actionItem);

    RegisterAnAction isPrimaryButton(BiPredicate<ScheduleWorkProgrammeApplicationDetail, Set<Role>> condition);

    RegisterAnAction isPrimaryButton(boolean isPrimary);

    RegisterAnAction onlyWhen(Predicate<ScheduleWorkProgrammeApplicationDetail> condition);

    RegisterAnAction allowWhenDraftUpdateOpen(boolean allowWhenDraftUpdateOpen);

    RegisterAnAction orGrantedToUser(Function<ScheduleWorkProgrammeApplicationDetail, Long> userExtractor);

    Builder build();
  }
}
