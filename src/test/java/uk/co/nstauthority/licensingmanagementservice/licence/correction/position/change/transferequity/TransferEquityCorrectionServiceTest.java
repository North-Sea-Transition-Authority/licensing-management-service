package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.LicencePositionChangeUtil.NOT_AVAILABLE;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.TransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.ChronologicalPositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.TransferEquityHoldingView;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changeoperation.LicencePositionAddOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changeoperation.LicencePositionChangeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.AddChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.CreateLicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.CreateLicencePositionPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayloadTestUtil;

@ExtendWith(MockitoExtension.class)
class TransferEquityCorrectionServiceTest {

  private static final Licence LICENCE = LicenceTestUtil.builder().build();
  private static final LicenceCorrection LICENCE_CORRECTION = LicenceCorrectionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .build();
  private static final LicencePosition LICENCE_POSITION = LicencePositionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .build();
  private static final UUID POSITION_ID = UUID.randomUUID();

  @Mock
  private LicencePositionStagedPayloadRepository licencePositionStagedPayloadRepository;

  @Mock
  private OrganisationUnitQueryService organisationUnitQueryService;

  @Mock
  private ChronologicalPositionService chronologicalPositionService;

  @Mock
  private LicencePositionChangeService licencePositionChangeService;

  @Captor
  private ArgumentCaptor<LicencePositionStagedPayload> licencePositionStagedPayloadCaptor;

  private TransferEquityCorrectionService transferEquityCorrectionService;

  @BeforeEach
  void setUp() {
    var licencePositionStagedPayloadService = new LicencePositionStagedPayloadService(
        licencePositionStagedPayloadRepository,
        null
    );
    var correctionStagedPayloadService = new CorrectionStagedPayloadService(
        licencePositionStagedPayloadRepository,
        licencePositionStagedPayloadService,
        licencePositionChangeService,
        null
    );
    transferEquityCorrectionService = new TransferEquityCorrectionService(
        licencePositionStagedPayloadRepository,
        correctionStagedPayloadService,
        licencePositionStagedPayloadService,
        organisationUnitQueryService,
        chronologicalPositionService
    );
  }

  @Test
  void getEquityHoldingsForCorrection_appliesSetAndTransferOperationsInOrder() {
    var earlierPosition = chronologicalPosition(
        UUID.randomUUID(),
        new SetEquityOperation(1, BigDecimal.valueOf(60)),
        new SetEquityOperation(2, BigDecimal.valueOf(40))
    );
    var currentPosition = chronologicalPosition(
        POSITION_ID,
        new TransferEquityOperation(1, 2, BigDecimal.valueOf(15), true)
    );

    when(chronologicalPositionService.getCorrectedChronologicalPositions(LICENCE_CORRECTION, POSITION_ID))
        .thenReturn(List.of(earlierPosition, currentPosition));

    assertThat(transferEquityCorrectionService.getEquityHoldingsForCorrection(LICENCE_CORRECTION, POSITION_ID))
        .isEqualTo(Map.of(1, BigDecimal.valueOf(45), 2, BigDecimal.valueOf(55)));
  }

  @Test
  void getEquityHoldingsForCorrection_whenTransferorGivesAwayAllEquityAndRetainsInterest_thenKeepsZeroPercentHolding() {
    var earlierPosition = chronologicalPosition(UUID.randomUUID(), new SetEquityOperation(1, BigDecimal.valueOf(100)));
    var currentPosition = chronologicalPosition(
        POSITION_ID,
        new TransferEquityOperation(1, 2, BigDecimal.valueOf(100), true)
    );

    when(chronologicalPositionService.getCorrectedChronologicalPositions(LICENCE_CORRECTION, POSITION_ID))
        .thenReturn(List.of(earlierPosition, currentPosition));

    assertThat(transferEquityCorrectionService.getEquityHoldingsForCorrection(LICENCE_CORRECTION, POSITION_ID))
        .isEqualTo(Map.of(1, BigDecimal.ZERO, 2, BigDecimal.valueOf(100)));
  }

