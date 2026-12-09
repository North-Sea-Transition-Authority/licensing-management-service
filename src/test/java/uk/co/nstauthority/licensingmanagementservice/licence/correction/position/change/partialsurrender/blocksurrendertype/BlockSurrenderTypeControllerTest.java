package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.blocksurrendertype;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;
import static uk.co.nstauthority.licensingmanagementservice.util.NotificationBannerTestUtil.notificationBanner;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.validation.BindingResult;
import uk.co.fivium.gisframework.feature.Feature;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.CorrectionHasStatusInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.PartialSurrenderCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.definearea.PartialSurrenderDefineAreaController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.tasklist.PartialSurrenderTaskListController;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.PartialSurrenderOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = BlockSurrenderTypeController.class)
@ActiveProfiles("test")
class BlockSurrenderTypeControllerTest extends AbstractControllerTest {

  private static final Integer LICENCE_ID = 100;
  private static final Licence LICENCE = LicenceTestUtil.builder()
      .withId(LICENCE_ID)
      .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
      .withLicenceReference("P/1")
      .build();
  private static final UUID CORRECTION_ID = UUID.randomUUID();
  private static final UUID POSITION_STAGED_PAYLOAD_ID = UUID.randomUUID();
  private static final UUID POSITION_ID = UUID.randomUUID();
  private static final String LIVE_CHANGE_ID = UUID.randomUUID().toString();
  private static final LicencePosition POSITION = LicencePositionTestUtil.newBuilder()
      .withId(POSITION_ID)
      .withLicence(LICENCE)
      .build();
  private static final LicencePositionChange LIVE_CHANGE = LicencePositionChangeTestUtil.newBuilder()
      .withId(UUID.fromString(LIVE_CHANGE_ID))
      .withLicencePosition(POSITION)
      .withOperations(List.of(LicenceOperation.newPartialSurrenderOperation()
          .withSurrenderedFeatureIds(List.of(UUID.randomUUID()))
          .build()))
      .build();
  private static final LicenceCorrection CORRECTION = LicenceCorrectionTestUtil.newBuilder()
      .withId(CORRECTION_ID)
      .withLicence(LICENCE)
      .build();
  private static final LicencePositionStagedPayload POSITION_STAGED_PAYLOAD = LicencePositionStagedPayloadTestUtil.newBuilder()
      .withId(POSITION_STAGED_PAYLOAD_ID)
      .withLicenceCorrection(CORRECTION)
      .build();
  private static final Feature BLOCK = FeatureTestUtil.builder().withFeatureName("30/1a").build();
  private static final UUID FEATURE_ID = BLOCK.getId();
  private static final String VIEW_NAME = "lms/licence/correction/change/partialSurrender/partialSurrenderType";
  private static final String NOT_ALLOCATED_REASON =
      "Licence correction %s is not assigned to wuaId %s".formatted(CORRECTION_ID, REGULATOR_USER_WUA_ID);
  private static final String LICENCE_TYPE_NOT_ALLOWED_REASON =
      "Licence %s is not of an expected type".formatted(LICENCE_ID);

  @MockitoBean
  private PartialSurrenderCorrectionService partialSurrenderCorrectionService;

  @MockitoBean
  private BlockSurrenderTypeFormValidator blockSurrenderTypeFormValidator;

  @Test
  void renderSurrenderTypeForm_whenNotAllocated_forbidden() throws Exception {
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.empty());

