package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.util.Arrays;

/**
 * How far the not minded to process has got on the NSTA's application overview: no letter sent, letter sent, or a
 * response received from industry.
 */
enum NotMindedToMockupProgress {
  NOT_SENT("not-sent", "Not sent"),
  LETTER_SENT("letter-sent", "Letter sent"),
  RESPONSE_RECEIVED("response-received", "Response received");

  private final String slug;
  private final String displayName;

  NotMindedToMockupProgress(String slug, String displayName) {
    this.slug = slug;
    this.displayName = displayName;
  }

  String slug() {
    return slug;
  }

  String displayName() {
    return displayName;
  }

  boolean letterSent() {
    return this != NOT_SENT;
  }

  boolean responseReceived() {
    return this == RESPONSE_RECEIVED;
  }

  /**
   * The overview URL has no progress segment before a letter is sent.
   */
  String urlSuffix() {
    return this == NOT_SENT ? "" : "/" + slug;
  }

  static NotMindedToMockupProgress fromSlug(String slug) {
    return Arrays.stream(values())
        .filter(progress -> progress.slug.equals(slug))
        .findFirst()
        .orElse(NOT_SENT);
  }
}
