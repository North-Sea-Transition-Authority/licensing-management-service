package uk.co.nstauthority.licensingmanagementservice.licence.position.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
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
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.AdministratorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.BlockCreateOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.BlockEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.BlockRedefinitionOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.ExplorationOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenseeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.StorageOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaCreateOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaSetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaTransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.TransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changeoperation.LicencePositionChangeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.changetypes.LicencePositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.payloads.LicencePositionPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransaction;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransactionRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransactionService;

@ExtendWith(MockitoExtension.class)
class LicenceTransactionServiceTest {

  @Mock
  private LicenceTransactionRepository licenceTransactionRepository;

  @Mock
  private EntityManager entityManager;

  @Mock
  private LicencePositionChangeService licencePositionChangeService;

  @Mock
  private LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  @Mock
  private LicencePositionService licencePositionService;

  @InjectMocks
  private LicenceTransactionService licenceTransactionService;

  @Captor
  private ArgumentCaptor<LicenceTransaction> licenceTransactionArgumentCaptor;

  private static final StorageOperatorOperation STORAGE_OPERATOR_OPERATION = LicenceOperation.newStorageOperatorOperation()
      .withOperator(1).build();
  private static final AdministratorOperation ADMINISTRATOR_OPERATION = LicenceOperation.newAdministratorChange()
      .withOperator(2).build();
  private static final SubareaOperation SUBAREA_OPERATION = LicenceOperation.newSubAreaOperation()
      .withBlockFeatureId(UUID.randomUUID()).build();
  private static final SetEquityOperation SET_EQUITY_OPERATION = LicenceOperation.newSetEquityOperation()
      .withEquity(BigDecimal.ONE).withTransferTo(1).build();
  private static final UUID UUID_1 = UUID.randomUUID();
  private static final UUID UUID_2 = UUID.randomUUID();
  private static final UUID UUID_3 = UUID.randomUUID();
  private static final SubareaDetails SUBAREA_DETAILS = new SubareaDetails(UUID_2, null, "shortName");
  private static final LicenceTransaction TRANSACTION = LicenceTransactionTestUtil.newBuilder().build();
  private static final LicencePosition LICENCE_POSITION_1 = LicencePositionTestUtil.newBuilder()
      .withLicenceTransaction(TRANSACTION)
      .withId(UUID.randomUUID())
      .build();
  private static final LicencePosition LICENCE_POSITION_2 = LicencePositionTestUtil.newBuilder()
      .withLicenceTransaction(TRANSACTION)
      .withId(UUID.randomUUID())
      .build();


  @Test
  void createLicenceTransaction() {
    var expectedLicenceTransaction = LicenceTransactionTestUtil.newBuilder()
        .withId(null)
        .withRegulatorReference("TEST-REF")
        .build();

    licenceTransactionService.createLicenceTransaction("TEST-REF");

    verify(licenceTransactionRepository).save(licenceTransactionArgumentCaptor.capture());

    assertThat(licenceTransactionArgumentCaptor.getValue()).usingRecursiveComparison().isEqualTo(
        expectedLicenceTransaction);
  }

