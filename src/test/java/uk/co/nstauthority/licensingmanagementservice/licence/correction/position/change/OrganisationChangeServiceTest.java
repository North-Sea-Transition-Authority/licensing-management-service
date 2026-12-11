package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationNamePeriodsTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.administrator.AdministratorChangeForm;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.explorationoperator.ExplorationOperatorChangeForm;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.storageoperator.StorageOperatorChangeForm;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.AdministratorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.ExplorationOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenseeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.StorageOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.ChronologicalPositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionNameService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.util.OrganisationNameContext;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.ChronologicalPositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.PositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changeoperation.LicencePositionChangeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.AddChange;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.UpdateChangeOperations;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.CreateLicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.CreateLicencePositionPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.LicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.UpdateLicencePositionPayload;

@ExtendWith(MockitoExtension.class)
class OrganisationChangeServiceTest {

  @Mock
  private CorrectionStagedPayloadService correctionStagedPayloadService;

  @Mock
  private LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  @Mock
  private ChronologicalPositionService chronologicalPositionService;

  @Mock
  private LicencePositionNameService licencePositionNameService;

  @Mock
  private LicencePositionChangeService licencePositionChangeService;

  @InjectMocks
  private OrganisationChangeService organisationChangeService;

  @Captor
  private ArgumentCaptor<LicencePositionStagedPayload> licencePositionStagedPayloadCaptor;

  private static final Integer ORGANISATION_ID = 116;
  private static final Integer UPDATED_ORGANISATION_ID = 999;