  @Test
  void getEquityHoldingsForCorrection_whenTransferorGivesAwayAllEquityAndWithdraws_thenDropsHolding() {
    var earlierPosition = chronologicalPosition(UUID.randomUUID(), new SetEquityOperation(1, BigDecimal.valueOf(100)));
    var currentPosition = chronologicalPosition(
        POSITION_ID,
        new TransferEquityOperation(1, 2, BigDecimal.valueOf(100), false)
    );

    when(chronologicalPositionService.getCorrectedChronologicalPositions(LICENCE_CORRECTION, POSITION_ID))
        .thenReturn(List.of(earlierPosition, currentPosition));

    assertThat(transferEquityCorrectionService.getEquityHoldingsForCorrection(LICENCE_CORRECTION, POSITION_ID))
        .isEqualTo(Map.of(2, BigDecimal.valueOf(100)));
  }

  @Test
  void getEquityHoldingsForCorrection_whenAChangeIsRemoved_thenIgnoresItsOperations() {
    var setChange = PositionChangeTestUtil.newBuilder()
        .withChangeOrder(1)
        .withSetEquityOperation(1, BigDecimal.valueOf(100))
        .build();
    var removedChange = PositionChangeTestUtil.newBuilder()
        .withChangeOrder(2)
        .withChangeType(LicencePositionChangeType.REMOVE_CHANGE)
        .withOperations(List.of(new TransferEquityOperation(1, 2, BigDecimal.valueOf(30), true)))
        .build();
    var currentPosition = ChronologicalPositionTestUtil.newBuilder()
        .withId(POSITION_ID)
        .withChanges(List.of(setChange, removedChange))
        .build();

    when(chronologicalPositionService.getCorrectedChronologicalPositions(LICENCE_CORRECTION, POSITION_ID))
        .thenReturn(List.of(currentPosition));

    var result = transferEquityCorrectionService.getEquityHoldingsForCorrection(LICENCE_CORRECTION, POSITION_ID);

    assertThat(result).isEqualTo(Map.of(1, BigDecimal.valueOf(100)));
  }

  @Test
  void getEquityHoldingsForCorrection_stopsProcessingAfterCurrentPositionIsReached() {
    var earlierPosition = chronologicalPosition(UUID.randomUUID(), new SetEquityOperation(1, BigDecimal.valueOf(100)));
    var currentPosition = chronologicalPosition(
        POSITION_ID,
        new TransferEquityOperation(1, 2, BigDecimal.valueOf(20), true)
    );
    var laterPosition = chronologicalPosition(UUID.randomUUID(), new SetEquityOperation(3, BigDecimal.valueOf(50)));

    when(chronologicalPositionService.getCorrectedChronologicalPositions(LICENCE_CORRECTION, POSITION_ID))
        .thenReturn(List.of(earlierPosition, currentPosition, laterPosition));

    assertThat(transferEquityCorrectionService.getEquityHoldingsForCorrection(LICENCE_CORRECTION, POSITION_ID))
        .isEqualTo(Map.of(1, BigDecimal.valueOf(80), 2, BigDecimal.valueOf(20)));
  }

