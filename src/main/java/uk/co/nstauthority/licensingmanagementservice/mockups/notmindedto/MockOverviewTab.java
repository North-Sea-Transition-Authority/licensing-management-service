package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

/**
 * Stand-in for {@code OverviewTab} with the same methods the case processing tabs macro calls, so the not minded to
 * overview can show a "Letters" tab without changing the real enum.
 */
public record MockOverviewTab(String label, String value, String anchor) {

  static final MockOverviewTab OVERVIEW = new MockOverviewTab("Overview", "overview", "overview");

  static final MockOverviewTab LETTERS = new MockOverviewTab("Letters", "letters", "letters");

  static final MockOverviewTab CASE_EVENTS = new MockOverviewTab("Case events", "case-events", "case-events");
}
