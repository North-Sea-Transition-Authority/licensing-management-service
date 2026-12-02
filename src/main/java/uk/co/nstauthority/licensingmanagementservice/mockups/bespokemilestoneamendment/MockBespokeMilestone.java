package uk.co.nstauthority.licensingmanagementservice.mockups.bespokemilestoneamendment;

import java.util.List;
import java.util.Optional;

/**
 * A bespoke milestone on the mocked licence schedule. Whether it is linked to a relative date decides which questions
 * the amendment details page asks, as it does for work programme activities.
 */
public record MockBespokeMilestone(
    String id,
    String category,
    String description,
    String dueDate,
    boolean linkedToRelativeDate
) {

  static final MockBespokeMilestone CONCEPT_SELECT = new MockBespokeMilestone(
      "1",
      "Concept select",
      "Select a development concept for the 21/10-3 discovery and share the supporting evaluation with the NSTA.",
      "1 July 2027",
      true
  );

  static final MockBespokeMilestone FIELD_DEVELOPMENT_PLAN_SUBMISSION = new MockBespokeMilestone(
      "2",
      "Field development plan submission",
      "Submit a field development plan for the 21/10-3 discovery to the NSTA for approval.",
      "1 January 2028",
      false
  );

  static final MockBespokeMilestone EXPORT_ROUTE_AGREEMENT = new MockBespokeMilestone(
      "3",
      "Export route agreement",
      "Agree heads of terms for an export route with the owner of the host facility.",
      "1 January 2028",
      false
  );

  static List<MockBespokeMilestone> all() {
    return List.of(CONCEPT_SELECT, FIELD_DEVELOPMENT_PLAN_SUBMISSION, EXPORT_ROUTE_AGREEMENT);
  }

  static Optional<MockBespokeMilestone> findById(String id) {
    return all().stream()
        .filter(milestone -> milestone.id().equals(id))
        .findFirst();
  }

  /**
   * Matches the label {@code WorkProgrammeActivityService.getCategoryWithDueDate} produces for work programme
   * activities.
   */
  public String categoryWithDueDate() {
    return "%s (Due date %s)".formatted(category, dueDate);
  }
}