  @Test
  void getEquityHoldings_whenStagedPosition_resolvesHoldingsForTheStagedPositionId() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withLicenceCorrection(LICENCE_CORRECTION)
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder()
            .withLicencePositionId(POSITION_ID.toString())
            .build())
        .build();
    var currentPosition = chronologicalPosition(POSITION_ID, new SetEquityOperation(1, BigDecimal.valueOf(100)));

    when(chronologicalPositionService.getCorrectedChronologicalPositions(LICENCE_CORRECTION, POSITION_ID))
        .thenReturn(List.of(currentPosition));

    assertThat(transferEquityCorrectionService.getEquityHoldings(new CorrectionPosition.Staged(positionStagedPayload)))
        .isEqualTo(Map.of(1, BigDecimal.valueOf(100)));
  }

  @Test
  void getCommittedTransferEquityOperations_whenNoTransferEquityChange_returnsEmpty() {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(CreateLicencePositionPayloadTestUtil.newBuilder().withChanges(List.of()).build())
        .build();

    assertThat(transferEquityCorrectionService.getCommittedTransferEquityOperations(positionStagedPayload)).isEmpty();
  }

  @Test
  void getCommittedTransferEquityOperations_returnsOperations() {
    var positionStagedPayload = positionStagedPayloadWithTransferEquity(
        List.of(transferEquityOp(1, 2, BigDecimal.valueOf(100), true)));

    var operations = transferEquityCorrectionService.getCommittedTransferEquityOperations(positionStagedPayload);

    assertThat(operations)
        .singleElement()
        .usingRecursiveComparison()
        .isEqualTo(transferEquityOp(1, 2, BigDecimal.valueOf(100), true));
  }

  @Test
  void addTransferEquity_appendsOperationToChanges() {
    var positionStagedPayload = positionStagedPayloadWithTransferEquity(
        List.of(transferEquityOp(1, 2, BigDecimal.valueOf(50), true)));

    transferEquityCorrectionService.addTransferEquity(positionStagedPayload, transferForm("2", "3", "50"));

    verify(licencePositionStagedPayloadRepository).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (CreateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();
    var change = (AddChange) payload.changes().getFirst();

    assertThat(change.operations()).hasSize(2);
    var lastOp = (TransferEquityOperation) ((LicencePositionAddOperation) change.operations().get(1)).operation();
    assertThat(lastOp)
        .usingRecursiveComparison()
        .isEqualTo(transferEquityOp(2, 3, BigDecimal.valueOf(50), null));
  }

  @Test
  void addTransferEquity_whenTransferringToNewOrganisation_transfersToTheNewOrganisation() {
    var payloadBuilder = CreateLicencePositionPayloadTestUtil.newBuilder();
    var positionStagedPayloadBuilder = LicencePositionStagedPayloadTestUtil.newBuilder().withTargetLicencePosition(null);
    var positionStagedPayload = positionStagedPayloadBuilder.withPayload(payloadBuilder.build()).build();
    var form = transferForm("2", "3", "50");
    form.setTransferToNewOrganisation(true);
    form.setNewOrganisationTransferTo("7");

    transferEquityCorrectionService.addTransferEquity(positionStagedPayload, form);

    var expectedPositionStagedPayload = positionStagedPayloadBuilder
        .withPayload(payloadBuilder
            .withChanges(List.of(AddChange.buildOperationsChange(List.of(transferEquityOp(2, 7, BigDecimal.valueOf(50), null)), 1)))
            .build())
        .build();
    verify(licencePositionStagedPayloadRepository).save(assertArg(savedPositionStagedPayload ->
        assertThat(savedPositionStagedPayload)
            .usingRecursiveComparison()
            .ignoringFields("payload.changes.changeId", "payload.changes.operations.operationId")
            .isEqualTo(expectedPositionStagedPayload)));
  }

  @Test
  void setTransferEquityRetention_whenValidIndex_updatesRetention() {
    var positionStagedPayload = positionStagedPayloadWithTransferEquity(
        List.of(transferEquityOp(1, 2, BigDecimal.valueOf(100), null)));

    transferEquityCorrectionService.setTransferEquityRetention(positionStagedPayload, 0, false);

    verify(licencePositionStagedPayloadRepository).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (CreateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();
    var change = (AddChange) payload.changes().getFirst();
    var op = (TransferEquityOperation) ((LicencePositionAddOperation) change.operations().getFirst()).operation();

    assertThat(op.retainBeneficialInterest()).isFalse();
  }

  @Test
  void setTransferEquityRetention_whenIndexOutOfRange_doesNothing() {
    var positionStagedPayload = positionStagedPayloadWithTransferEquity(List.of());

    transferEquityCorrectionService.setTransferEquityRetention(positionStagedPayload, 0, false);

    verify(licencePositionStagedPayloadRepository, never()).save(any());
  }

  @Test
  void removeTransferEquity_whenValidIndex_removesOperation() {
    var positionStagedPayload = positionStagedPayloadWithTransferEquity(
        List.of(transferEquityOp(1, 2, BigDecimal.valueOf(100), null)));

    transferEquityCorrectionService.removeTransferEquity(positionStagedPayload, 0);

    verify(licencePositionStagedPayloadRepository).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (CreateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();

    assertThat(payload.changes()).isEmpty();
  }

  @Test
  void removeTransferEquity_whenIndexOutOfRange_doesNothing() {
    var positionStagedPayload = positionStagedPayloadWithTransferEquity(List.of());

    transferEquityCorrectionService.removeTransferEquity(positionStagedPayload, 0);

    verify(licencePositionStagedPayloadRepository, never()).save(any());
  }

  @Test
  void getTransferEquityViews_mapsOperationsToViewsWithResolvedNames() {
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(1, 2)))
        .thenReturn(Map.of(1, "Org One", 2, "Org Two"));

    var views = transferEquityCorrectionService.getTransferEquityViews(
        List.of(transferEquityOp(1, 2, BigDecimal.valueOf(100), true)));

    assertThat(views)
        .singleElement()
        .usingRecursiveComparison()
        .isEqualTo(new TransferEquityHoldingView("Org One", "Org Two", BigDecimal.valueOf(100), true));
  }

  @Test
  void getTransferEquityViews_whenNamesUnknown_usesNotAvailable() {
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(1, 2))).thenReturn(Map.of());

    var views = transferEquityCorrectionService.getTransferEquityViews(
        List.of(transferEquityOp(1, 2, BigDecimal.valueOf(100), true)));

    assertThat(views)
        .singleElement()
        .usingRecursiveComparison()
        .isEqualTo(new TransferEquityHoldingView(NOT_AVAILABLE, NOT_AVAILABLE, BigDecimal.valueOf(100), true));
  }

  @Test
  void getLicenseeOptions_whenSomeOrganisationsHoldNoEquity_thenListsOnlyHoldersOrderedByName() {
    var equityHoldings = new TreeMap<>(Map.of(
        1, BigDecimal.valueOf(60),
        2, BigDecimal.valueOf(25),
        3, BigDecimal.ZERO,
        4, BigDecimal.valueOf(15)
    ));
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(1, 2, 4)))
        .thenReturn(Map.of(1, "Charlie Org", 2, "alpha Org", 4, "Bravo Org"));

    var options = transferEquityCorrectionService.getLicenseeOptions(equityHoldings);

    assertThat(options).containsExactly(
        entry("2", "alpha Org (25%)"),
        entry("4", "Bravo Org (15%)"),
        entry("1", "Charlie Org (60%)")
    );
  }

  @ParameterizedTest
  @CsvSource({
      "60.0000000000, Org One (60%)",
      "100.0000000000, Org One (100%)",
      "33.3333333333, Org One (33.3333333333%)",
      "0.0000000001, Org One (0.0000000001%)"
  })
  void getLicenseeOptions_whenOrganisationHoldsEquity_thenLabelShowsPlainPercentage(
      String equity,
      String expectedLabel
  ) {
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(1)))
        .thenReturn(Map.of(1, "Org One"));

    var options = transferEquityCorrectionService.getLicenseeOptions(Map.of(1, new BigDecimal(equity)));

    assertThat(options).isEqualTo(Map.of("1", expectedLabel));
  }

  @Test
  void getLicenseeOptions_whenNoOrganisationHoldsEquity_thenReturnsEmptyWithoutLookingUpNames() {
    var options = transferEquityCorrectionService.getLicenseeOptions(Map.of(1, BigDecimal.ZERO));

    assertThat(options).isEmpty();
    verifyNoInteractions(organisationUnitQueryService);
  }

  @Test
  void getLicenseeOptions_whenOrganisationNameUnknown_thenUsesNotAvailable() {
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(1))).thenReturn(Map.of());

    var options = transferEquityCorrectionService.getLicenseeOptions(Map.of(1, BigDecimal.valueOf(60)));

    assertThat(options).isEqualTo(Map.of("1", "Not available (60%)"));
  }

  @Test
  void getTransferToOptions_whenSomeOrganisationsHoldZeroPercent_thenListsAllBeneficialInterestsOrderedByName() {
    var equityHoldings = new TreeMap<>(Map.of(
        1, BigDecimal.valueOf(60),
        2, BigDecimal.ZERO,
        3, BigDecimal.valueOf(40)
    ));
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(1, 2, 3)))
        .thenReturn(Map.of(1, "Charlie Org", 2, "alpha Org", 3, "Bravo Org"));

    var options = transferEquityCorrectionService.getTransferToOptions(equityHoldings);

    assertThat(options).containsExactly(
        entry("2", "alpha Org (0%)"),
        entry("3", "Bravo Org (40%)"),
        entry("1", "Charlie Org (60%)")
    );
  }

  @Test
  void getCommittedTransferEquityOperations_whenExecutedPositionAndPositionStagedPayloadExists_returnsOperations() {
    var positionStagedPayload = updatePositionStagedPayloadWithTransferEquity(
        List.of(transferEquityOp(1, 2, BigDecimal.valueOf(100), true)));

    when(licencePositionStagedPayloadRepository.findByLicenceCorrectionAndTargetLicencePositionAndChangeType(
        LICENCE_CORRECTION, LICENCE_POSITION, LicencePositionStagedPayloadChangeType.UPDATE_POSITION))
        .thenReturn(Optional.of(positionStagedPayload));

    var operations = transferEquityCorrectionService
        .getCommittedTransferEquityOperations(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION));

    assertThat(operations)
        .singleElement()
        .usingRecursiveComparison()
        .isEqualTo(transferEquityOp(1, 2, BigDecimal.valueOf(100), true));
  }

  @Test
  void getCommittedTransferEquityOperations_whenExecutedPositionAndNoPositionStagedPayload_returnsEmptyWithoutSaving() {
    when(licencePositionStagedPayloadRepository.findByLicenceCorrectionAndTargetLicencePositionAndChangeType(
        LICENCE_CORRECTION, LICENCE_POSITION, LicencePositionStagedPayloadChangeType.UPDATE_POSITION))
        .thenReturn(Optional.empty());

    var operations = transferEquityCorrectionService
        .getCommittedTransferEquityOperations(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION));

    assertThat(operations).isEmpty();
    verify(licencePositionStagedPayloadRepository, never()).save(any());
  }

  @Test
  void addTransferEquity_whenExecutedPositionAndNoExistingPositionStagedPayload_createsUpdatePositionStagedPayloadAndAppendsOperation() {
    when(licencePositionStagedPayloadRepository.findByLicenceCorrectionAndTargetLicencePositionAndChangeType(
        LICENCE_CORRECTION, LICENCE_POSITION, LicencePositionStagedPayloadChangeType.UPDATE_POSITION))
        .thenReturn(Optional.empty());

    transferEquityCorrectionService.addTransferEquity(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION), transferForm("1", "2", "100"));

    verify(licencePositionStagedPayloadRepository).save(licencePositionStagedPayloadCaptor.capture());
    var saved = licencePositionStagedPayloadCaptor.getValue();
    assertThat(saved.getChangeType()).isEqualTo(LicencePositionStagedPayloadChangeType.UPDATE_POSITION);

    var payload = (UpdateLicencePositionPayload) saved.getPayload();
    assertThat(payload.changes()).hasSize(1);
    var op = (TransferEquityOperation) ((LicencePositionAddOperation)
        ((AddChange) payload.changes().getFirst()).operations().getFirst()).operation();

    assertThat(op)
        .usingRecursiveComparison()
        .isEqualTo(transferEquityOp(1, 2, BigDecimal.valueOf(100), null));
  }

  @Test
  void addTransferEquity_whenExecutedPositionHasLiveChangeOrderedAfterStagedChanges_thenOrdersTransferAfterLiveChange() {
    var liveChange = LicencePositionChangeTestUtil.newBuilder()
        .withLicencePosition(LICENCE_POSITION)
        .withChangeOrder(2)
        .withOperations(List.of(new SetEquityOperation(1, BigDecimal.valueOf(100))))
        .build();

    when(licencePositionStagedPayloadRepository.findByLicenceCorrectionAndTargetLicencePositionAndChangeType(
        LICENCE_CORRECTION, LICENCE_POSITION, LicencePositionStagedPayloadChangeType.UPDATE_POSITION))
        .thenReturn(Optional.empty());
    when(licencePositionChangeService.findByLicencePositionId(LICENCE_POSITION.getId()))
        .thenReturn(List.of(liveChange));

    transferEquityCorrectionService.addTransferEquity(
        new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION), transferForm("1", "2", "100"));

    verify(licencePositionStagedPayloadRepository).save(licencePositionStagedPayloadCaptor.capture());
    assertThat(licencePositionStagedPayloadCaptor.getValue().getPayload().changes())
        .singleElement()
        .usingRecursiveComparison()
        .ignoringFields("changeId", "operations.operationId")
        .isEqualTo(AddChange.buildOperationsChange(List.of(transferEquityOp(1, 2, BigDecimal.valueOf(100), null)), 3));
  }

  @Test
  void setTransferEquityRetention_whenExecutedPosition_updatesRetention() {
    var existing = updatePositionStagedPayloadWithTransferEquity(
        List.of(transferEquityOp(1, 2, BigDecimal.valueOf(100), null)));

    when(licencePositionStagedPayloadRepository.findByLicenceCorrectionAndTargetLicencePositionAndChangeType(
        LICENCE_CORRECTION, LICENCE_POSITION, LicencePositionStagedPayloadChangeType.UPDATE_POSITION))
        .thenReturn(Optional.of(existing));

    transferEquityCorrectionService.setTransferEquityRetention(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION), 0, true);

    verify(licencePositionStagedPayloadRepository).save(existing);
    var payload = (UpdateLicencePositionPayload) existing.getPayload();
    var op = (TransferEquityOperation) ((LicencePositionAddOperation)
        ((AddChange) payload.changes().getFirst()).operations().getFirst()).operation();

    assertThat(op.retainBeneficialInterest()).isTrue();
  }

  @Test
  void setTransferEquityRetention_whenExecutedPositionAndIndexOutOfRange_doesNothing() {
    when(licencePositionStagedPayloadRepository.findByLicenceCorrectionAndTargetLicencePositionAndChangeType(
        LICENCE_CORRECTION, LICENCE_POSITION, LicencePositionStagedPayloadChangeType.UPDATE_POSITION))
        .thenReturn(Optional.empty());

    transferEquityCorrectionService.setTransferEquityRetention(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION), 0, true);

    verify(licencePositionStagedPayloadRepository, never()).save(any());
  }

  @Test
  void removeTransferEquity_whenExecutedPosition_removesOperation() {
    var existing = updatePositionStagedPayloadWithTransferEquity(
        List.of(transferEquityOp(1, 2, BigDecimal.valueOf(100), null)));

    when(licencePositionStagedPayloadRepository.findByLicenceCorrectionAndTargetLicencePositionAndChangeType(
        LICENCE_CORRECTION, LICENCE_POSITION, LicencePositionStagedPayloadChangeType.UPDATE_POSITION))
        .thenReturn(Optional.of(existing));

    transferEquityCorrectionService.removeTransferEquity(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION), 0);

    verify(licencePositionStagedPayloadRepository).save(existing);
    var payload = (UpdateLicencePositionPayload) existing.getPayload();
    assertThat(payload.changes()).isEmpty();
  }

  @Test
  void removeTransferEquity_whenExecutedPositionAndIndexOutOfRange_doesNothing() {
    when(licencePositionStagedPayloadRepository.findByLicenceCorrectionAndTargetLicencePositionAndChangeType(
        LICENCE_CORRECTION, LICENCE_POSITION, LicencePositionStagedPayloadChangeType.UPDATE_POSITION))
        .thenReturn(Optional.empty());

    transferEquityCorrectionService.removeTransferEquity(new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION), 0);

    verify(licencePositionStagedPayloadRepository, never()).save(any());
  }

  private LicencePositionTransferEquityForm transferForm(String from, String to, String equity) {
    var form = new LicencePositionTransferEquityForm();
    form.setTransferFrom(from);
    form.setTransferTo(to);
    form.getEquity().setInputValue(equity);
    return form;
  }

  private static ChronologicalPosition chronologicalPosition(UUID id, LicenceOperation... operations) {
    return ChronologicalPositionTestUtil.newBuilder()
        .withId(id)
        .withChanges(List.of(PositionChangeTestUtil.newBuilder().withOperations(List.of(operations)).build()))
        .build();
  }

  private static TransferEquityOperation transferEquityOp(int from, int to, BigDecimal equity, Boolean retain) {
    return new TransferEquityOperation(from, to, equity, retain);
  }

  private static LicencePositionStagedPayload positionStagedPayloadWithTransferEquity(List<TransferEquityOperation> operations) {
    var payload = CreateLicencePositionPayloadTestUtil.newBuilder()
        .withChanges(operations.isEmpty() ? List.of() : List.of(transferEquityChange(operations)))
        .build();
    return LicencePositionStagedPayloadTestUtil.newBuilder()
        .withTargetLicencePosition(null)
        .withPayload(payload)
        .build();
  }

  private static LicencePositionStagedPayload updatePositionStagedPayloadWithTransferEquity(List<TransferEquityOperation> operations) {
    var payload = UpdateLicencePositionPayloadTestUtil.newBuilder()
        .withChanges(operations.isEmpty() ? List.of() : List.of(transferEquityChange(operations)))
        .build();
    return LicencePositionStagedPayloadTestUtil.newBuilder().withPayload(payload).build();
  }

  private static LicencePositionChangeType transferEquityChange(List<TransferEquityOperation> operations) {
    var changeOperations = operations.stream()
        .map(operation -> (LicencePositionChangeOperation) LicencePositionChangeOperation.newLicencePositionAddOperation()
            .withOperationId(operation.id())
            .withOperation(operation)
            .build())
        .toList();
    return LicencePositionChangeType.addChange()
        .withChangeId(UUID.randomUUID().toString())
        .withChangeOrder(1)
        .withOperations(changeOperations)
        .build();
  }
}