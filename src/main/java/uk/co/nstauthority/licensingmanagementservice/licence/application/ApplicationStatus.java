package uk.co.nstauthority.licensingmanagementservice.licence.application;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;

public enum ApplicationStatus implements Displayable {
  DRAFT("Draft", true, false),
  DELETED("Deleted", false, false),
  SUBMITTED("Submitted", true, false),
  DSP_UPLOADED("DSP uploaded", true, true),
  DRAFT_DECISION("Draft decision", true, true),
  ISSUE_DECISION("Issue decision", true, true),
  COMPLETE("Complete", true, false),
  WITHDRAWN("Withdrawn", true, false);

  private final String displayName;
  private final boolean searchable;
  private final boolean regulatorOnly;

  ApplicationStatus(String displayName, boolean searchable, boolean regulatorOnly) {
    this.displayName = displayName;
    this.searchable = searchable;
    this.regulatorOnly = regulatorOnly;
  }

  @Override
  public String getDisplayName() {
    return displayName;
  }

  public boolean isSearchable() {
    return searchable;
  }

  public boolean isRegulatorOnly() {
    return regulatorOnly;
  }

  /**
   * Regulator-only statuses are shown to non-regulator users as {@link #SUBMITTED}.
   */
  public String getDisplayNameForUser(boolean isRegulator) {
    return getDisplayStatusForUser(isRegulator).getDisplayName();
  }

  /**
   * The status a user is shown for this status, used both for display and for matching status filters.
   */
  public ApplicationStatus getDisplayStatusForUser(boolean isRegulator) {
    return regulatorOnly && !isRegulator ? SUBMITTED : this;
  }

  public static Set<ApplicationStatus> getSearchableStatuses() {
    return Arrays.stream(values())
        .filter(ApplicationStatus::isSearchable)
        .collect(Collectors.toUnmodifiableSet());
  }

  public static Set<ApplicationStatus> getSearchableStatuses(boolean isRegulator) {
    return getSearchableStatuses().stream()
        .filter(status -> isRegulator || !status.isRegulatorOnly())
        .collect(Collectors.toUnmodifiableSet());
  }
}
