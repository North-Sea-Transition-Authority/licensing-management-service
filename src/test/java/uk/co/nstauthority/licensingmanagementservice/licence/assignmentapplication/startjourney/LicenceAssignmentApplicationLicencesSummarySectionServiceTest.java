package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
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

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationLicencesSummarySectionServiceTest {

  private static final LicenceType LICENCE_TYPE = LicenceType.SEAWARD_PRODUCTION;

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  private final Licence firstLicence = LicenceTestUtil.builder()
      .withId(1)
      .withLicenceType(LICENCE_TYPE)
      .withLicenceReference("P1")
      .build();

  private final Licence secondLicence = LicenceTestUtil.builder()
      .withId(2)
      .withLicenceType(LICENCE_TYPE)
      .withLicenceReference("P2")
      .build();

  private final LicenceAssignmentApplicationLicence firstApplicationLicence = applicationLicence(firstLicence);

  private final LicenceAssignmentApplicationLicence secondApplicationLicence = applicationLicence(secondLicence);

  @Mock
  private LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  @InjectMocks
  private LicenceAssignmentApplicationLicencesSummarySectionService licenceAssignmentApplicationLicencesSummarySectionService;

  @Test
  void getSummarySection_whenNoLicences_thenNoneAddedAndNoLicenceCards() {
    when(licenceAssignmentApplicationService.getLicences(detail)).thenReturn(List.of());

    var result = licenceAssignmentApplicationLicencesSummarySectionService.getSummarySection(detail, null);

    assertThat(result).isEqualTo(section(List.of(licencesCard("None added"))));
  }

  @Test
  void getSummarySection_whenLicencesWithoutChanges_thenNoneSelected() {
    when(licenceAssignmentApplicationService.getLicences(detail))
        .thenReturn(List.of(firstApplicationLicence, secondApplicationLicence));

    var result = licenceAssignmentApplicationLicencesSummarySectionService.getSummarySection(detail, null);

    assertThat(result).isEqualTo(section(List.of(
        licencesCard(List.of("P1", "P2")),
        licenceChangesCard(firstLicence, "None selected"),
        licenceChangesCard(secondLicence, "None selected")
    )));
  }

  @Test
  void getSummarySection_whenLicencesWithChanges_thenChangesListed() {
    when(licenceAssignmentApplicationService.getLicences(detail))
        .thenReturn(List.of(firstApplicationLicence, secondApplicationLicence));
    when(licenceAssignmentApplicationService.getChangeTypesByApplicationLicenceId(detail))
        .thenReturn(Map.of(
            firstApplicationLicence.getId(), List.of(AddPositionChangeType.ADMINISTRATOR, AddPositionChangeType.LICENSEE),
            secondApplicationLicence.getId(), List.of(AddPositionChangeType.LICENSEE)
        ));

    var result = licenceAssignmentApplicationLicencesSummarySectionService.getSummarySection(detail, null);

    assertThat(result).isEqualTo(section(List.of(
        licencesCard(List.of("P1", "P2")),
        licenceChangesCard(firstLicence, List.of("Licence administrator", "Licensee")),
        licenceChangesCard(secondLicence, List.of("Licensee"))
    )));
  }

  private Optional<SummarySection> section(List<SummaryCard> cards) {
    return Optional.of(new SummarySection(
        20,
        List.of(SummaryItem.withCards("Licences and changes", cards)),
        SummarySectionDisplay.INLINE
    ));
  }

  private SummaryCard licencesCard(Object licences) {
    return SummaryCard.simpleSummaryCardWithHeading(
            "Licences on this application",
            SummaryDataView.newBuilder().addStringValue("Licences", licences).build()
        )
        .withAction(new SummaryCardAction(
            LicenceAssignmentApplicationLicencesSummarySectionService.CHANGE,
            ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class).render(detail))
        ));
  }

  private SummaryCard licenceChangesCard(Licence licence, Object changes) {
    return SummaryCard.simpleSummaryCardWithHeading(
            licence.getLicenceReference(),
            SummaryDataView.newBuilder().addStringValue("Changes", changes).build()
        )
        .withAction(new SummaryCardAction(
            LicenceAssignmentApplicationLicencesSummarySectionService.CHANGE,
            ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
                .renderSelectChanges(detail, licence))
        ));
  }

  private static LicenceAssignmentApplicationLicence applicationLicence(Licence licence) {
    var applicationLicence = new LicenceAssignmentApplicationLicence();
    applicationLicence.setId(UUID.randomUUID());
    applicationLicence.setLicence(licence);
    return applicationLicence;
  }
}
