package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.summary.UploadedFileView;

/**
 * Sample data shared by the not minded to mockups, so the letter, the industry response and the NSTA case events all
 * describe the same not minded to letter and response.
 */
final class NotMindedToMockupData {

  static final String APPLICATION_REFERENCE = "LMS/EAA/2026/14/1";

  static final String DEADLINE_DATE = "15 January 2027";

  static final String SENT_BY = "Jordan Smith (jordan.smith@example.com)";

  static final Instant SENT_INSTANT = Instant.parse("2026-12-01T14:05:00Z");

  /**
   * Formatted the same way as the date on existing case events.
   */
  static final String SENT_DATE_TIME = DateFormatUtil.convertToDisplayTextWithTime(SENT_INSTANT);

  static final String RESPONDER = "Alex Taylor (alex.taylor@example.com)";

  static final Instant RESPONSE_INSTANT = Instant.parse("2027-01-08T11:20:00Z");

  static final String RESPONSE_DATE_TIME = DateFormatUtil.convertToDisplayTextWithTime(RESPONSE_INSTANT);

  static final String RESPONSE_DETAILS =
      "A rig has now been contracted to drill the appraisal well in the second quarter of 2027, which needs the " +
          "extended Phase C to complete. We commit to drilling the well during the extension, and have attached the " +
          "rig contract summary and the seismic interpretation supporting the well location.";

  private NotMindedToMockupData() {
  }

  /**
   * The not minded to letter. A letter generated from the template links to the generated letter; approach 2's
   * uploaded letter has nothing to link to in the mockup.
   */
  static UploadedFileView letterFile(NotMindedToApproach approach) {
    var downloadUrl = approach.generatesLetter()
        ? approach.baseUrl() + "/letter"
        : "#";
    return file("Not minded to letter - %s.pdf".formatted(APPLICATION_REFERENCE.replace('/', '-')), "48 KB",
        downloadUrl);
  }

  static List<UploadedFileView> supportingDocuments() {
    return List.of(
        file("Rig contract summary.pdf", "212 KB", "#"),
        file("Seismic interpretation summary.pdf", "1.4 MB", "#")
    );
  }

  static UploadedFileView file(String name, String size, String downloadUrl) {
    return new UploadedFileView(UUID.randomUUID().toString(), name, size, null, null, downloadUrl);
  }
}