  @Test
  void createLicenceTransaction_whenIdIsAssigned_thenTheTransactionIsPersistedWithThatId() {
    var licenceTransactionId = UUID.randomUUID();
    var expectedLicenceTransaction = LicenceTransactionTestUtil.newBuilder()
        .withId(licenceTransactionId)
        .withRegulatorReference("TEST-REF")
        .build();

    var result = licenceTransactionService.createLicenceTransaction(licenceTransactionId, "TEST-REF");

    verify(entityManager).persist(licenceTransactionArgumentCaptor.capture());
    verifyNoInteractions(licenceTransactionRepository);

    assertThat(licenceTransactionArgumentCaptor.getValue())
        .isSameAs(result)
        .usingRecursiveComparison()
        .isEqualTo(expectedLicenceTransaction);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("changeExistsOnTransaction")
  void changeExistsOnTransaction_whenOperationTypeExistsOnLiveChange_returnsTrueElseFalse(
      Class<? extends LicenceOperation> operationType,
      boolean result
  ) {
    var positionChange1 = LicencePositionChangeTestUtil.newBuilder()
        .withOperations(List.of(STORAGE_OPERATOR_OPERATION, ADMINISTRATOR_OPERATION))
        .build();
    var positionChange2 = LicencePositionChangeTestUtil.newBuilder()
        .withOperations(List.of(SUBAREA_OPERATION, SET_EQUITY_OPERATION))
        .build();

    when(licencePositionService.findByLicenceTransaction(TRANSACTION)).thenReturn(
        List.of(LICENCE_POSITION_1, LICENCE_POSITION_2));
    when(licencePositionChangeService.findByLicencePositionIn(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of(positionChange1, positionChange2));
    when(licencePositionStagedPayloadService.findByTargetLicencePositions(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of());

    assertThat(licenceTransactionService.changeExistsOnTransaction(TRANSACTION, operationType)).isEqualTo(result);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("changeExistsOnTransaction")
  void changeExistsOnTransaction_whenOperationTypeExistsOnStagedChange_returnsTrueElseFalse(
      Class<? extends LicenceOperation> operationType,
      boolean result
  ) {
    var operation1 = LicencePositionChangeOperation.newLicencePositionUpdateOperation()
        .withOperationId(UUID.randomUUID())
        .withOperation(STORAGE_OPERATOR_OPERATION)
        .build();
    var operation2 = LicencePositionChangeOperation.newLicencePositionUpdateOperation()
        .withOperationId(UUID.randomUUID())
        .withOperation(ADMINISTRATOR_OPERATION)
        .build();
    var operation3 = LicencePositionChangeOperation.newLicencePositionUpdateOperation()
        .withOperationId(UUID.randomUUID())
        .withOperation(SUBAREA_OPERATION)
        .build();
    var operation4 = LicencePositionChangeOperation.newLicencePositionUpdateOperation()
        .withOperationId(UUID.randomUUID())
        .withOperation(SET_EQUITY_OPERATION)
        .build();
    var changeType = LicencePositionChangeType.updateChangeOperations().withOperations(
        List.of(operation1, operation2, operation3, operation4)).build();
    var positionPayload = LicencePositionPayload.withChanges(
        LicencePositionPayload.newCreateLicencePositionPayload().build(), List.of(changeType));
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().withPayload(positionPayload).build();

    when(licencePositionService.findByLicenceTransaction(TRANSACTION)).thenReturn(
        List.of(LICENCE_POSITION_1, LICENCE_POSITION_2));
    when(licencePositionChangeService.findByLicencePositionIn(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of());
    when(licencePositionStagedPayloadService.findByTargetLicencePositions(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of(positionStagedPayload));

    assertThat(licenceTransactionService.changeExistsOnTransaction(TRANSACTION, operationType)).isEqualTo(result);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("changeExistsOnTransaction")
  void changeExistsOnTransaction_noChanges_returnsFalse(
      Class<? extends LicenceOperation> operationType
  ) {
    when(licencePositionService.findByLicenceTransaction(TRANSACTION))
        .thenReturn(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2));
    when(licencePositionChangeService.findByLicencePositionIn(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of());
    when(licencePositionStagedPayloadService.findByTargetLicencePositions(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of());

    assertThat(licenceTransactionService.changeExistsOnTransaction(TRANSACTION, operationType)).isFalse();
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("changeExistsOnSubareaOnTransaction")
  void changeExistsOnSubareaOnTransaction_whenLiveChangeExistsOnSameSubarea_returnsTrueElseFalse(
      String currentSubarea,
      LicenceOperation operation,
      Class<? extends LicenceOperation> operationType,
      boolean result
  ) {
    var positionChange2 = LicencePositionChangeTestUtil.newBuilder()
        .withOperations(List.of(operation))
        .build();
    var positionChange1 = LicencePositionChangeTestUtil.newBuilder()
        .withOperations(List.of(ADMINISTRATOR_OPERATION))
        .build();

    when(licencePositionService.findByLicenceTransaction(TRANSACTION)).thenReturn(
        List.of(LICENCE_POSITION_1, LICENCE_POSITION_2));
    when(licencePositionChangeService.findByLicencePositionIn(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of(positionChange1, positionChange2));
    when(licencePositionStagedPayloadService.findByTargetLicencePositions(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of());

    assertThat(licenceTransactionService
        .changeExistsOnSubareaOnTransaction(currentSubarea, TRANSACTION, operationType))
        .isEqualTo(result);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("changeExistsOnSubareaOnTransaction")
  void changeExistsOnSubareaOnTransaction_whenStagedChangeExistsOnSameSubarea_returnsTrueElseFalse(
      String currentSubarea,
      LicenceOperation operation,
      Class<? extends LicenceOperation> operationType,
      boolean result
  ) {
    var updateOperation = LicencePositionChangeOperation.newLicencePositionUpdateOperation()
        .withOperationId(UUID.randomUUID())
        .withOperation(operation)
        .build();
    var changeType = LicencePositionChangeType.updateChangeOperations().withOperations(List.of(updateOperation)).build();
    var positionPayload = LicencePositionPayload
        .withChanges(LicencePositionPayload.newCreateLicencePositionPayload().build(), List.of(changeType));
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().withPayload(positionPayload).build();

    when(licencePositionService.findByLicenceTransaction(TRANSACTION)).thenReturn(
        List.of(LICENCE_POSITION_1, LICENCE_POSITION_2));
    when(licencePositionChangeService.findByLicencePositionIn(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of());
    when(licencePositionStagedPayloadService.findByTargetLicencePositions(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of(positionStagedPayload));

    assertThat(licenceTransactionService
        .changeExistsOnSubareaOnTransaction(currentSubarea, TRANSACTION, operationType))
        .isEqualTo(result);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("changeExistsOnTransactionExcludingSubareaSetEquityAndSubareaTransferEquity")
  void changeExistsOnSubareaOnTransaction_whenChangeIsNotSubareaSetEquityAndSubareaTransferEquity_returnsFalse(
      Class<? extends LicenceOperation> operationType
  ) {
    var positionChange2 = LicencePositionChangeTestUtil.newBuilder()
        .withOperations(List.of(LicenceOperation.newSubareaSetEquityOperation()
            .withBlockFeatureId(UUID_1)
            .withSubarea(SUBAREA_DETAILS)
            .withTransferTo(1)
            .withEquity(BigDecimal.ONE)
            .build()
        ))
        .build();
    var positionChange1 = LicencePositionChangeTestUtil.newBuilder()
        .withOperations(List.of(ADMINISTRATOR_OPERATION))
        .build();
    var currentSubarea = UUID_1 + ":" + UUID_2;

    when(licencePositionService.findByLicenceTransaction(TRANSACTION)).thenReturn(
        List.of(LICENCE_POSITION_1, LICENCE_POSITION_2));
    when(licencePositionChangeService.findByLicencePositionIn(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of(positionChange1, positionChange2));
    when(licencePositionStagedPayloadService.findByTargetLicencePositions(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of());
    assertThat(licenceTransactionService
        .changeExistsOnSubareaOnTransaction(currentSubarea, TRANSACTION, operationType)).isFalse();
  }

  @Test
  void changeExistsOnBlockOnTransaction_cannotFindPosition_throwsException() {
    var positionId = UUID.randomUUID();
    when(licencePositionService.findById(positionId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> licenceTransactionService.changeExistsOnBlockOnTransaction(positionId, Set.of(), SubareaOperation.class))
        .isInstanceOf(LmsEntityNotFoundException.class)
        .hasMessage("Could not find position with id %s".formatted(positionId));
  }

  @Test
  void changeExistsOnBlockOnTransaction_onlyReturnsCurrentPositionChange_returnsFalse() {
    var positionChange1 = LicencePositionChangeTestUtil.newBuilder()
        .withId(UUID.randomUUID())
        .withOperations(List.of(LicenceOperation.newSubAreaOperation()
            .withBlockFeatureId(UUID_1)
            .build()))
        .build();
    var positionId = UUID.randomUUID();
    var position = LicencePositionTestUtil.newBuilder().withId(positionId).withLicenceTransaction(TRANSACTION).build();
    when(licencePositionService.findById(positionId)).thenReturn(Optional.of(position));
    when(licencePositionService.findByLicenceTransaction(TRANSACTION)).thenReturn(
        List.of(LICENCE_POSITION_1, LICENCE_POSITION_2));
    when(licencePositionChangeService.findByLicencePositionIn(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of(positionChange1));
    when(licencePositionStagedPayloadService.findByTargetLicencePositions(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of());

    assertThat(licenceTransactionService
        .changeExistsOnBlockOnTransaction(positionId, Set.of(UUID_1), SubareaOperation.class, positionChange1.getId()))
        .isFalse();
  }

  @Test
  void changeExistsOnBlockOnTransaction_onlyReturnsTargetLicencePositionPayload_returnsFalse() {
    var positionId = UUID.randomUUID();
    var position = LicencePositionTestUtil.newBuilder().withId(positionId).withLicenceTransaction(TRANSACTION).build();
    var updateOperation = LicencePositionChangeOperation.newLicencePositionUpdateOperation()
        .withOperationId(UUID.randomUUID())
        .withOperation(LicenceOperation.newSubAreaOperation()
            .withBlockFeatureId(UUID_1)
            .build())
        .build();
    var changeType = LicencePositionChangeType.updateChangeOperations().withOperations(List.of(updateOperation)).build();
    var positionPayload = LicencePositionPayload
        .withChanges(LicencePositionPayload.newCreateLicencePositionPayload().build(), List.of(changeType));
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withTargetLicencePosition(position)
        .withPayload(positionPayload)
        .build();
    when(licencePositionService.findById(positionId)).thenReturn(Optional.of(position));
    when(licencePositionService.findByLicenceTransaction(TRANSACTION)).thenReturn(
        List.of(LICENCE_POSITION_1, LICENCE_POSITION_2));
    when(licencePositionChangeService.findByLicencePositionIn(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of());
    when(licencePositionStagedPayloadService.findByTargetLicencePositions(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of(positionStagedPayload));

    assertThat(licenceTransactionService
        .changeExistsOnBlockOnTransaction(positionId, Set.of(UUID_1), SubareaOperation.class))
        .isFalse();
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("changeExistsOnBlockOnTransaction")
  void changeExistsOnBlockOnTransaction_whenLiveChangeExistsOnBlock_returnsTrueElseFalse(
      Set<UUID> blockFeatureIds,
      LicenceOperation operation,
      Class<? extends LicenceOperation> operationType,
      boolean result
  ) {
    var positionChange2 = LicencePositionChangeTestUtil.newBuilder()
        .withOperations(List.of(operation))
        .build();
    var positionChange1 = LicencePositionChangeTestUtil.newBuilder()
        .withOperations(List.of(ADMINISTRATOR_OPERATION))
        .build();
    var positionId = UUID.randomUUID();
    var position = LicencePositionTestUtil.newBuilder().withId(positionId).withLicenceTransaction(TRANSACTION).build();
    when(licencePositionService.findById(positionId)).thenReturn(Optional.of(position));
    when(licencePositionService.findByLicenceTransaction(TRANSACTION)).thenReturn(
        List.of(LICENCE_POSITION_1, LICENCE_POSITION_2));
    when(licencePositionChangeService.findByLicencePositionIn(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of(positionChange1, positionChange2));
    when(licencePositionStagedPayloadService.findByTargetLicencePositions(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of());

    assertThat(licenceTransactionService
        .changeExistsOnBlockOnTransaction(positionId, blockFeatureIds, operationType))
        .isEqualTo(result);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("changeExistsOnBlockOnTransaction")
  void changeExistsOnBlockOnTransaction_whenStagedChangeExistsOnBlock_returnsTrueElseFalse(
      Set<UUID> blockFeatureIds,
      LicenceOperation operation,
      Class<? extends LicenceOperation> operationType,
      boolean result
  ) {
    var updateOperation = LicencePositionChangeOperation.newLicencePositionUpdateOperation()
        .withOperationId(UUID.randomUUID())
        .withOperation(operation)
        .build();
    var changeType = LicencePositionChangeType.updateChangeOperations().withOperations(List.of(updateOperation)).build();
    var positionPayload = LicencePositionPayload
        .withChanges(LicencePositionPayload.newCreateLicencePositionPayload().build(), List.of(changeType));
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().withPayload(positionPayload).build();
    var positionId = UUID.randomUUID();
    var position = LicencePositionTestUtil.newBuilder().withId(positionId).withLicenceTransaction(TRANSACTION).build();
    when(licencePositionService.findById(positionId)).thenReturn(Optional.of(position));
    when(licencePositionService.findByLicenceTransaction(TRANSACTION)).thenReturn(
        List.of(LICENCE_POSITION_1, LICENCE_POSITION_2));
    when(licencePositionChangeService.findByLicencePositionIn(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of());
    when(licencePositionStagedPayloadService.findByTargetLicencePositions(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of(positionStagedPayload));

    assertThat(licenceTransactionService
        .changeExistsOnBlockOnTransaction(positionId, blockFeatureIds, operationType))
        .isEqualTo(result);
  }

  @ParameterizedTest(name = "{argumentSetName}")
  @MethodSource("changeExistsOnBlockOnTransactionExcludingPartialSurrenderAndSubarea")
  void changeExistsOnBlockOnTransaction_whenChangeIsNotPartialSurrenderOrSubarea_returnsFalse(
      Class<? extends LicenceOperation> operationType
  ) {
    var positionChange2 = LicencePositionChangeTestUtil.newBuilder()
        .withOperations(List.of(LicenceOperation.newSubAreaOperation()
            .withBlockFeatureId(UUID_1)
            .build()
        ))
        .build();
    var positionChange1 = LicencePositionChangeTestUtil.newBuilder()
        .withOperations(List.of(ADMINISTRATOR_OPERATION))
        .build();
    var positionId = UUID.randomUUID();
    var position = LicencePositionTestUtil.newBuilder().withId(positionId).withLicenceTransaction(TRANSACTION).build();
    when(licencePositionService.findById(positionId)).thenReturn(Optional.of(position));
    when(licencePositionService.findByLicenceTransaction(TRANSACTION)).thenReturn(
        List.of(LICENCE_POSITION_1, LICENCE_POSITION_2));
    when(licencePositionChangeService.findByLicencePositionIn(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of(positionChange1, positionChange2));
    when(licencePositionStagedPayloadService.findByTargetLicencePositions(List.of(LICENCE_POSITION_1, LICENCE_POSITION_2)))
        .thenReturn(List.of());
    assertThat(licenceTransactionService
        .changeExistsOnBlockOnTransaction(positionId, Set.of(UUID_1), operationType)).isFalse();
  }

  private static Stream<Arguments> changeExistsOnBlockOnTransaction() {
    var subareaOperation = LicenceOperation.newSubAreaOperation()
        .withBlockFeatureId(UUID_1)
        .build();
    var partialSurrenderOperation = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(UUID_1))
        .build();
    return Stream.of(
        Arguments.argumentSet("Same block - Subarea Operation",
            Set.of(UUID_1, UUID_2),
            subareaOperation,
            SubareaOperation.class,
            true),
        Arguments.argumentSet("Different block - Subarea Operation",
            Set.of(UUID_2, UUID_3),
            subareaOperation,
            SubareaOperation.class,
            false),
        Arguments.argumentSet("Same block - Partial Surrender",
            Set.of(UUID_1, UUID_2),
            partialSurrenderOperation,
            PartialSurrenderOperation.class,
            true),
        Arguments.argumentSet("Different block - Partial Surrender",
            Set.of(UUID_2, UUID_3),
            partialSurrenderOperation,
            PartialSurrenderOperation.class,
            false)
    );
  }

  private static Stream<Arguments.ArgumentSet> changeExistsOnTransaction() {
    return Stream.of(
        Arguments.argumentSet("Administrator", AdministratorOperation.class, true),
        Arguments.argumentSet("Set Equity", SetEquityOperation.class, true),
        Arguments.argumentSet("Transfer Equity", TransferEquityOperation.class, false),
        Arguments.argumentSet("Partial Surrender", PartialSurrenderOperation.class, false),
        Arguments.argumentSet("Subarea", SubareaOperation.class, true),
        Arguments.argumentSet("Licensee", LicenseeOperation.class, false),
        Arguments.argumentSet("Subarea Create", SubareaCreateOperation.class, false),
        Arguments.argumentSet("Subarea End", SubareaEndOperation.class, false),
        Arguments.argumentSet("Block Create", BlockCreateOperation.class, false),
        Arguments.argumentSet("Block Redefinition", BlockRedefinitionOperation.class, false),
        Arguments.argumentSet("Block End", BlockEndOperation.class, false),
        Arguments.argumentSet("Storage Operator", StorageOperatorOperation.class, true),
        Arguments.argumentSet("Exploration Operator", ExplorationOperatorOperation.class, false),
        Arguments.argumentSet("Subarea Set Equity", SubareaSetEquityOperation.class, false),
        Arguments.argumentSet("Subarea Transfer Equity", SubareaTransferEquityOperation.class, false)
    );
  }

  private static Stream<Arguments> changeExistsOnSubareaOnTransaction() {
    var setEquityOperation = LicenceOperation.newSubareaSetEquityOperation()
        .withBlockFeatureId(UUID_1)
        .withSubarea(SUBAREA_DETAILS)
        .withTransferTo(1)
        .withEquity(BigDecimal.ONE)
        .build();
    var transferEquityOperation = LicenceOperation.newSubareaTransferEquityOperation()
        .withBlockFeatureId(UUID_1)
        .withSubarea(SUBAREA_DETAILS)
        .withTransferTo(1)
        .withTransferFrom(2)
        .withEquity(BigDecimal.ONE)
        .build();
    return Stream.of(
        Arguments.argumentSet("Same subarea - Subarea Set Equity",
            UUID_1 + ":" + UUID_2,
            setEquityOperation,
            SubareaSetEquityOperation.class,
            true),
        Arguments.argumentSet("Different subarea - Subarea Transfer Equity",
            UUID_1 + ":" + UUID_3,
            setEquityOperation,
            SubareaSetEquityOperation.class,
            false),
        Arguments.argumentSet("Same subarea - Subarea Transfer Equity",
            UUID_1 + ":" + UUID_2,
            transferEquityOperation,
            SubareaTransferEquityOperation.class,
            true),
        Arguments.argumentSet("Different subarea - Subarea Transfer Equity",
            UUID_1 + ":" + UUID_3,
            transferEquityOperation,
            SubareaTransferEquityOperation.class,
            false)
    );
  }

  private static Stream<Arguments.ArgumentSet> changeExistsOnTransactionExcludingSubareaSetEquityAndSubareaTransferEquity() {
    return changeExistsOnTransaction()
        .filter(argumentSet -> !argumentSet.getName().equals("Subarea Set Equity"))
        .filter(argumentSet -> !argumentSet.getName().equals("Subarea Transfer Equity"));
  }

  private static Stream<Arguments.ArgumentSet> changeExistsOnBlockOnTransactionExcludingPartialSurrenderAndSubarea() {
    return changeExistsOnTransaction()
        .filter(argumentSet -> !argumentSet.getName().equals("Partial Surrender"))
        .filter(argumentSet -> !argumentSet.getName().equals("Subarea"));
  }
}