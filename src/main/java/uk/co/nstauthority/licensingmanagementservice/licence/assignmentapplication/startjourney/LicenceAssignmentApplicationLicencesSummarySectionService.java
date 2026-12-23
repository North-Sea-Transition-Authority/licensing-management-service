package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationLicence;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCardAction;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySection;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionDisplay;
import uk.co.nstauthority.licensingmanagementservice.summary.SummarySectionService;

@Service
class LicenceAssignmentApplicationLicencesSummarySectionService
    implements SummarySectionService<LicenceAssignmentApplicationDetail> {

  static final String CHANGE = "Change";

  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  LicenceAssignmentApplicationLicencesSummarySectionService(
      LicenceAssignmentApplicationService licenceAssignmentApplicationService
  ) {
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
  }

  @Override
  public Optional<SummarySection> getSummarySection(LicenceAssignmentApplicationDetail detail, ServiceUserDetail user) {
    var applicationLicences = licenceAssignmentApplicationService.getLicences(detail);
    var changeTypesByApplicationLicenceId = licenceAssignmentApplicationService.getChangeTypesByApplicationLicenceId(detail);

    var cards = new ArrayList<SummaryCard>();
    cards.add(getLicencesCard(detail, applicationLicences));
    applicationLicences.forEach(applicationLicence -> cards.add(getLicenceChangesCard(
        detail,
        applicationLicence,
        changeTypesByApplicationLicenceId.getOrDefault(applicationLicence.getId(), Collections.emptyList())
    )));

    var item = SummaryItem.withCards("Licences and changes", cards);
    return Optional.of(new SummarySection(20, List.of(item), SummarySectionDisplay.INLINE));
  }

  private SummaryCard getLicencesCard(
      LicenceAssignmentApplicationDetail detail,
      List<LicenceAssignmentApplicationLicence> applicationLicences
  ) {
    var licenceReferences = applicationLicences.stream()
        .map(applicationLicence -> applicationLicence.getLicence().getLicenceReference())
        .toList();
    var summaryData = SummaryDataView.newBuilder()
        .addStringValue("Licences", licenceReferences.isEmpty() ? "None added" : licenceReferences)
        .build();
    return SummaryCard.simpleSummaryCardWithHeading("Licences on this application", summaryData)
        .withAction(new SummaryCardAction(
            CHANGE,
            ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class).render(detail))
        ));
  }

  private SummaryCard getLicenceChangesCard(
      LicenceAssignmentApplicationDetail detail,
      LicenceAssignmentApplicationLicence applicationLicence,
      List<AddPositionChangeType> changeTypes
  ) {
    var licence = applicationLicence.getLicence();
    var summaryData = SummaryDataView.newBuilder()
        .addStringValue("Changes", changeTypes.isEmpty() ? "None selected" : changeTypes)
        .build();
    return SummaryCard.simpleSummaryCardWithHeading(licence.getLicenceReference(), summaryData)
        .withAction(new SummaryCardAction(
            CHANGE,
            ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .renderSelectChanges(detail, licence))
        ));
  }
}
