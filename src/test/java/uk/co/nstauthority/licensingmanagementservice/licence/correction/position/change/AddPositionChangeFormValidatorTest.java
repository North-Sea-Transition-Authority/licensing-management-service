package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.AdministratorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.ExplorationOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenseeOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.StorageOperatorOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaSetEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaTransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.TransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransactionService;
import uk.co.nstauthority.licensingmanagementservice.validation.ValidatorTestingUtil;

@ExtendWith(MockitoExtension.class)
class AddPositionChangeFormValidatorTest {

  private static final String SELECT_A_CHANGE_TYPE = "Select the type of change to add";
  private static final String SUBAREA_KEY = "block-id:subarea-id";
  private static final boolean NO_RELINQUISHED_SUBAREAS = false;
  private static final boolean HAS_RELINQUISHED_SUBAREAS = true;

  @Mock
  private LicenceTransactionService licenceTransactionService;

  @InjectMocks
  private AddPositionChangeFormValidator addPositionChangeFormValidator;

  private AddPositionChangeForm form;
  private Errors errors;
  private LicencePositionStagedPayload positionStagedPayload;

  @BeforeEach
  void setUp() {
    form = new AddPositionChangeForm();
    errors = new BeanPropertyBindingResult(form, "form");
    positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
  }

  private LicenceCorrection correctionForLicenceType(LicenceType licenceType) {
    return LicenceCorrectionTestUtil.newBuilder()
        .withLicence(LicenceTestUtil.builder().withLicenceType(licenceType).build())
        .build();
  }

