package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.when;
import static uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim.CsInterimCsvTestUtil.caseTrackerCsv;
import static uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim.CsInterimCsvTestUtil.changeRow;
import static uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim.CsInterimCsvTestUtil.changesCsv;
import static uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim.CsInterimCsvTestUtil.licensee;
import static uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim.CsInterimCsvTestUtil.party;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.Comparator;
import java.util.List;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.LinkedMultiValueMap;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitJson;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceStatusType;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisation;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisationRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicenceCleardownService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.status.LicenceStatusRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransaction;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransactionRepository;
import uk.co.nstauthority.licensingmanagementservice.util.IntegrationTest;

/**
 * The import end to end: both files posted to the endpoint with the actuator API key, written as licences, positions,
 * statuses and licensees. The Energy Portal is mocked.
 */
@IntegrationTest
@ActiveProfiles({"development", "integration-test", "migration"})
@AutoConfigureTestRestTemplate
class CarbonStorageInterimImportIntegrationTest {

  private static final String IMPORT_URL = "/actuator/carbon-storage-licence-import";

  // set by the development profile
  private static final String ACTUATOR_API_KEY = "dev1";

  private static final List<String> LICENCE_REFERENCES = List.of("CS901", "CS902");
  private static final List<String> IMPORTED_CHANGE_IDS = List.of("CS/2020/1/1", "CS/2021/1/1", "CS/2024/1/1");

  private static final String ORGANISATION_A = "00000901";
  private static final String ORGANISATION_B = "00000902";
  private static final String ORGANISATION_C = "SC000903";

  private static final int ORGANISATION_A_ID = 90001;
  private static final int ORGANISATION_B_ID = 90002;
  private static final int ORGANISATION_C_ID = 90003;

  private static final LocalDate CS901_AWARD_DATE = LocalDate.of(2020, Month.JANUARY, 1);
  private static final LocalDate CS902_AWARD_DATE = LocalDate.of(2021, Month.JANUARY, 1);
  private static final LocalDate CHANGE_IN_CONTROL_DATE = LocalDate.of(2024, Month.JUNE, 7);

  @MockitoBean
  private OrganisationUnitQueryService organisationUnitQueryService;

  @Autowired
  private TestRestTemplate testRestTemplate;

  @Autowired
  private TransactionTemplate transactionTemplate;

  @Autowired
  private LicenceRepository licenceRepository;

  @Autowired
  private LicenceService licenceService;

  @Autowired
  private LicencePositionRepository licencePositionRepository;

  @Autowired
  private LicencePositionChangeRepository licencePositionChangeRepository;

  @Autowired
  private LicenceStatusRepository licenceStatusRepository;

  @Autowired
  private LicenceTransactionRepository licenceTransactionRepository;

  @Autowired
  private LicenceResponsibleOrganisationRepository licenceResponsibleOrganisationRepository;

  @Autowired
  private LicenceCleardownService licenceCleardownService;

  @BeforeEach
  void setUp() {
    stubOrganisation(ORGANISATION_A, ORGANISATION_A_ID);
    stubOrganisation(ORGANISATION_B, ORGANISATION_B_ID);
    stubOrganisation(ORGANISATION_C, ORGANISATION_C_ID);
  }

  @AfterEach
  void tearDown() {
    transactionTemplate.executeWithoutResult(status -> {
      var licences = importedLicences();
      licences.forEach(licenceCleardownService::clear);
      licences.forEach(licence -> licenceStatusRepository.deleteAll(licenceStatusRepository.findAllByLicence(licence)));
      licenceResponsibleOrganisationRepository.deleteAll(licenceResponsibleOrganisationRepository.findAllByLicenceIn(licences));
      licenceRepository.deleteAll(licences);
    });
  }

