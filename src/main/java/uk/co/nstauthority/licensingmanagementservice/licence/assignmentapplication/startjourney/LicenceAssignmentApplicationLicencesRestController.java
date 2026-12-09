package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplication;
import uk.co.nstauthority.licensingmanagementservice.fds.searchselector.RestSearchResult;
import uk.co.nstauthority.licensingmanagementservice.fds.searchselector.SearchSelectorService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;

@RestController
@RequestMapping("/api/licence-assignment-application/{licenceAssignmentApplicationDetailId}/licences")
@InvokingUserCanStartApplication
public class LicenceAssignmentApplicationLicencesRestController {

  private final LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;
  private final SearchSelectorService searchSelectorService;

  LicenceAssignmentApplicationLicencesRestController(
      LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService,
      SearchSelectorService searchSelectorService
  ) {
    this.licenceAssignmentApplicationStartJourneyService = licenceAssignmentApplicationStartJourneyService;
    this.searchSelectorService = searchSelectorService;
  }

  @GetMapping("/search")
  RestSearchResult searchLicences(
      LicenceAssignmentApplicationDetail detail,
      @RequestParam("term") String term
  ) {
    licenceAssignmentApplicationStartJourneyService.verifyDraftCanBeEditedOrThrow(detail);

    return searchSelectorService.search(
        term,
        searchTerm -> licenceAssignmentApplicationStartJourneyService.searchLicences(detail, searchTerm)
    );
  }

}
