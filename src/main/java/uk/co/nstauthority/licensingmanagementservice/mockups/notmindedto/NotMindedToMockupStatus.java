package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.util.Arrays;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;

/**
 * The application states the not minded to mockup can show. The send not minded to letter action is available until
 * the draft final decision has been started.
 */
enum NotMindedToMockupStatus {
  SUBMITTED("submitted", ApplicationStatus.SUBMITTED, true),
  DSP_UPLOADED("dsp-uploaded", ApplicationStatus.DSP_UPLOADED, true),
  DRAFT_DECISION("draft-decision", ApplicationStatus.DRAFT_DECISION, false);

  private final String slug;
  private final ApplicationStatus applicationStatus;
  private final boolean notMindedToAvailable;

  NotMindedToMockupStatus(String slug, ApplicationStatus applicationStatus, boolean notMindedToAvailable) {
    this.slug = slug;
    this.applicationStatus = applicationStatus;
    this.notMindedToAvailable = notMindedToAvailable;
  }

  String slug() {
    return slug;
  }

  ApplicationStatus applicationStatus() {
    return applicationStatus;
  }

  boolean notMindedToAvailable() {
    return notMindedToAvailable;
  }

  static NotMindedToMockupStatus fromSlug(String slug) {
    return Arrays.stream(values())
        .filter(status -> status.slug.equals(slug))
        .findFirst()
        .orElse(SUBMITTED);
  }
}