  @Test
  void importLicences_whenLicencesAreNew_thenCreatesTheirPositionsStatusesAndLicensees() {
    var response = importLicences(changes(), caseTracker(), CsInterimImportReport.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    var expectedReport = CsInterimImportReportTestUtil.newBuilder()
        .licencesCreated(2)
        .licencesReplaced(0)
        .transactionsSaved(3)
        .positionsSaved(4)
        .changesSaved(9)
        .skipped("CS901 CS/2025/1/1 (Changes row 5): pending in the Changes file")
        .warnings()
        .build();
    assertThat(response.getBody()).isEqualTo(expectedReport);

    var licences = importedLicences();
    assertThat(licences)
        .extracting(Licence::getLicenceReference, Licence::getType, Licence::getPrefix, Licence::getLicenceNumber)
        .containsExactly(
            tuple("CS901", LicenceType.CARBON_STORAGE, "CS", "901"),
            tuple("CS902", LicenceType.CARBON_STORAGE, "CS", "902")
        );

    var cs901 = licences.getFirst();
    var cs902 = licences.getLast();

    assertThat(positionsOf(cs901)).containsExactly(
        new SavedPosition("CS/2020/1/1", CS901_AWARD_DATE, List.of(
            List.of(licensees(List.of(ORGANISATION_A_ID), List.of())),
            List.of(equity(ORGANISATION_A_ID, "100.00")),
            List.of(explorationOperator(ORGANISATION_A_ID))
        )),
        new SavedPosition("CS/2024/1/1", CHANGE_IN_CONTROL_DATE, List.of(
            List.of(licensees(List.of(ORGANISATION_B_ID), List.of(ORGANISATION_A_ID))),
            List.of(equity(ORGANISATION_A_ID, "0"), equity(ORGANISATION_B_ID, "100.00")),
            List.of(explorationOperator(ORGANISATION_B_ID))
        ))
    );
    assertThat(positionsOf(cs902)).containsExactly(
        new SavedPosition("CS/2021/1/1", CS902_AWARD_DATE, List.of(
            List.of(licensees(List.of(ORGANISATION_B_ID, ORGANISATION_C_ID), List.of())),
            List.of(equity(ORGANISATION_B_ID, "50.00"), equity(ORGANISATION_C_ID, "50.00")),
            List.of(explorationOperator(ORGANISATION_B_ID))
        )),
        new SavedPosition("CS/2024/1/1", CHANGE_IN_CONTROL_DATE, List.of())
    );

    assertThat(licencePositionRepository.findByLicence(cs901).getLast().getLicenceTransaction().getId())
        .as("one change touching two licences is one transaction")
        .isEqualTo(licencePositionRepository.findByLicence(cs902).getLast().getLicenceTransaction().getId());

    assertThat(statusesOf(cs901)).containsExactly(tuple(LicenceStatusType.EXTANT, CS901_AWARD_DATE));
    assertThat(statusesOf(cs902)).containsExactly(tuple(LicenceStatusType.SURRENDERED, CHANGE_IN_CONTROL_DATE));

    assertThat(licenceResponsibleOrganisationRepository.findAllByLicence(cs901))
        .extracting(LicenceResponsibleOrganisation::getResponsibleOrganisationId, LicenceResponsibleOrganisation::getManagedByLms)
        .containsExactly(tuple(ORGANISATION_B_ID, true));
    assertThat(licenceResponsibleOrganisationRepository.findAllByLicence(cs902))
        .extracting(LicenceResponsibleOrganisation::getResponsibleOrganisationId, LicenceResponsibleOrganisation::getManagedByLms)
        .containsExactlyInAnyOrder(tuple(ORGANISATION_B_ID, true), tuple(ORGANISATION_C_ID, true));
  }

  @Test
  void importLicences_whenImportedAgain_thenReplacesWhatTheLicencesHoldAndKeepsTheLicences() {
    importLicences(changes(), caseTracker(), CsInterimImportReport.class);
    var firstImportLicenceIds = importedLicences().stream().map(Licence::getId).toList();
    var firstImportPositionIds = importedLicences().stream()
        .flatMap(licence -> licencePositionRepository.findByLicence(licence).stream())
        .map(LicencePosition::getId)
        .toList();

    var response = importLicences(changes(), caseTracker(), CsInterimImportReport.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody())
        .extracting(CsInterimImportReport::licencesCreated, CsInterimImportReport::licencesReplaced)
        .containsExactly(0, 2);

    var licences = importedLicences();
    assertThat(licences).extracting(Licence::getId).containsExactlyElementsOf(firstImportLicenceIds);

    var positions = licences.stream()
        .flatMap(licence -> licencePositionRepository.findByLicence(licence).stream())
        .toList();
    assertThat(positions).hasSize(4).extracting(LicencePosition::getId).doesNotContainAnyElementsOf(firstImportPositionIds);
    assertThat(licenceTransactionRepository.findAll())
        .extracting(LicenceTransaction::getRegulatorReference)
        .filteredOn(IMPORTED_CHANGE_IDS::contains)
        .containsExactlyInAnyOrderElementsOf(IMPORTED_CHANGE_IDS);

    assertThat(statusesOf(licences.getFirst())).hasSize(1);
  }

  @Test
  void importLicences_whenImportedAgainWithoutTheChangeThatEndedTheLicence_thenTheLicenceIsExtantFromItsAward() {
    importLicences(changes(), caseTracker(), CsInterimImportReport.class);
    var correctedChanges = changesCsv()
        .withRow(cs902Award())
        .build();

    var response = importLicences(correctedChanges, caseTrackerCsv().build(), CsInterimImportReport.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(statusesOf(importedLicences().getLast()))
        .containsExactly(tuple(LicenceStatusType.EXTANT, CS902_AWARD_DATE));
  }

  @Test
  void importLicences_whenImportedAgainWithACorrectedStatusDate_thenTheStatusTakesTheCorrectedDate() {
    importLicences(changes(), caseTracker(), CsInterimImportReport.class);
    var correctedSurrenderDate = CHANGE_IN_CONTROL_DATE.plusDays(1);
    var correctedChanges = changesCsv()
        .withRow(cs902Award())
        .withRow(cs902Surrender("08/06/2024"))
        .build();

    var response = importLicences(correctedChanges, caseTrackerCsv().build(), CsInterimImportReport.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(statusesOf(importedLicences().getLast()))
        .containsExactly(tuple(LicenceStatusType.SURRENDERED, correctedSurrenderDate));
  }

  @Test
  void importLicences_whenAnOrganisationCannotBeFound_thenRejectsTheUploadAndWritesNothing() {
    when(organisationUnitQueryService.searchOrganisationUnitsWithRegisteredNumber(ORGANISATION_C))
        .thenReturn(List.of());

    var response = importLicences(changes(), caseTracker(), CsInterimImportErrors.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    assertThat(response.getBody()).isEqualTo(new CsInterimImportErrors(List.of(
        "No Energy Portal organisation has the registered number SC000903 (Licensee C Limited)"
    )));
    assertThat(importedLicences()).isEmpty();
  }

  @Test
  void importLicences_whenALicenceReferenceBelongsToAnotherLicenceType_thenRejectsTheUploadAndWritesNothing() {
    var seawardLicence = licenceRepository.save(LicenceTestUtil.builder()
        .withId(licenceService.getNextLicenceId())
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .withLicencePrefix(LicenceType.SEAWARD_PRODUCTION.getPrefix())
        .withLicenceNumber("901")
        .withLicenceReference("CS901")
        .build()
    );

    var response = importLicences(changes(), caseTracker(), CsInterimImportErrors.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    assertThat(response.getBody()).isEqualTo(new CsInterimImportErrors(List.of(
        "CS901 already exists as a Seaward production licence"
    )));
    assertThat(importedLicences())
        .usingRecursiveFieldByFieldElementComparator()
        .containsExactly(seawardLicence);
    assertThat(licencePositionRepository.findByLicence(seawardLicence)).isEmpty();
  }

  @Test
  void importLicences_whenNoApiKeyIsGiven_thenIsUnauthorised() {
    var response = testRestTemplate.exchange(
        IMPORT_URL,
        HttpMethod.POST,
        new HttpEntity<>(multipartBody(changes(), caseTracker()), multipartHeaders()),
        String.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(importedLicences()).isEmpty();
  }

  @Test
  void importLicences_whenAFileIsMissing_thenIsABadRequest() {
    var body = new LinkedMultiValueMap<String, Object>();
    body.add("changes", file("changes.csv", changes()));
    var headers = multipartHeaders();
    headers.setBearerAuth(ACTUATOR_API_KEY);

    var response = testRestTemplate.exchange(IMPORT_URL, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(importedLicences()).isEmpty();
  }

  private static byte[] changes() {
    return changesCsv()
        .withRow(changeRow()
            .withChangeId("CS/2020/1/1")
            .withLicenceNumber("CS901")
            .withDateFinalised("01/01/2020")
            .withLicensees(licensee("Licensee A Limited", ORGANISATION_A, "100.00%", "01/01/2020", ""))
            .withExplorationOperators(party("Licensee A Limited", ORGANISATION_A, "01/01/2020", "")))
        .withRow(changeRow()
            .withChangeId("CS/2024/1/1")
            .withLicenceNumber("CS901")
            .withDateFinalised("07/06/2024")
            .withTransactionType("Change in control")
            .withLicensees(
                licensee("Licensee A Limited", ORGANISATION_A, "100.00%", "01/01/2020", "07/06/2024"),
                licensee("Licensee B Limited", ORGANISATION_B, "100.00%", "07/06/2024", "")
            )
            .withExplorationOperators(
                party("Licensee A Limited", ORGANISATION_A, "01/01/2020", "07/06/2024"),
                party("Licensee B Limited", ORGANISATION_B, "07/06/2024", "")
            ))
        .withRow(cs902Award())
        .withRow(changeRow()
            .withChangeId("CS/2025/1/1")
            .withLicenceNumber("CS901")
            .withDateFinalised("")
            .withTransactionStatus("Pending")
            .withTransactionType("WP Amendment"))
        .withRow(cs902Surrender("07/06/2024"))
        .build();
  }

  private static CsInterimCsvTestUtil.ChangeRowBuilder cs902Award() {
    return changeRow()
        .withChangeId("CS/2021/1/1")
        .withLicenceNumber("CS902")
        .withDateFinalised("01/01/2021")
        .withLicensees(
            licensee("Licensee B Limited", ORGANISATION_B, "50.00%", "", ""),
            licensee("Licensee C Limited", ORGANISATION_C, "50.00%", "", "")
        )
        .withExplorationOperators(party("Licensee B Limited", ORGANISATION_B, "", ""));
  }

  private static CsInterimCsvTestUtil.ChangeRowBuilder cs902Surrender(String dateFinalised) {
    return changeRow()
        .withChangeId("CS/2024/1/1")
        .withLicenceNumber("CS902")
        .withDateFinalised(dateFinalised)
        .withTransactionType("Full Surrender")
        .withLicenceStatus("Terminated")
        .withLicensees(
            licensee("Licensee B Limited", ORGANISATION_B, "50.00%", "", ""),
            licensee("Licensee C Limited", ORGANISATION_C, "50.00%", "", "")
        )
        .withExplorationOperators(party("Licensee B Limited", ORGANISATION_B, "", ""));
  }

  private static byte[] caseTracker() {
    return caseTrackerCsv()
        .withCase("CS/2024/1/1", "CS901", "Completed", "07/06/2024")
        .withCase("CS/2024/1/1", "CS902", "Completed", "07/06/2024")
        .build();
  }

  private <T> ResponseEntity<T> importLicences(byte[] changes, byte[] caseTracker, Class<T> responseType) {
    var headers = multipartHeaders();
    headers.setBearerAuth(ACTUATOR_API_KEY);

    return testRestTemplate.exchange(
        IMPORT_URL,
        HttpMethod.POST,
        new HttpEntity<>(multipartBody(changes, caseTracker), headers),
        responseType
    );
  }

  private static LinkedMultiValueMap<String, Object> multipartBody(byte[] changes, byte[] caseTracker) {
    var body = new LinkedMultiValueMap<String, Object>();
    body.add("changes", file("changes.csv", changes));
    body.add("caseTracker", file("case-tracker.csv", caseTracker));
    return body;
  }

  private static HttpHeaders multipartHeaders() {
    var headers = new HttpHeaders();
    headers.setContentType(MediaType.MULTIPART_FORM_DATA);
    return headers;
  }

  private static ByteArrayResource file(String filename, byte[] content) {
    return new ByteArrayResource(content) {
      @Override
      public String getFilename() {
        return filename;
      }
    };
  }

  private void stubOrganisation(String registeredNumber, int organisationUnitId) {
    when(organisationUnitQueryService.searchOrganisationUnitsWithRegisteredNumber(registeredNumber))
        .thenReturn(List.of(new OrganisationUnitJson(organisationUnitId, registeredNumber)));
  }

  private List<Licence> importedLicences() {
    return licenceRepository.findAllByLicenceReferenceIn(LICENCE_REFERENCES).stream()
        .sorted(Comparator.comparing(Licence::getLicenceReference))
        .toList();
  }

  private List<SavedPosition> positionsOf(Licence licence) {
    return transactionTemplate.execute(status -> licencePositionRepository.findByLicence(licence).stream()
        .sorted(Comparator.comparing(LicencePosition::getPositionDate)
            .thenComparing(LicencePosition::getPositionDateOrder))
        .map(position -> new SavedPosition(
            position.getLicenceTransaction().getRegulatorReference(),
            position.getPositionDate(),
            licencePositionChangeRepository.findByLicencePosition_Id(position.getId()).stream()
                .sorted(Comparator.comparing(LicencePositionChange::getChangeOrder))
                .map(LicencePositionChange::getOperations)
                .toList()
        ))
        .toList());
  }

  private List<Tuple> statusesOf(Licence licence) {
    return licenceStatusRepository.findAllByLicence(licence).stream()
        .map(status -> tuple(status.getStatus(), status.getStatusDate()))
        .toList();
  }

  private static LicenceOperation licensees(List<Integer> licenseesToAdd, List<Integer> licenseesToRemove) {
    return LicenceOperation.newLicenseeOperation()
        .withLicenseesToAdd(licenseesToAdd)
        .withLicenseesToRemove(licenseesToRemove)
        .build();
  }

  private static LicenceOperation equity(int organisationUnitId, String equity) {
    return LicenceOperation.newSetEquityOperation()
        .withTransferTo(organisationUnitId)
        .withEquity(new BigDecimal(equity))
        .build();
  }

  private static LicenceOperation explorationOperator(int organisationUnitId) {
    return LicenceOperation.newExplorationOperatorOperation()
        .withOperator(organisationUnitId)
        .build();
  }

  private record SavedPosition(String regulatorReference, LocalDate positionDate, List<List<LicenceOperation>> changes) {
  }
}