  private static final Licence LICENCE = LicenceTestUtil.builder().build();
  private static final LicenceCorrection LICENCE_CORRECTION = LicenceCorrectionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .build();
  private static final UUID POSITION_ID = UUID.randomUUID();
  private static final LicencePosition LICENCE_POSITION = LicencePositionTestUtil.newBuilder()
      .withLicence(LICENCE)
      .withId(POSITION_ID)
      .build();
  private static final String ADMIN_NAME = "Administrator org";
  private static final String STORAGE_OPERATOR_NAME = "Storage operator org";
  private static final String EXPLORATION_OPERATOR_NAME = "Exploration operator org";
  private static final OrganisationNameContext ORGANISATION_NAME_CONTEXT = new OrganisationNameContext(Map.of(
      1, OrganisationNamePeriodsTestUtil.newBuilder().withCurrentName(ADMIN_NAME).build(),
      2, OrganisationNamePeriodsTestUtil.newBuilder().withCurrentName(STORAGE_OPERATOR_NAME).build(),
      3, OrganisationNamePeriodsTestUtil.newBuilder().withCurrentName(EXPLORATION_OPERATOR_NAME).build()
  ));

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("addOrganisationChange_whenNoChangeAlreadyExists")
  void addOrganisationChange_whenStagedPositionAndNoPreviousOrganisationChange_appendsOrganisationChange(
      Class<? extends LicenceOperation> operationType,
      LicenceOperation operation
  ) {
    var correction = addPositionStagedPayloadFor(List.of());

    organisationChangeService.addOrganisationChange(
        new CorrectionPosition.Staged(correction),
        operationType,
        operation
    );

    verify(licencePositionStagedPayloadService).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (CreateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();

    assertThat(payload.licencePositionId()).isEqualTo(POSITION_ID.toString());
    assertThat(payload.changes()).hasSize(1);

    var addOperation = payload.changes().getFirst().operations().getFirst();
    assertThat(addOperation.operation()).isInstanceOf(operationType).isEqualTo(operation);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("addOrganisationChange_whenChangeAlreadyExists")
  void addOrganisationChange_whenStagedPositionAndOrganisationChangeAlreadyExists_rewritesAddChange(
      Class<? extends LicenceOperation> operationType,
      LicenceOperation previousOperation,
      LicenceOperation currentOperation
  ) {
    var correction = addPositionStagedPayloadFor(List.of(organisationAddChange(previousOperation)));

    organisationChangeService.addOrganisationChange(
        new CorrectionPosition.Staged(correction),
        operationType,
        currentOperation
    );

    verify(licencePositionStagedPayloadService).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (CreateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();
    assertThat(payload.changes()).hasSize(1);
    var change = payload.changes().getFirst();
    assertThat(change).isInstanceOf(AddChange.class);
    assertThat(change.operations().getFirst().operation()).isEqualTo(currentOperation);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("addOrganisationChange_whenNoChangeAlreadyExists")
  void addOrganisationChange_whenExecutedPositionAndNoExistingUpdatePositionStagedPayload_createsNewPositionStagedPayload(
      Class<? extends LicenceOperation> operationType,
      LicenceOperation operation
  ) {
    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.empty());

    organisationChangeService.addOrganisationChange(
        new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION),
        operationType,
        operation
    );

    verify(licencePositionStagedPayloadService).save(licencePositionStagedPayloadCaptor.capture());
    var saved = licencePositionStagedPayloadCaptor.getValue();

    assertThat(saved.getLicenceCorrection()).isEqualTo(LICENCE_CORRECTION);
    assertThat(saved.getChangeType()).isEqualTo(LicencePositionStagedPayloadChangeType.UPDATE_POSITION);
    assertThat(saved.getTargetLicencePosition()).isEqualTo(LICENCE_POSITION);

    var payload = (UpdateLicencePositionPayload) saved.getPayload();
    assertThat(payload.changes()).hasSize(1);
    assertThat(payload.changes().getFirst().operations().getFirst().operation()).isEqualTo(operation);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("addOrganisationChange_whenNoChangeAlreadyExists")
  void addOrganisationChange_whenExecutedPositionAndExistingUpdatePositionStagedPayload_appendsOrganisationChange(
      Class<? extends LicenceOperation> operationType,
      LicenceOperation operation
  ) {
    var existing = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload().withChanges(List.of()).build())
        .build();

    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.of(existing));

    organisationChangeService.addOrganisationChange(
        new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION),
        operationType,
        operation
    );

    verify(licencePositionStagedPayloadService).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (UpdateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();
    assertThat(payload.changes()).hasSize(1);
    assertThat(payload.changes().getFirst().operations().getFirst().operation()).isEqualTo(operation);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("addOrganisationChange_whenChangeAlreadyExists")
  void addOrganisationChange_whenExecutedPositionAndOrganisationChangeAlreadyExists_rewritesAddChange(
      Class<? extends LicenceOperation> operationType,
      LicenceOperation previousOperation,
      LicenceOperation currentOperation
  ) {
    var existing = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(
            LicencePositionPayload.newUpdateLicencePositionPayload()
                .withChanges(List.of(organisationAddChange(previousOperation)))
                .build())
        .build();

    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.of(existing));

    organisationChangeService.addOrganisationChange(
        new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION),
        operationType,
        currentOperation
    );

    verify(licencePositionStagedPayloadService).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (UpdateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();
    assertThat(payload.changes()).hasSize(1);
    var change = payload.changes().getFirst();
    assertThat(change).isInstanceOf(AddChange.class);
    assertThat(change.operations().getFirst().operation()).isEqualTo(currentOperation);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("populateOrganisationForm")
  void populateOrganisationForm_whenStagedPosition_organisationChangeExists_returnsPopulatedForm(
      Class<? extends LicenceOperation> operationType,
      LicenceOperation operation,
      OrganisationChangeForm newForm,
      OrganisationChangeForm expectedForm
  ) {
    var changes = List.<LicencePositionChangeType>of(
        AddChange.buildOperationsChange(List.of(operation), 1)
    );
    var payload = CreateLicencePositionPayloadTestUtil.newBuilder().withChanges(changes).build();
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().withPayload(payload).build();
    assertThat(organisationChangeService.populateOrganisationForm(
        ORGANISATION_ID,
        new CorrectionPosition.Staged(positionStagedPayload),
        newForm
    )).usingRecursiveComparison().isEqualTo(expectedForm);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("populateOrganisationForm_returnsEmpty")
  void populateOrganisationForm_whenStagedPosition_organisationChangeDoesNotExists_returnsEmptyForm(
      OrganisationChangeForm newForm,
      OrganisationChangeForm expectedForm
  ) {
    var payload = CreateLicencePositionPayloadTestUtil.newBuilder().withChanges(List.of()).build();
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().withPayload(payload).build();
    assertThat(organisationChangeService.populateOrganisationForm(
        ORGANISATION_ID,
        new CorrectionPosition.Staged(positionStagedPayload),
        newForm
    )).usingRecursiveComparison().isEqualTo(expectedForm);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("populateOrganisationForm_returnsEmpty")
  void populateOrganisationForm_whenStagedPosition_currentIdIsNull_returnsEmptyForm(
      OrganisationChangeForm newForm,
      OrganisationChangeForm expectedForm
  ) {
    var payload = CreateLicencePositionPayloadTestUtil.newBuilder().build();
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().withPayload(payload).build();
    assertThat(organisationChangeService.populateOrganisationForm(
        null,
        new CorrectionPosition.Staged(positionStagedPayload),
        newForm
    )).usingRecursiveComparison().isEqualTo(expectedForm);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("populateOrganisationForm")
  void populateOrganisationForm_whenExecutedPosition_hasPendingOrganisationChange_returnsPopulatedForm(
      Class<? extends LicenceOperation> operationType,
      LicenceOperation operation,
      OrganisationChangeForm newForm,
      OrganisationChangeForm expectedForm
  ) {
    when(correctionStagedPayloadService.hasPendingChange(LICENCE_POSITION, LICENCE_CORRECTION, operationType))
        .thenReturn(true);
    assertThat(organisationChangeService.populateOrganisationForm(
        ORGANISATION_ID,
        new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION),
        newForm
    )).usingRecursiveComparison().isEqualTo(expectedForm);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("populateOrganisationForm_returnsEmpty")
  void populateOrganisationForm_whenExecutedPosition_hasNoPendingOrganisationChange_returnsEmptyForm(
      OrganisationChangeForm newForm,
      OrganisationChangeForm expectedForm
  ) {
    when(correctionStagedPayloadService.hasPendingChange(LICENCE_POSITION, LICENCE_CORRECTION, newForm.operationType()))
        .thenReturn(false);
    assertThat(organisationChangeService.populateOrganisationForm(
        ORGANISATION_ID,
        new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION),
        newForm
    )).usingRecursiveComparison().isEqualTo(expectedForm);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("populateOrganisationForm_returnsEmpty")
  void populateOrganisationForm_whenExecutedPosition_currentIdIsNull_returnsEmptyForm(
      OrganisationChangeForm newForm,
      OrganisationChangeForm expectedForm
  ) {
    assertThat(organisationChangeService.populateOrganisationForm(
        null,
        new CorrectionPosition.Executed(LICENCE_CORRECTION, LICENCE_POSITION),
        newForm
    )).usingRecursiveComparison().isEqualTo(expectedForm);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("getOrganisationChangeContext")
  void getOrganisationChangeContext_emptyContext(
      Class<? extends LicenceOperation> operationType
  ) {
    var chronologicalPosition = ChronologicalPositionTestUtil.newBuilder().withChanges(List.of()).build();
    when(chronologicalPositionService.getCorrectedChronologicalPositions(LICENCE_CORRECTION, POSITION_ID))
        .thenReturn(List.of(chronologicalPosition));
    when(licencePositionNameService.getOrganisationNameContext(List.of(chronologicalPosition)))
        .thenReturn(ORGANISATION_NAME_CONTEXT);

    var result = organisationChangeService.getOrganisationChangeContext(LICENCE_CORRECTION, POSITION_ID, operationType);

    assertThat(result.currentId()).isNull();
    assertThat(result.previousId()).isNull();
    assertThat(result.currentName()).isEmpty();
    assertThat(result.previousName()).isEmpty();
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("getOrganisationChangeContext")
  void getOrganisationChangeContext_givenNoChronologicalPositions_resolvesNamesWithAllPositions(
      Class<? extends LicenceOperation> operationType,
      Integer organisationNumber,
      String organisationName
  ) {
    var adminPositionChange = PositionChangeTestUtil.newBuilder().withAdministratorOperation(1).build();
    var storagePositionChange = PositionChangeTestUtil.newBuilder().withStorageOperatorOperation(2).build();
    var explorationPositionChange = PositionChangeTestUtil.newBuilder().withExplorationOperation(3).build();
    var chronologicalPosition = ChronologicalPositionTestUtil.newBuilder()
        .withChanges(List.of(adminPositionChange, storagePositionChange, explorationPositionChange))
        .withId(POSITION_ID)
        .build();

    when(chronologicalPositionService.getCorrectedChronologicalPositions(LICENCE_CORRECTION, POSITION_ID))
        .thenReturn(List.of(chronologicalPosition));
    when(licencePositionNameService.getOrganisationNameContext(List.of(chronologicalPosition)))
        .thenReturn(ORGANISATION_NAME_CONTEXT);

    var result = organisationChangeService.getOrganisationChangeContext(LICENCE_CORRECTION, POSITION_ID, operationType);

    assertThat(result.currentId()).isEqualTo(organisationNumber);
    assertThat(result.previousId()).isNull();
    assertThat(result.currentName()).isEqualTo(organisationName);
    assertThat(result.previousName()).isEmpty();
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("getOrganisationChangeContext")
  void getOrganisationChangeContext_givenChronologicalPositions_resolvesNamesWithGivenPositions(
      Class<? extends LicenceOperation> operationType,
      Integer organisationNumber,
      String organisationName
  ) {
    var adminPositionChange = PositionChangeTestUtil.newBuilder().withAdministratorOperation(1).build();
    var storagePositionChange = PositionChangeTestUtil.newBuilder().withStorageOperatorOperation(2).build();
    var explorationPositionChange = PositionChangeTestUtil.newBuilder().withExplorationOperation(3).build();
    var chronologicalPosition = ChronologicalPositionTestUtil.newBuilder()
        .withChanges(List.of(adminPositionChange, storagePositionChange, explorationPositionChange))
        .withId(POSITION_ID)
        .build();

    when(licencePositionNameService.getOrganisationNameContext(List.of(chronologicalPosition)))
        .thenReturn(ORGANISATION_NAME_CONTEXT);

    var result = organisationChangeService.getOrganisationChangeContext(
        LICENCE_CORRECTION,
        POSITION_ID,
        operationType,
        List.of(chronologicalPosition)
    );

    assertThat(result.currentId()).isEqualTo(organisationNumber);
    assertThat(result.previousId()).isNull();
    assertThat(result.currentName()).isEqualTo(organisationName);
    assertThat(result.previousName()).isEmpty();
  }

  @Test
  void getOrganisationChangeContext_throwsIfUnsupportedType() throws IllegalArgumentException {
    assertThatThrownBy(() -> organisationChangeService.getOrganisationChangeContext(
        LICENCE_CORRECTION,
        POSITION_ID,
        LicenseeOperation.class
    ))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Unsupported operation type for retrieving organisation id: " + LicenseeOperation.class);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("addOrganisationChange_whenNoChangeAlreadyExists")
  void correctOrganisationChange_whenPositionStagedPayloadHasNoChangeOfType_appendsUpdateChange(
      Class<? extends LicenceOperation> operationType,
      LicenceOperation operation
  ) {
    var liveChangeId = UUID.randomUUID();
    var liveChange = LicencePositionChangeTestUtil.newBuilder().withId(liveChangeId).build();
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload().withChanges(List.of()).build())
        .build();
    when(correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(positionStagedPayload);
    when(licencePositionChangeService.getByIdOrThrow(UUID.fromString(liveChangeId.toString()))).thenReturn(liveChange);
    organisationChangeService.correctOrganisationChange(
        LICENCE_POSITION,
        LICENCE_CORRECTION,
        operationType,
        liveChangeId.toString(),
        operation
    );

    verify(licencePositionStagedPayloadService).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (UpdateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();
    assertThat(payload.changes()).containsExactly(UpdateChangeOperations.buildUpdateChange(liveChangeId.toString(), operation));
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("addOrganisationChange_whenChangeAlreadyExists")
  void correctOrganisationChange_whenPositionStagedPayloadAlreadyCorrectsChangeOfType_rewritesUpdateChange(
      Class<? extends LicenceOperation> operationType,
      LicenceOperation previousOperation,
      LicenceOperation currentOperation
  ) {
    var liveChangeId = UUID.randomUUID();
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload()
            .withChanges(List.of(UpdateChangeOperations.buildUpdateChange(liveChangeId.toString(), previousOperation)))
            .build())
        .build();

    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.of(positionStagedPayload));
    when(correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(positionStagedPayload);

    organisationChangeService.correctOrganisationChange(
        LICENCE_POSITION,
        LICENCE_CORRECTION,
        operationType,
        liveChangeId.toString(),
        currentOperation
    );

    verify(licencePositionStagedPayloadService).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (UpdateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();
    assertThat(payload.changes())
        .containsExactly(UpdateChangeOperations.buildUpdateChange(liveChangeId.toString(), currentOperation));
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("addOrganisationChange_whenNoChangeAlreadyExists")
  void correctOrganisationChange_whenNothingStagedAndOperationUnchanged_doesNothing(
      Class<? extends LicenceOperation> operationType,
      LicenceOperation operation
  ) {
    var liveChangeId = UUID.randomUUID();
    var liveChange = LicencePositionChangeTestUtil.newBuilder()
        .withId(liveChangeId)
        .withOperations(List.of(operation))
        .build();

    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.empty());
    when(licencePositionChangeService.getByIdOrThrow(liveChangeId)).thenReturn(liveChange);

    organisationChangeService.correctOrganisationChange(
        LICENCE_POSITION,
        LICENCE_CORRECTION,
        operationType,
        liveChangeId.toString(),
        operation
    );

    verify(correctionStagedPayloadService, never()).getOrBuildUpdatePositionStagedPayload(any(), any());
    verify(licencePositionStagedPayloadService, never()).save(any());
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("addOrganisationChange_whenChangeAlreadyExists")
  void correctOrganisationChange_whenAlreadyStagedAndSubmittedEqualsLive_stillSaves(
      Class<? extends LicenceOperation> operationType,
      LicenceOperation stagedOperation,
      LicenceOperation liveAndSubmittedOperation
  ) {
    var liveChangeId = UUID.randomUUID();
    var positionCorrection = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload()
            .withChanges(List.of(UpdateChangeOperations.buildUpdateChange(liveChangeId.toString(), stagedOperation)))
            .build())
        .build();

    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.of(positionCorrection));
    when(correctionStagedPayloadService.getOrBuildUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(positionCorrection);

    organisationChangeService.correctOrganisationChange(
        LICENCE_POSITION,
        LICENCE_CORRECTION,
        operationType,
        liveChangeId.toString(),
        liveAndSubmittedOperation
    );

    verify(licencePositionStagedPayloadService).save(licencePositionStagedPayloadCaptor.capture());
    var payload = (UpdateLicencePositionPayload) licencePositionStagedPayloadCaptor.getValue().getPayload();
    assertThat(payload.changes()).containsExactly(
        UpdateChangeOperations.buildUpdateChange(liveChangeId.toString(), liveAndSubmittedOperation));
  }

  @Test
  void correctOrganisationChange_whenDifferentTypeStagedAndSubmittedUnchanged_doesNothing() {
    var liveChangeId = UUID.randomUUID();
    var liveExplorationOperation = LicenceOperation.newExplorationOperatorOperation().withOperator(100).build();
    var stagedStorageOperation = LicenceOperation.newStorageOperatorOperation().withOperator(200).build();

    var stagedCorrection = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withPayload(LicencePositionPayload.newUpdateLicencePositionPayload()
            .withChanges(List.of(UpdateChangeOperations.buildUpdateChange(liveChangeId.toString(), stagedStorageOperation)))
            .build())
        .build();
    var liveChange = LicencePositionChangeTestUtil.newBuilder()
        .withId(liveChangeId)
        .withOperations(List.of(liveExplorationOperation))
        .build();

    when(correctionStagedPayloadService.findUpdatePositionStagedPayload(LICENCE_CORRECTION, LICENCE_POSITION))
        .thenReturn(Optional.of(stagedCorrection));
    when(licencePositionChangeService.getByIdOrThrow(liveChangeId)).thenReturn(liveChange);

    organisationChangeService.correctOrganisationChange(
        LICENCE_POSITION,
        LICENCE_CORRECTION,
        ExplorationOperatorOperation.class,
        liveChangeId.toString(),
        liveExplorationOperation
    );

    verify(licencePositionStagedPayloadService, never()).save(any());
    verify(correctionStagedPayloadService, never()).getOrBuildUpdatePositionStagedPayload(any(), any());
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("getJoiningOrganisationForReinstating")
  void getJoiningOrganisationForReinstating(
      PositionChange organisationChange1,
      PositionChange organisationChange2,
      Class<? extends LicenceOperation> operationType
  ) {
    var correction = LicenceCorrectionTestUtil.newBuilder().withLicence(LICENCE).build();
    var payloadToUndo = CreateLicencePositionPayloadTestUtil
        .newBuilder()
        .withLicencePositionId(POSITION_ID.toString())
        .build();
    var otherPayload = CreateLicencePositionPayloadTestUtil
        .newBuilder()
        .withLicencePositionId(POSITION_ID.toString())
        .build();
    var positionStagedPayloadToUndo = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withId(UUID.randomUUID())
        .withPayload(payloadToUndo)
        .build();
    var otherPositionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withId(UUID.randomUUID())
        .withPayload(otherPayload)
        .build();

    var targetPosition1 = ChronologicalPositionTestUtil.newBuilder()
        .withOrder(1)
        .withChanges(List.of(organisationChange1))
        .build();
    var targetPosition2 = ChronologicalPositionTestUtil.newBuilder()
        .withId(POSITION_ID)
        .withOrder(2)
        .withChanges(List.of(organisationChange2))
        .build();
    var targetPositions = List.of(targetPosition1, targetPosition2);

    var organisationNameContext = new OrganisationNameContext(Map.of(
        1, OrganisationNamePeriodsTestUtil.newBuilder().withCurrentName("Uncorrected Previous Org Name").build(),
        2, OrganisationNamePeriodsTestUtil.newBuilder().withCurrentName("Uncorrected Current Org Name").build()
    ));

    when(correctionStagedPayloadService.getPositionStagedPayloads(correction))
        .thenReturn(List.of(positionStagedPayloadToUndo, otherPositionStagedPayload));
    when(chronologicalPositionService.getCorrectedChronologicalPositions(correction, List.of(otherPositionStagedPayload), Set.of(POSITION_ID)))
        .thenReturn(targetPositions);
    when(licencePositionNameService.getOrganisationNameContext(targetPositions)).thenReturn(organisationNameContext);

    assertThat(organisationChangeService.getJoiningOrganisationForReinstating(correction, positionStagedPayloadToUndo, operationType))
        .isEqualTo("Uncorrected Current Org Name");
  }

  private static Stream<Arguments> getJoiningOrganisationForReinstating() {
    return Stream.of(
        Arguments.argumentSet("Licence Administrator",
            buildPositionChange(administratorOperation(1)),
            buildPositionChange(administratorOperation(2)),
            AdministratorOperation.class),
        Arguments.argumentSet("Storage Operator",
            buildPositionChange(storageOperatorOperation(1)),
            buildPositionChange(storageOperatorOperation(2)),
            StorageOperatorOperation.class)
    );
  }

  private static Stream<Arguments> getOrganisationChangeContext() {
    return Stream.of(
        Arguments.argumentSet("Licence Administrator", AdministratorOperation.class, 1, ADMIN_NAME),
        Arguments.argumentSet("Storage Operator", StorageOperatorOperation.class, 2, STORAGE_OPERATOR_NAME),
        Arguments.argumentSet("Exploration Operator", ExplorationOperatorOperation.class, 3, EXPLORATION_OPERATOR_NAME)
    );
  }
  private static Stream<Arguments> addOrganisationChange_whenNoChangeAlreadyExists() {
    return Stream.of(
        Arguments.argumentSet("Storage Operator",
            StorageOperatorOperation.class,
            storageOperatorOperation(ORGANISATION_ID)),
        Arguments.argumentSet("Exploration Operator",
            ExplorationOperatorOperation.class,
            explorationOperatorOperation(ORGANISATION_ID)),
        Arguments.argumentSet("Licence Administrator",
            AdministratorOperation.class,
            administratorOperation(ORGANISATION_ID))
    );
  }

  private static Stream<Arguments> addOrganisationChange_whenChangeAlreadyExists() {
    return Stream.of(
        Arguments.argumentSet("Storage Operator",
            StorageOperatorOperation.class,
            storageOperatorOperation(ORGANISATION_ID),
            storageOperatorOperation(UPDATED_ORGANISATION_ID)),
        Arguments.argumentSet("Exploration Operator",
            ExplorationOperatorOperation.class,
            explorationOperatorOperation(ORGANISATION_ID),
            explorationOperatorOperation(UPDATED_ORGANISATION_ID)),
        Arguments.argumentSet("Licence Administrator",
            AdministratorOperation.class,
            administratorOperation(ORGANISATION_ID),
            administratorOperation(UPDATED_ORGANISATION_ID))
    );
  }

  private static Stream<Arguments> populateOrganisationForm() {
    return Stream.of(
        Arguments.argumentSet("Storage Operator",
            StorageOperatorOperation.class,
            storageOperatorOperation(ORGANISATION_ID),
            new StorageOperatorChangeForm(),
            new StorageOperatorChangeForm(ORGANISATION_ID.toString())),
        Arguments.argumentSet("Exploration Operator",
            ExplorationOperatorOperation.class,
            explorationOperatorOperation(ORGANISATION_ID),
            new ExplorationOperatorChangeForm(),
            new ExplorationOperatorChangeForm(ORGANISATION_ID.toString())),
        Arguments.argumentSet("Administrator Operator",
            AdministratorOperation.class,
            administratorOperation(ORGANISATION_ID),
            new AdministratorChangeForm(),
            new AdministratorChangeForm(ORGANISATION_ID.toString()))
    );
  }

  private static Stream<Arguments> populateOrganisationForm_returnsEmpty() {
    return Stream.of(
        Arguments.argumentSet("Storage Operator",
            new StorageOperatorChangeForm(),
            new StorageOperatorChangeForm()),
        Arguments.argumentSet("Exploration Operator",
            new ExplorationOperatorChangeForm(),
            new ExplorationOperatorChangeForm()),
        Arguments.argumentSet("Administrator Operator",
            new AdministratorChangeForm(),
            new AdministratorChangeForm())
    );
  }

  private LicencePositionStagedPayload addPositionStagedPayloadFor(List<LicencePositionChangeType> changes) {
    var payload = LicencePositionPayload.newCreateLicencePositionPayload()
        .withLicencePositionId(POSITION_ID.toString())
        .withChanges(changes)
        .build();
    return LicencePositionStagedPayloadTestUtil.newBuilder()
        .withTargetLicencePosition(null)
        .withPayload(payload)
        .build();
  }

  private LicencePositionChangeType organisationAddChange(LicenceOperation licenceOperation) {
    var operation = LicencePositionChangeOperation.newLicencePositionAddOperation()
        .withOperationId(licenceOperation.id())
        .withOperation(licenceOperation)
        .build();
    return LicencePositionChangeType.addChange()
        .withChangeId(UUID.randomUUID().toString())
        .withChangeOrder(1)
        .withOperations(List.of(operation))
        .build();
  }

  private static StorageOperatorOperation storageOperatorOperation(Integer storageOperatorId) {
    return LicenceOperation.newStorageOperatorOperation()
        .withOperator(storageOperatorId)
        .build();
  }

  private static ExplorationOperatorOperation explorationOperatorOperation(Integer explorationOperatorId) {
    return LicenceOperation.newExplorationOperatorOperation()
        .withOperator(explorationOperatorId)
        .build();
  }
  private static AdministratorOperation administratorOperation(Integer administratorId) {
    return LicenceOperation.newAdministratorChange()
        .withOperator(administratorId)
        .build();
  }

  private static PositionChange buildPositionChange(LicenceOperation operation) {
    return PositionChangeTestUtil.newBuilder()
        .withOperations(List.of(operation))
        .build();
  }
}