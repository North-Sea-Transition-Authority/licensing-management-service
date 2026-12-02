package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.util.Arrays;

/**
 * The not minded to approaches, for the pages they share.
 *
 * <ul>
 *   <li>Approach 1 generates a copy of the "Not Minded To Letter" template on the "Not minded to" screen, and the case
 *   manager writes the reasons into the letter itself, as continuation letters are edited.</li>
 *   <li>Approach 2 has the case manager upload a letter they have written.</li>
 * </ul>
 *
 * <p>In both, the reasons only exist in the letter.
 */
enum NotMindedToApproach {
  APPROACH_1("approach-1", "approach 1", true),
  APPROACH_2("approach-2", "approach 2", false);

  private final String slug;
  private final String displayName;
  private final boolean generatesLetter;

  NotMindedToApproach(String slug, String displayName, boolean generatesLetter) {
    this.slug = slug;
    this.displayName = displayName;
    this.generatesLetter = generatesLetter;
  }

  String slug() {
    return slug;
  }

  String displayName() {
    return displayName;
  }

  /**
   * Whether the letter is generated from the template, so the overview has a "Letters" tab and the letter can be
   * viewed in the mockup.
   */
  boolean generatesLetter() {
    return generatesLetter;
  }

  String baseUrl() {
    return "/mockups/not-minded-to/" + slug;
  }

  static NotMindedToApproach fromSlug(String slug) {
    return Arrays.stream(values())
        .filter(approach -> approach.slug.equals(slug))
        .findFirst()
        .orElse(APPROACH_1);
  }
}
