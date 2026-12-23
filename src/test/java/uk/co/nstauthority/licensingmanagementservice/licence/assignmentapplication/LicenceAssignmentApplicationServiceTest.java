package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationServiceTest {

  private static final Instant NOW = Instant.parse("2026-11-27T10:00:00Z");

  @Mock
  private LicenceAssignmentApplicationRepository licenceAssignmentApplicationRepository;

  @Mock
  private LicenceAssignmentApplicationDetailRepository licenceAssignmentApplicationDetailRepository;

  @Mock
  private LicenceAssignmentApplicationLicenceRepository licenceAssignmentApplicationLicenceRepository;

  @Mock
  private LicenceAssignmentApplicationChangeRepository licenceAssignmentApplicationChangeRepository;

  @Captor
  private ArgumentCaptor<List<LicenceAssignmentApplicationLicence>> applicationLicencesCaptor;

  @Captor
  private ArgumentCaptor<List<LicenceAssignmentApplicationChange>> changesCaptor;

  private LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail();

  @BeforeEach
  void setUp() {
    licenceAssignmentApplicationService = new LicenceAssignmentApplicationService(
        licenceAssignmentApplicationRepository,
        licenceAssignmentApplicationDetailRepository,
        licenceAssignmentApplicationLicenceRepository,
        licenceAssignmentApplicationChangeRepository,
        Clock.fixed(NOW, ZoneId.of("UTC"))
    );
  }

  @Test
  void createDraft() {
    var user = ServiceUserDetailTestUtil.newBuilder().build();
    var application = new LicenceAssignmentApplication();
    when(licenceAssignmentApplicationRepository.save(any(LicenceAssignmentApplication.class))).thenReturn(application);
    when(licenceAssignmentApplicationDetailRepository.save(any(LicenceAssignmentApplicationDetail.class)))
        .then(returnsFirstArg());

    var result = licenceAssignmentApplicationService.createDraft(
        LicenceType.SEAWARD_PRODUCTION,
        10,
        "My reference",
        LocalDate.of(2027, Month.MARCH, 1),
        user
    );

    var expected = new LicenceAssignmentApplicationDetail();
    expected.setLicenceAssignmentApplication(application);
    expected.setVersionNumber(1);
    expected.setStatus(ApplicationStatus.DRAFT);
    expected.setCreatedDatetime(NOW);
    expected.setCreatedByWuaId(user.wuaId());
    expected.setResponsibleOrganisationUnitId(10);
    expected.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    expected.setApplicantReference("My reference");
    expected.setPlannedDate(LocalDate.of(2027, Month.MARCH, 1));
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void deleteDraft() {
    detail.setStatus(ApplicationStatus.DRAFT);

    licenceAssignmentApplicationService.deleteDraft(detail);

    verify(licenceAssignmentApplicationDetailRepository).save(detail);
    assertThat(detail.getStatus()).isEqualTo(ApplicationStatus.DELETED);
  }

  @Test
  void submit() {
    var user = ServiceUserDetailTestUtil.newBuilder().build();
    var application = new LicenceAssignmentApplication();
    detail.setLicenceAssignmentApplication(application);
    detail.setStatus(ApplicationStatus.DRAFT);
    when(licenceAssignmentApplicationDetailRepository.countByVersionNumberAndSubmittedDatetimeBetween(
        1,
        Instant.parse("2026-01-01T00:00:00Z"),
        Instant.parse("2026-12-31T23:59:59.999999999Z")
    )).thenReturn(4);

    var result = licenceAssignmentApplicationService.submit(detail, user);

    var expectedApplication = new LicenceAssignmentApplication();
    expectedApplication.setApplicationReference("LAA/2026/5");
    var expectedDetail = new LicenceAssignmentApplicationDetail();
    expectedDetail.setLicenceAssignmentApplication(expectedApplication);
    expectedDetail.setStatus(ApplicationStatus.SUBMITTED);
    expectedDetail.setSubmittedDatetime(NOW);
    expectedDetail.setSubmittedByWuaId(user.wuaId());
    assertThat(result).usingRecursiveComparison().isEqualTo(expectedApplication);
    assertThat(detail).usingRecursiveComparison().isEqualTo(expectedDetail);
    verify(licenceAssignmentApplicationRepository).save(application);
    verify(licenceAssignmentApplicationDetailRepository).save(detail);
  }

  @Test
  void setSupportingInformation() {
    licenceAssignmentApplicationService.setSupportingInformation(detail, true, "Some information");

    verify(licenceAssignmentApplicationDetailRepository).save(detail);
    assertThat(detail.getHasSupportingDocuments()).isTrue();
    assertThat(detail.getAdditionalInformation()).isEqualTo("Some information");
  }

  @Test
  void saveDetail() {
    licenceAssignmentApplicationService.saveDetail(detail);

    verify(licenceAssignmentApplicationDetailRepository).save(detail);
  }

  @Test
  void setLicences_whenSelectionChanges_thenRemovedLicencesAndTheirChangesAreDeletedAndOrderFollowsSelection() {
    var removedLicence = licence(1);
    var keptLicence = licence(2);
    var addedLicence = licence(3);
    var removedApplicationLicence = applicationLicence(removedLicence, 1);
    var keptApplicationLicence = applicationLicence(keptLicence, 2);
    var removedChange = new LicenceAssignmentApplicationChange(
        removedApplicationLicence,
        AddPositionChangeType.LICENSEE
    );
    when(licenceAssignmentApplicationLicenceRepository.findAllByApplicationDetailOrderByDisplayOrder(detail))
        .thenReturn(List.of(removedApplicationLicence, keptApplicationLicence));
    when(licenceAssignmentApplicationChangeRepository.findAllByApplicationLicenceIn(List.of(removedApplicationLicence)))
        .thenReturn(List.of(removedChange));

    licenceAssignmentApplicationService.setLicences(detail, List.of(addedLicence, keptLicence, addedLicence));

    verify(licenceAssignmentApplicationChangeRepository).deleteAll(List.of(removedChange));
    verify(licenceAssignmentApplicationLicenceRepository).deleteAll(List.of(removedApplicationLicence));
    verify(licenceAssignmentApplicationLicenceRepository).saveAll(applicationLicencesCaptor.capture());
    assertThat(applicationLicencesCaptor.getValue())
        .usingRecursiveFieldByFieldElementComparator()
        .containsExactly(applicationLicence(addedLicence, 1), applicationLicence(keptLicence, 2));
    assertThat(applicationLicencesCaptor.getValue().get(1)).isSameAs(keptApplicationLicence);
  }

  @Test
  void setChangeTypes_whenSelectionChanges_thenUnselectedAreDeletedAndOnlyNewOnesAreAdded() {
    var applicationLicence = applicationLicence(licence(1), 1);
    var administratorChange = new LicenceAssignmentApplicationChange(
        applicationLicence,
        AddPositionChangeType.ADMINISTRATOR
    );
    var licenseeChange = new LicenceAssignmentApplicationChange(applicationLicence, AddPositionChangeType.LICENSEE);
    when(licenceAssignmentApplicationChangeRepository.findAllByApplicationLicence(applicationLicence))
        .thenReturn(List.of(administratorChange, licenseeChange));

    licenceAssignmentApplicationService.setChangeTypes(
        applicationLicence,
        List.of(AddPositionChangeType.LICENSEE, AddPositionChangeType.FIELD_OPERATOR)
    );

    verify(licenceAssignmentApplicationChangeRepository).deleteAll(List.of(administratorChange));
    verify(licenceAssignmentApplicationChangeRepository).saveAll(changesCaptor.capture());
    assertThat(changesCaptor.getValue())
        .usingRecursiveFieldByFieldElementComparator()
        .containsExactly(new LicenceAssignmentApplicationChange(
            applicationLicence,
            AddPositionChangeType.FIELD_OPERATOR
        ));
  }

  @Test
  void getChangeTypesForLicence_whenSavedChangeTypeNotOfferedForLicenceType_thenIgnoredAndRestInDisplayOrder() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    var applicationLicence = applicationLicence(licence(1), 1);
    when(licenceAssignmentApplicationChangeRepository.findAllByApplicationLicence(applicationLicence))
        .thenReturn(List.of(
            new LicenceAssignmentApplicationChange(applicationLicence, AddPositionChangeType.LICENSEE),
            new LicenceAssignmentApplicationChange(applicationLicence, AddPositionChangeType.STORAGE_OPERATOR),
            new LicenceAssignmentApplicationChange(applicationLicence, AddPositionChangeType.ADMINISTRATOR)
        ));

    var result = licenceAssignmentApplicationService.getChangeTypesForLicence(applicationLicence);

    assertThat(result).containsExactly(AddPositionChangeType.ADMINISTRATOR, AddPositionChangeType.LICENSEE);
  }

  @Test
  void getChangeTypesForApplication_whenChangeTypeNotOfferedForLicenceType_thenIgnored() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    var firstApplicationLicence = applicationLicence(licence(1), 1);
    var secondApplicationLicence = applicationLicence(licence(2), 2);
    when(licenceAssignmentApplicationChangeRepository.findAllByApplicationLicence_ApplicationDetail(detail))
        .thenReturn(List.of(
            new LicenceAssignmentApplicationChange(firstApplicationLicence, AddPositionChangeType.LICENSEE),
            new LicenceAssignmentApplicationChange(firstApplicationLicence, AddPositionChangeType.STORAGE_OPERATOR),
            new LicenceAssignmentApplicationChange(secondApplicationLicence, AddPositionChangeType.ADMINISTRATOR)
        ));

    var result = licenceAssignmentApplicationService.getChangeTypesForApplication(detail);

    assertThat(result).containsExactly(AddPositionChangeType.LICENSEE, AddPositionChangeType.ADMINISTRATOR);
  }

  @Test
  void getChangeTypesByApplicationLicenceId_whenChangesOnSeveralLicences_thenGroupedWithUnofferedIgnoredAndRestInDisplayOrder() {
    detail.setLicenceType(LicenceType.SEAWARD_PRODUCTION);
    var firstApplicationLicence = applicationLicence(licence(1), 1);
    firstApplicationLicence.setId(UUID.randomUUID());
    var secondApplicationLicence = applicationLicence(licence(2), 2);
    secondApplicationLicence.setId(UUID.randomUUID());
    when(licenceAssignmentApplicationChangeRepository.findAllByApplicationLicence_ApplicationDetail(detail))
        .thenReturn(List.of(
            new LicenceAssignmentApplicationChange(firstApplicationLicence, AddPositionChangeType.LICENSEE),
            new LicenceAssignmentApplicationChange(firstApplicationLicence, AddPositionChangeType.STORAGE_OPERATOR),
            new LicenceAssignmentApplicationChange(firstApplicationLicence, AddPositionChangeType.ADMINISTRATOR),
            new LicenceAssignmentApplicationChange(secondApplicationLicence, AddPositionChangeType.LICENSEE)
        ));

    var result = licenceAssignmentApplicationService.getChangeTypesByApplicationLicenceId(detail);

    assertThat(result).isEqualTo(Map.of(
        firstApplicationLicence.getId(), List.of(AddPositionChangeType.ADMINISTRATOR, AddPositionChangeType.LICENSEE),
        secondApplicationLicence.getId(), List.of(AddPositionChangeType.LICENSEE)
    ));
  }

  private Licence licence(int id) {
    return LicenceTestUtil.builder()
        .withId(id)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .build();
  }

  private LicenceAssignmentApplicationLicence applicationLicence(Licence licence, int displayOrder) {
    var applicationLicence = new LicenceAssignmentApplicationLicence(detail, licence);
    applicationLicence.setDisplayOrder(displayOrder);
    return applicationLicence;
  }
}