    mockMvc.perform(get(ReverseRouter.route(on(BlockSurrenderTypeController.class)
            .renderSurrenderTypeForm(CORRECTION, POSITION_STAGED_PAYLOAD, FEATURE_ID)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isForbidden(),
            status().reason(NOT_ALLOCATED_REASON));
  }

  @Test
  void renderSurrenderTypeForm_whenCorrectionIsNotInProgress() throws Exception {
    var correction = LicenceCorrectionTestUtil.newBuilder()
        .withId(CORRECTION_ID)
        .withStatus(LicenceCorrectionStatus.COMPLETE)
        .withLicence(LICENCE)
        .build();
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(correction));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(correction));
    mockMvc.perform(get(ReverseRouter.route(on(BlockSurrenderTypeController.class)
            .renderSurrenderTypeForm(correction, POSITION_STAGED_PAYLOAD, FEATURE_ID)))
            .with(user(regulatorUser)))
        .andExpect(status().isForbidden())
        .andExpect(status().reason(
            CorrectionHasStatusInterceptorRule.notInExpectedStatusMessage(CORRECTION_ID)
        ));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, mode = EnumSource.Mode.EXCLUDE, names = {"CARBON_STORAGE", "LANDWARD_PRODUCTION", "SEAWARD_PRODUCTION" })
  void renderSurrenderTypeForm_whenLicenceTypeIsNotAllowed_thenForbidden(LicenceType licenceType) throws Exception {
    var notAllowedLicence = LicenceTestUtil.builder().withId(LICENCE_ID).withLicenceType(licenceType).build();
    var notAllowedCorrection = LicenceCorrectionTestUtil.newBuilder()
        .withId(CORRECTION_ID)
        .withLicence(notAllowedLicence)
        .build();
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(notAllowedCorrection));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(notAllowedCorrection));

    mockMvc.perform(get(ReverseRouter.route(on(BlockSurrenderTypeController.class)
            .renderSurrenderTypeForm(CORRECTION, POSITION_STAGED_PAYLOAD, FEATURE_ID)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isForbidden(),
            status().reason(LICENCE_TYPE_NOT_ALLOWED_REASON));
  }

  @ParameterizedTest
  @EnumSource(value = LicenceType.class, mode = EnumSource.Mode.INCLUDE, names = {"CARBON_STORAGE", "LANDWARD_PRODUCTION", "SEAWARD_PRODUCTION" })
  void renderSurrenderTypeForm_whenLicenceTypeIsAllowed_thenOk(LicenceType licenceType) throws Exception {
    var allowedLicence = LicenceTestUtil.builder()
        .withLicenceType(licenceType)
        .withLicenceReference("P/1")
        .build();
    var correction = LicenceCorrectionTestUtil.newBuilder()
        .withId(CORRECTION_ID)
        .withLicence(allowedLicence)
        .build();
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(correction));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(correction));
    var positionStagedPayload = positionStagedPayload(correction);
    when(licencePositionStagedPayloadService.findById(POSITION_STAGED_PAYLOAD_ID))
        .thenReturn(Optional.of(positionStagedPayload));
    when(partialSurrenderCorrectionService.getSurrenderedBlockFeatureOrThrow(positionStagedPayload, FEATURE_ID))
        .thenReturn(BLOCK);
    when(partialSurrenderCorrectionService.getCommittedPartialSurrender(positionStagedPayload))
        .thenReturn(Optional.empty());

    mockMvc.perform(get(ReverseRouter.route(on(BlockSurrenderTypeController.class)
            .renderSurrenderTypeForm(correction, positionStagedPayload, FEATURE_ID)))
            .with(user(regulatorUser)))
        .andExpect(status().isOk());
  }

  @Test
  void renderSurrenderTypeForm_rendersFormWithBlockNameAndSurrenderTypeOptions() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var positionStagedPayload = positionStagedPayload(correction);
    when(licencePositionStagedPayloadService.findById(POSITION_STAGED_PAYLOAD_ID))
        .thenReturn(Optional.of(positionStagedPayload));
    when(partialSurrenderCorrectionService.getSurrenderedBlockFeatureOrThrow(positionStagedPayload, FEATURE_ID))
        .thenReturn(BLOCK);
    when(partialSurrenderCorrectionService.getCommittedPartialSurrender(positionStagedPayload))
        .thenReturn(Optional.empty());

    mockMvc.perform(get(ReverseRouter.route(on(BlockSurrenderTypeController.class)
            .renderSurrenderTypeForm(correction, positionStagedPayload, FEATURE_ID)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attribute("pageCaption", LICENCE.getLicenceReference()),
            model().attribute("blockName", "Block 30/1a"),
            model().attribute("surrenderTypeOptions", BlockSurrenderType.getOptions()),
            model().attribute("backLinkUrl", taskListUrl()));
  }

  @Test
  void submitSurrenderTypeForm_whenInvalid_rendersFormAndSavesNothing() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var positionStagedPayload = positionStagedPayload(correction);
    when(licencePositionStagedPayloadService.findById(POSITION_STAGED_PAYLOAD_ID)).thenReturn(Optional.of(positionStagedPayload));
    when(partialSurrenderCorrectionService.getSurrenderedBlockFeatureOrThrow(positionStagedPayload, FEATURE_ID))
        .thenReturn(BLOCK);
    when(blockSurrenderTypeFormValidator.hasErrors(any(BlockSurrenderTypeForm.class), any(BindingResult.class)))
        .thenReturn(true);

    mockMvc.perform(post(ReverseRouter.route(on(BlockSurrenderTypeController.class)
            .submitSurrenderTypeForm(correction, positionStagedPayload, FEATURE_ID, null, null, null)))
            .with(user(regulatorUser)).with(csrf()))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attributeExists("form", "blockName", "surrenderTypeOptions"),
            model().attribute("backLinkUrl", taskListUrl()));

    verify(partialSurrenderCorrectionService, never()).setBlockSurrenderType(any(), any(), any());
  }

  @Test
  void submitSurrenderTypeForm_whenCorrectionIsNotInProgress() throws Exception {
    var correction = LicenceCorrectionTestUtil.newBuilder()
        .withId(CORRECTION_ID)
        .withStatus(LicenceCorrectionStatus.COMPLETE)
        .withLicence(LICENCE)
        .build();
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(correction));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(correction));
    mockMvc.perform(post(ReverseRouter.route(on(BlockSurrenderTypeController.class)
            .submitSurrenderTypeForm(correction, POSITION_STAGED_PAYLOAD, FEATURE_ID, null, null, null)))
            .with(user(regulatorUser))
            .with(csrf()))
        .andExpect(status().isForbidden())
        .andExpect(status().reason(
            CorrectionHasStatusInterceptorRule.notInExpectedStatusMessage(CORRECTION_ID)
        ));
  }

  @Test
  void submitSurrenderTypeForm_whenValid_savesTypeAndRedirectsToTaskList() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var positionStagedPayload = positionStagedPayload(correction);
    when(licencePositionStagedPayloadService.findById(POSITION_STAGED_PAYLOAD_ID)).thenReturn(Optional.of(positionStagedPayload));
    when(partialSurrenderCorrectionService.getSurrenderedBlockFeatureOrThrow(positionStagedPayload, FEATURE_ID))
        .thenReturn(BLOCK);
    when(blockSurrenderTypeFormValidator.hasErrors(any(BlockSurrenderTypeForm.class), any(BindingResult.class)))
        .thenReturn(false);

    var form = new BlockSurrenderTypeForm();
    form.setSurrenderType(BlockSurrenderType.FULL_SURRENDER.name());

    mockMvc.perform(post(ReverseRouter.route(on(BlockSurrenderTypeController.class)
            .submitSurrenderTypeForm(correction, positionStagedPayload, FEATURE_ID, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(taskListUrl()));

    verify(partialSurrenderCorrectionService)
        .setBlockSurrenderType(positionStagedPayload, FEATURE_ID, BlockSurrenderType.FULL_SURRENDER);
  }

  @Test
  void submitSurrenderTypeForm_whenPartialSurrender_savesTypeAndRedirectsToDefineArea() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var positionStagedPayload = positionStagedPayload(correction);
    when(licencePositionStagedPayloadService.findById(POSITION_STAGED_PAYLOAD_ID))
        .thenReturn(Optional.of(positionStagedPayload));
    when(partialSurrenderCorrectionService.getSurrenderedBlockFeatureOrThrow(positionStagedPayload, FEATURE_ID))
        .thenReturn(BLOCK);
    when(blockSurrenderTypeFormValidator.hasErrors(any(BlockSurrenderTypeForm.class), any(BindingResult.class)))
        .thenReturn(false);

    var form = new BlockSurrenderTypeForm();
    form.setSurrenderType(BlockSurrenderType.PARTIAL_SURRENDER.name());

    mockMvc.perform(post(ReverseRouter.route(on(BlockSurrenderTypeController.class)
            .submitSurrenderTypeForm(correction, positionStagedPayload, FEATURE_ID, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(defineAreaUrl()));

    verify(partialSurrenderCorrectionService)
        .setBlockSurrenderType(positionStagedPayload, FEATURE_ID, BlockSurrenderType.PARTIAL_SURRENDER);
  }

  @Test
  void renderSurrenderTypeFormForCorrectingChange_whenNotAllocated_forbidden() throws Exception {
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.empty());

    mockMvc.perform(get(correctSurrenderTypeUrl()).with(user(regulatorUser)))
        .andExpectAll(
            status().isForbidden(),
            status().reason(NOT_ALLOCATED_REASON));
  }

  @Test
  void renderSurrenderTypeFormForCorrectingChange_whenLicenceTypeIsNotAllowed_forbidden() throws Exception {
    var notAllowedLicence = LicenceTestUtil.builder()
        .withId(LICENCE_ID)
        .withLicenceType(LicenceType.GAS_STORAGE)
        .build();
    var notAllowedCorrection = LicenceCorrectionTestUtil.newBuilder()
        .withId(CORRECTION_ID)
        .withLicence(notAllowedLicence)
        .build();
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(notAllowedCorrection));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(notAllowedCorrection));

    mockMvc.perform(get(correctSurrenderTypeUrl()).with(user(regulatorUser)))
        .andExpectAll(
            status().isForbidden(),
            status().reason(LICENCE_TYPE_NOT_ALLOWED_REASON));
  }

  @Test
  void renderSurrenderTypeFormForCorrectingChange_whenPositionIsNotOnTheCorrectionLicence_notFound() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var positionOnAnotherLicence = LicencePositionTestUtil.newBuilder()
        .withId(POSITION_ID)
        .withLicence(LicenceTestUtil.builder().withId(LICENCE_ID + 1).build())
        .build();
    when(licencePositionService.findById(POSITION_ID)).thenReturn(Optional.of(positionOnAnotherLicence));
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID))
        .thenThrow(new LmsEntityNotFoundException("licencePosition", POSITION_ID));

    mockMvc.perform(get(correctSurrenderTypeUrl()).with(user(regulatorUser)))
        .andExpect(status().isNotFound());

    verify(partialSurrenderCorrectionService, never())
        .getSurrenderUnderCorrectionOrThrow(correction, POSITION, LIVE_CHANGE_ID);
  }

  @Test
  void renderSurrenderTypeFormForCorrectingChange_prefillsFromTheSurrenderUnderCorrection() throws Exception {
    givenSurrenderUnderCorrection(LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FEATURE_ID))
        .withSurrenderDetails(Map.of(FEATURE_ID, new PartialSurrenderOperation.SurrenderDetails(
            BlockSurrenderType.PARTIAL_SURRENDER, UUID.randomUUID(), List.of())))
        .build());

    var result = mockMvc.perform(get(correctSurrenderTypeUrl()).with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attribute("pageCaption", LICENCE.getLicenceReference()),
            model().attribute("blockName", "Block 30/1a"),
            model().attribute("surrenderTypeOptions", BlockSurrenderType.getOptions()),
            model().attribute("backLinkUrl", correctingChangeTaskListUrl()))
        .andReturn();

    var form = (BlockSurrenderTypeForm) result.getModelAndView().getModel().get("form");
    assertThat(form.getSurrenderType()).isEqualTo(BlockSurrenderType.PARTIAL_SURRENDER.name());
  }

  @Test
  void submitSurrenderTypeFormForCorrectingChange_whenInvalid_rendersFormAndStagesNothing() throws Exception {
    givenSurrenderUnderCorrection(LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FEATURE_ID))
        .build());
    when(blockSurrenderTypeFormValidator.hasErrors(any(BlockSurrenderTypeForm.class), any(BindingResult.class)))
        .thenReturn(true);

    mockMvc.perform(post(submitCorrectSurrenderTypeUrl()).with(user(regulatorUser)).with(csrf()))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attributeExists("form", "blockName", "surrenderTypeOptions"),
            model().attribute("backLinkUrl", correctingChangeTaskListUrl()));

    verify(partialSurrenderCorrectionService, never())
        .correctExistingPartialSurrender(any(), any(), any(), any());
    verify(partialSurrenderCorrectionService, never()).getLiveSurrenderOrThrow(any());
  }

  @Test
  void submitSurrenderTypeFormForCorrectingChange_whenPartialSurrender_stagesAndRedirectsToDefineArea()
      throws Exception {
    var surrenderUnderCorrection = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FEATURE_ID))
        .build();
    var correction = givenSurrenderUnderCorrection(surrenderUnderCorrection);
    var liveSurrender = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderDate(LocalDate.of(2026, Month.AUGUST, 1))
        .withSurrenderedFeatureIds(List.of(FEATURE_ID))
        .build();
    givenLiveSurrender(liveSurrender);
    var corrected = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FEATURE_ID))
        .withSurrenderDetails(Map.of(FEATURE_ID, new PartialSurrenderOperation.SurrenderDetails(
            BlockSurrenderType.PARTIAL_SURRENDER, UUID.randomUUID(), List.of())))
        .build();
    when(partialSurrenderCorrectionService.getOrCreatePartialSurrenderDetails(
        surrenderUnderCorrection, FEATURE_ID, BlockSurrenderType.PARTIAL_SURRENDER))
        .thenReturn(corrected);
    when(partialSurrenderCorrectionService.correctExistingPartialSurrender(
        correction, POSITION, LIVE_CHANGE_ID, corrected)).thenReturn(positionStagedPayload(correction));
    when(blockSurrenderTypeFormValidator.hasErrors(any(BlockSurrenderTypeForm.class), any(BindingResult.class)))
        .thenReturn(false);

    var form = new BlockSurrenderTypeForm();
    form.setSurrenderType(BlockSurrenderType.PARTIAL_SURRENDER.name());

    mockMvc.perform(post(submitCorrectSurrenderTypeUrl()).with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(defineAreaUrl()));

    verify(partialSurrenderCorrectionService)
        .correctExistingPartialSurrender(correction, POSITION, LIVE_CHANGE_ID, corrected);
  }

  @Test
  void submitSurrenderTypeFormForCorrectingChange_whenTheTypeDiffersFromTheLiveChange_thenStagesACorrection()
      throws Exception {
    var surrenderUnderCorrection = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FEATURE_ID))
        .build();
    var correction = givenSurrenderUnderCorrection(surrenderUnderCorrection);
    givenLiveSurrender(LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderDate(LocalDate.of(2026, Month.AUGUST, 1))
        .withSurrenderedFeatureIds(List.of(FEATURE_ID))
        .build());
    // a full surrender still carries a command journey, so the corrected operation differs from the untyped live one
    var corrected = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FEATURE_ID))
        .withSurrenderDetails(Map.of(FEATURE_ID, new PartialSurrenderOperation.SurrenderDetails(
            BlockSurrenderType.FULL_SURRENDER, UUID.randomUUID(), List.of(FEATURE_ID))))
        .build();
    when(partialSurrenderCorrectionService.getOrCreatePartialSurrenderDetails(
        surrenderUnderCorrection, FEATURE_ID, BlockSurrenderType.FULL_SURRENDER))
        .thenReturn(corrected);
    when(blockSurrenderTypeFormValidator.hasErrors(any(BlockSurrenderTypeForm.class), any(BindingResult.class)))
        .thenReturn(false);

    var form = new BlockSurrenderTypeForm();
    form.setSurrenderType(BlockSurrenderType.FULL_SURRENDER.name());

    mockMvc.perform(post(submitCorrectSurrenderTypeUrl()).with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(correctingChangeTaskListUrl()))
        .andExpect(notificationBanner(NotificationBanner.newSuccessBanner()
            .withHeadingContent("Partial surrender type saved")
            .build()));

    verify(partialSurrenderCorrectionService)
        .correctExistingPartialSurrender(correction, POSITION, LIVE_CHANGE_ID, corrected);
  }

  @Test
  void submitSurrenderTypeFormForCorrectingChange_whenTheTypeMatchesTheLiveChange_thenRevertsTheStagedCorrection()
      throws Exception {
    var surrenderUnderCorrection = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FEATURE_ID))
        .build();
    var correction = givenSurrenderUnderCorrection(surrenderUnderCorrection);
    givenLiveSurrender(LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderDate(LocalDate.of(2026, Month.AUGUST, 1))
        .withSurrenderedFeatureIds(List.of(FEATURE_ID))
        .withSurrenderDetails(Map.of(FEATURE_ID, new PartialSurrenderOperation.SurrenderDetails(
            BlockSurrenderType.FULL_SURRENDER, UUID.randomUUID(), List.of(FEATURE_ID))))
        .build());
    // the corrected surrender matches the live one (only the reused command journey id would differ)
    var corrected = LicenceOperation.newPartialSurrenderOperation()
        .withSurrenderedFeatureIds(List.of(FEATURE_ID))
        .withSurrenderDetails(Map.of(FEATURE_ID, new PartialSurrenderOperation.SurrenderDetails(
            BlockSurrenderType.FULL_SURRENDER, UUID.randomUUID(), List.of(FEATURE_ID))))
        .build();
    when(partialSurrenderCorrectionService.getOrCreatePartialSurrenderDetails(
        surrenderUnderCorrection, FEATURE_ID, BlockSurrenderType.FULL_SURRENDER))
        .thenReturn(corrected);
    when(blockSurrenderTypeFormValidator.hasErrors(any(BlockSurrenderTypeForm.class), any(BindingResult.class)))
        .thenReturn(false);

    var form = new BlockSurrenderTypeForm();
    form.setSurrenderType(BlockSurrenderType.FULL_SURRENDER.name());

    mockMvc.perform(post(submitCorrectSurrenderTypeUrl()).with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(correctingChangeTaskListUrl()));

    verify(partialSurrenderCorrectionService)
        .revertPartialSurrenderCorrection(correction, POSITION, corrected);
    verify(partialSurrenderCorrectionService, never())
        .correctExistingPartialSurrender(any(), any(), any(), any());
  }

  private PartialSurrenderOperation givenLiveSurrender(PartialSurrenderOperation liveSurrender) {
    when(partialSurrenderCorrectionService.getLiveSurrenderOrThrow(LIVE_CHANGE_ID)).thenReturn(liveSurrender);
    return liveSurrender;
  }

  private LicenceCorrection givenSurrenderUnderCorrection(PartialSurrenderOperation surrenderUnderCorrection) {
    var correction = givenCorrectionAllocatedToUser();
    when(licencePositionChangeService.findById(LIVE_CHANGE.getId())).thenReturn(Optional.of(LIVE_CHANGE));
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(POSITION);
    when(licencePositionService.findById(POSITION_ID)).thenReturn(Optional.of(POSITION));
    when(partialSurrenderCorrectionService.getSurrenderUnderCorrectionOrThrow(correction, POSITION, LIVE_CHANGE_ID))
        .thenReturn(surrenderUnderCorrection);
    when(partialSurrenderCorrectionService.getSurrenderedBlockFeatureOrThrow(surrenderUnderCorrection, FEATURE_ID))
        .thenReturn(BLOCK);
    return correction;
  }

  private static String correctSurrenderTypeUrl() {
    return ReverseRouter.route(on(BlockSurrenderTypeController.class)
        .renderSurrenderTypeFormForCorrectingChange(CORRECTION, POSITION, LIVE_CHANGE, FEATURE_ID));
  }

  private static String submitCorrectSurrenderTypeUrl() {
    return ReverseRouter.route(on(BlockSurrenderTypeController.class)
        .submitSurrenderTypeFormForCorrectingChange(
            CORRECTION, POSITION, LIVE_CHANGE, FEATURE_ID, null, null, null));
  }

  private static String correctingChangeTaskListUrl() {
    return ReverseRouter.route(on(PartialSurrenderTaskListController.class)
        .renderForCorrectingChange(CORRECTION, POSITION, LIVE_CHANGE, null));
  }

  private LicenceCorrection givenCorrectionAllocatedToUser() {
    var correction = LicenceCorrectionTestUtil.newBuilder().withId(CORRECTION_ID).withLicence(LICENCE).build();
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(correction));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(correction));
    return correction;
  }

  private LicencePositionStagedPayload positionStagedPayload(LicenceCorrection correction) {
    return LicencePositionStagedPayloadTestUtil.newBuilder()
        .withId(POSITION_STAGED_PAYLOAD_ID)
        .withLicenceCorrection(correction)
        .build();
  }

  private static String taskListUrl() {
    return ReverseRouter.route(on(PartialSurrenderTaskListController.class)
        .renderTaskList(CORRECTION, POSITION_STAGED_PAYLOAD, null));
  }

  private static String defineAreaUrl() {
    return ReverseRouter.route(on(PartialSurrenderDefineAreaController.class)
        .renderDefineArea(CORRECTION, POSITION_STAGED_PAYLOAD, FEATURE_ID));
  }
}
