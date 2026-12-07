package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Takes both CSV exports of the interim CS spreadsheet in one multipart request and imports the licences they hold.
 * The files are read in memory and never stored.
 *
 * <p>Sits under {@code /actuator} so it is reached with the actuator API key rather than a SAML login:
 * <pre>
 * curl -H "Authorization: Bearer $LMS_ACTUATOR_API_KEY" \
 *   -F changes=@changes.csv -F caseTracker=@case-tracker.csv \
 *   https://&lt;host&gt;/actuator/carbon-storage-licence-import
 * </pre>
 */
@RestController
@RequestMapping("/actuator/carbon-storage-licence-import")
class CarbonStorageInterimImportController {

  private final CarbonStorageInterimImportService carbonStorageInterimImportService;

  CarbonStorageInterimImportController(CarbonStorageInterimImportService carbonStorageInterimImportService) {
    this.carbonStorageInterimImportService = carbonStorageInterimImportService;
  }

  /**
   * Imports the licences.
   *
   * @param changes     the Changes_CS_Licences export
   * @param caseTracker the Case_Tracker export
   */
  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
  ResponseEntity<CsInterimImportReport> importLicences(
      @RequestPart("changes") MultipartFile changes,
      @RequestPart("caseTracker") MultipartFile caseTracker
  ) throws IOException {
    return ResponseEntity.ok(carbonStorageInterimImportService.importLicences(
        changes.getBytes(),
        caseTracker.getBytes()
    ));
  }

  /**
   * Nothing was written, so the upload can be sent again once the spreadsheet is fixed.
   */
  @ExceptionHandler(CsInterimImportException.class)
  ResponseEntity<CsInterimImportErrors> handleImportException(CsInterimImportException exception) {
    return ResponseEntity.unprocessableContent().body(new CsInterimImportErrors(exception.getErrors()));
  }
}