  @Test
  void hasErrors_whenChangeTypeEmpty_thenErrorWithMessage() {
    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.SEAWARD_PRODUCTION),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType", Collections.singletonList(SELECT_A_CHANGE_TYPE)));
  }

  @Test
  void hasErrors_whenChangeTypeNotRecognised_thenErrorWithMessage() {
    form.setChangeType("NOT_A_CHANGE_TYPE");

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.SEAWARD_PRODUCTION),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType", Collections.singletonList(SELECT_A_CHANGE_TYPE)));
  }

  @Test
  void hasErrors_whenSetEquityAndLicenceNotCarbonStorage_thenErrorWithMessage() {
    form.setChangeType(AddPositionChangeType.SET_EQUITY.name());

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.SEAWARD_PRODUCTION),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType", Collections.singletonList(SELECT_A_CHANGE_TYPE)));
  }

  @Test
  void hasErrors_whenSetEquityAlreadyExistsOnTransaction_thenErrorWithMessage() {
    form.setChangeType(AddPositionChangeType.SET_EQUITY.name());
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        SetEquityOperation.class)
    )
        .thenReturn(true);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.CARBON_STORAGE),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType",
            Collections.singletonList("Set equity change already exists on this transaction")));
  }

  @Test
  void hasErrors_whenSetEquityDoesNotExistOnTransaction_thenNoErrors() {
    form.setChangeType(AddPositionChangeType.SET_EQUITY.name());
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        SetEquityOperation.class)
    )
        .thenReturn(false);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.CARBON_STORAGE),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @Test
  void hasErrors_whenAdministratorChangeAndNoneExistsOnTransaction_thenNoErrors() {
    form.setChangeType(AddPositionChangeType.ADMINISTRATOR.name());
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        AdministratorOperation.class)
    )
        .thenReturn(false);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.SEAWARD_PRODUCTION),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @Test
  void hasErrors_whenAdministratorChangeAndLicenceIsCarbonStorage_thenErrorWithMessage() {
    form.setChangeType(AddPositionChangeType.ADMINISTRATOR.name());

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.CARBON_STORAGE),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType", Collections.singletonList("Select the type of change to add")));
  }

  @Test
  void hasErrors_whenAdministratorChangeAlreadyExistsOnTransaction_thenErrorWithMessage() {
    form.setChangeType(AddPositionChangeType.ADMINISTRATOR.name());
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        AdministratorOperation.class)
    )
        .thenReturn(true);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.SEAWARD_PRODUCTION),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType",
            Collections.singletonList("Licence administrator change already exists on this transaction")));
  }

  @Test
  void hasErrors_whenLicenseeChangeAndNoneExistsOnTransaction_thenNoErrors() {
    form.setChangeType(AddPositionChangeType.LICENSEE.name());
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        LicenseeOperation.class)
    )
        .thenReturn(false);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.SEAWARD_PRODUCTION),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @Test
  void hasErrors_whenLicenseeChangeAlreadyExistsOnTransaction_thenErrorWithMessage() {
    form.setChangeType(AddPositionChangeType.LICENSEE.name());
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        LicenseeOperation.class)
    )
        .thenReturn(true);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.SEAWARD_PRODUCTION),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType",
            Collections.singletonList("Licensee change already exists on this transaction")));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"CARBON_STORAGE"}, mode = EnumSource.Mode.EXCLUDE)
  void hasErrors_whenStorageOperatorAndLicenceTypeNotAllowed_thenErrorWithMessage(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.STORAGE_OPERATOR.name());

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType", Collections.singletonList(SELECT_A_CHANGE_TYPE)));
  }

  @Test
  void hasErrors_whenStorageOperatorChangeAndNoneExistsOnTransaction_thenNoErrors() {
    form.setChangeType(AddPositionChangeType.STORAGE_OPERATOR.name());
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        StorageOperatorOperation.class)
    )
        .thenReturn(false);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.CARBON_STORAGE),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @Test
  void hasErrors_whenStorageOperatorChangeAlreadyExistsOnTransaction_thenErrorWithMessage() {
    form.setChangeType(AddPositionChangeType.STORAGE_OPERATOR.name());
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        StorageOperatorOperation.class)
    )
        .thenReturn(true);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.CARBON_STORAGE),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType",
            Collections.singletonList("Storage operator change already exists on this transaction")));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"CARBON_STORAGE"}, mode = EnumSource.Mode.EXCLUDE)
  void hasErrors_whenExplorationOperatorAndLicenceTypeNotAllowed_thenErrorWithMessage(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.EXPLORATION_OPERATOR.name());

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType", Collections.singletonList(SELECT_A_CHANGE_TYPE)));
  }

  @Test
  void hasErrors_whenExplorationOperatorChangeAndNoneExistsOnTransaction_thenNoErrors() {
    form.setChangeType(AddPositionChangeType.EXPLORATION_OPERATOR.name());
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        ExplorationOperatorOperation.class)
    )
        .thenReturn(false);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.CARBON_STORAGE),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @Test
  void hasErrors_whenExplorationOperatorChangeAlreadyExistsOnTransaction_thenErrorWithMessage() {
    form.setChangeType(AddPositionChangeType.EXPLORATION_OPERATOR.name());
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        ExplorationOperatorOperation.class)
    )
        .thenReturn(true);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.CARBON_STORAGE),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType",
            Collections.singletonList("Exploration operator change already exists on this transaction")));
  }

  @Test
  void hasErrors_whenTransferEquityChangeAndNoneExistsOnTransaction_thenNoErrors() {
    form.setChangeType(AddPositionChangeType.TRANSFER_EQUITY.name());
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        TransferEquityOperation.class)
    )
        .thenReturn(false);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.CARBON_STORAGE),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @Test
  void hasErrors_whenTransferEquityChangeAlreadyExistsOnTransaction_thenErrorWithMessage() {
    form.setChangeType(AddPositionChangeType.TRANSFER_EQUITY.name());
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        TransferEquityOperation.class)
    )
        .thenReturn(true);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.CARBON_STORAGE),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType",
            Collections.singletonList("Transfer equity change already exists on this transaction")));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class,
      names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION", "CARBON_STORAGE" }, mode = EnumSource.Mode.EXCLUDE)
  void hasErrors_whenPartialSurrenderAndLicenceTypeNotAllowed_thenErrorWithMessage(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.PARTIAL_SURRENDER.name());

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType", Collections.singletonList(SELECT_A_CHANGE_TYPE)));
  }

  @Test
  void hasErrors_whenPartialSurrenderAlreadyExistsOnPosition_thenErrorWithMessage() {
    form.setChangeType(AddPositionChangeType.PARTIAL_SURRENDER.name());
    var licence = LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build();
    var targetLicencePosition = LicencePositionTestUtil.newBuilder().withLicence(licence).build();
    positionStagedPayload.setTargetLicencePosition(targetLicencePosition);
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        PartialSurrenderOperation.class)
    )
        .thenReturn(true);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.CARBON_STORAGE),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType",
            Collections.singletonList("Partial surrender change already exists on this transaction")));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION"})
  void hasErrors_whenPartialSurrenderDoesNotExistOnTransaction_thenNoErrors(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.PARTIAL_SURRENDER.name());
    var licence = LicenceTestUtil.builder().withLicenceType(licenceType).build();
    var targetLicencePosition = LicencePositionTestUtil.newBuilder().withLicence(licence).build();
    positionStagedPayload.setTargetLicencePosition(targetLicencePosition);
    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @Test
  void hasErrors_whenPartialSurrenderDoesNotExistOnTransaction_whenCarbonStorage_thenNoErrors() {
    form.setChangeType(AddPositionChangeType.PARTIAL_SURRENDER.name());
    var licence = LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build();
    var targetLicencePosition = LicencePositionTestUtil.newBuilder().withLicence(licence).build();
    positionStagedPayload.setTargetLicencePosition(targetLicencePosition);
    when(licenceTransactionService.changeExistsOnTransaction(
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        PartialSurrenderOperation.class)
    )
        .thenReturn(false);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.CARBON_STORAGE),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION" }, mode = EnumSource.Mode.EXCLUDE)
  void hasErrors_whenSubareaAndLicenceNotProduction_thenErrorWithMessage(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.SUBAREA.name());

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType", Collections.singletonList(SELECT_A_CHANGE_TYPE)));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION" })
  void hasErrors_whenSubareaAndLicenceProduction_thenAlwaysAddableWithNoErrors(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.SUBAREA.name());

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION" }, mode = EnumSource.Mode.EXCLUDE)
  void hasErrors_whenSubareaSetEquityAndLicenceNotProduction_thenErrorWithMessage(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.SUBAREA_SET_EQUITY.name());

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType", Collections.singletonList(SELECT_A_CHANGE_TYPE)));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION" })
  void hasErrors_whenSubareaSetEquityWithSubareaGoingIntoChange_thenNoErrors(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.SUBAREA_SET_EQUITY.name());
    form.setSubarea(SUBAREA_KEY);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(SUBAREA_KEY),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION" })
  void hasErrors_whenSubareaSetEquityExistsOnSubareaOnTransaction_thenErrors(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.SUBAREA_SET_EQUITY.name());
    form.setSubarea(SUBAREA_KEY);
    when(licenceTransactionService.changeExistsOnSubareaOnTransaction(
        SUBAREA_KEY,
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        SubareaSetEquityOperation.class)
    )
        .thenReturn(true);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(SUBAREA_KEY),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("subarea",
            Collections.singletonList("Subarea set equity change already exists for this subarea on this transaction")));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION" }, mode = EnumSource.Mode.EXCLUDE)
  void hasErrors_whenSubareaEndAndLicenceNotProduction_thenErrorWithMessage(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.SUBAREA_END.name());

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(),
        HAS_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType", Collections.singletonList(SELECT_A_CHANGE_TYPE)));
  }

  @Test
  void hasErrors_whenSubareaEndAndNoRelinquishedSubareas_thenErrorWithMessage() {
    form.setChangeType(AddPositionChangeType.SUBAREA_END.name());

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.SEAWARD_PRODUCTION),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType", Collections.singletonList(SELECT_A_CHANGE_TYPE)));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION" })
  void hasErrors_whenSubareaEndAndRelinquishedSubareas_thenAlwaysAddableWithNoErrors(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.SUBAREA_END.name());

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(),
        HAS_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "not-a-subarea-going-into-change"})
  void hasErrors_whenSubareaSetEquityWithoutSubareaGoingIntoChange_thenErrorWithMessage(String subarea) {
    form.setChangeType(AddPositionChangeType.SUBAREA_SET_EQUITY.name());
    form.setSubarea(subarea);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.SEAWARD_PRODUCTION),
        positionStagedPayload,
        Set.of(SUBAREA_KEY),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("subarea", Collections.singletonList("Select the subarea to set equity for")));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION" }, mode = EnumSource.Mode.EXCLUDE)
  void hasErrors_whenSubareaTransferEquityAndLicenceNotProduction_thenErrorWithMessage(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.SUBAREA_TRANSFER_EQUITY.name());

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("changeType", Collections.singletonList(SELECT_A_CHANGE_TYPE)));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION" })
  void hasErrors_whenSubareaTransferEquityWithSubareaGoingIntoChange_thenNoErrors(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.SUBAREA_TRANSFER_EQUITY.name());
    form.setTransferEquitySubarea(SUBAREA_KEY);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(SUBAREA_KEY),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isFalse();
    assertThat(errors.hasErrors()).isFalse();
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "not-a-subarea-going-into-change"})
  void hasErrors_whenSubareaTransferEquityWithoutSubareaGoingIntoChange_thenErrorWithMessage(String subarea) {
    form.setChangeType(AddPositionChangeType.SUBAREA_TRANSFER_EQUITY.name());
    form.setTransferEquitySubarea(subarea);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(LicenceType.SEAWARD_PRODUCTION),
        positionStagedPayload,
        Set.of(SUBAREA_KEY),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("transferEquitySubarea", Collections.singletonList("Select the subarea to transfer equity for")));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, names = {"SEAWARD_PRODUCTION", "LANDWARD_PRODUCTION" })
  void hasErrors_whenSubareaTransferEquityExistsOnSubareaOnTransaction_thenErrors(LicenceType licenceType) {
    form.setChangeType(AddPositionChangeType.SUBAREA_TRANSFER_EQUITY.name());
    form.setTransferEquitySubarea(SUBAREA_KEY);
    when(licenceTransactionService.changeExistsOnSubareaOnTransaction(
        SUBAREA_KEY,
        positionStagedPayload.getTargetLicencePosition().getLicenceTransaction(),
        SubareaTransferEquityOperation.class)
    )
        .thenReturn(true);

    var result = addPositionChangeFormValidator.hasErrors(
        form,
        errors,
        correctionForLicenceType(licenceType),
        positionStagedPayload,
        Set.of(SUBAREA_KEY),
        NO_RELINQUISHED_SUBAREAS
    );

    assertThat(result).isTrue();
    assertThat(ValidatorTestingUtil.getErrorsFieldsAndMessages(errors))
        .containsOnly(entry("transferEquitySubarea",
            Collections.singletonList("Subarea transfer equity change already exists for this subarea on this transaction")));
  }
}
