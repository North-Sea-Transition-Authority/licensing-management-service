package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.validation.BindingResult;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.CorrectionHasStatusInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.InvokingUserCanViewCorrectionInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.LicencePositionStagedPayloadRouteUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.form.ChangeFormController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.LicencePositionPartialSurrenderController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.PartialSurrenderCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.SingleBlockSurrender;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.partialsurrender.definearea.PartialSurrenderDefineAreaController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.setequity.LicencePositionSetEquityController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subarea.LicencePositionSubareaChangeStartController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend.LicencePositionSubareaEndController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend.SubareaEndCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaequity.LicencePositionSubareaSetEquityController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareatransferequity.LicencePositionSubareaTransferEquityController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.LicencePositionTransferEquityController;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = LicencePositionAddChangeController.class)
@ActiveProfiles("test")
class LicencePositionAddChangeControllerTest extends AbstractControllerTest {

  @MockitoBean
  private AddPositionChangeFormValidator addPositionChangeFormValidator;

  @MockitoBean
  private PartialSurrenderCorrectionService partialSurrenderCorrectionService;

  @MockitoBean
  private SubareaEndCorrectionService subareaEndCorrectionService;

  private static final String SUBAREA_KEY = "block-id:subarea-id";
  private static final Map<String, String> SUBAREA_OPTIONS = Map.of(SUBAREA_KEY, "Block 30/1 - Subarea A");

  private static final Licence LICENCE = LicenceTestUtil.builder()
      .withId(1)
      .withLicenceReference("P/1")
      .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
      .build();
  private static final Licence CARBON_STORAGE_LICENCE = LicenceTestUtil.builder()
      .withId(2)
      .withLicenceReference("CS/1")
      .withLicenceType(LicenceType.CARBON_STORAGE)
      .build();
  private static final Licence EXPLORATION_LICENCE = LicenceTestUtil.builder()
      .withId(3)
      .withLicenceReference("E/1")
      .withLicenceType(LicenceType.SEAWARD_EXPLORATION)
      .build();
  private static final UUID CORRECTION_ID = UUID.randomUUID();
  private static final UUID POSITION_ID = UUID.randomUUID();
  private static final UUID POSITION_STAGED_PAYLOAD_ID = UUID.randomUUID();
  private static final String VIEW_NAME = "lms/licence/correction/change/addChange";
  private static final LicenceCorrection CORRECTION = LicenceCorrectionTestUtil.newBuilder()
      .withId(CORRECTION_ID)
      .withLicence(LICENCE)
      .build();
  private static final LicencePosition POSITION = LicencePositionTestUtil.newBuilder()
      .withId(POSITION_ID)
      .withLicence(LICENCE)
      .build();
  private static final LicencePositionStagedPayload POSITION_STAGED_PAYLOAD = LicencePositionStagedPayloadTestUtil.newBuilder()
      .withId(POSITION_STAGED_PAYLOAD_ID)
      .withLicenceCorrection(CORRECTION)
      .build();

  private LicenceCorrection givenCorrectionAllocatedToUser() {
    return givenCorrectionAllocatedToUser(LICENCE);
  }

  private LicenceCorrection givenCorrectionAllocatedToUser(Licence licence) {
    var correction = LicenceCorrectionTestUtil.newBuilder().withId(CORRECTION_ID).withLicence(licence).build();
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(correction));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(correction));
    return correction;
  }

  private LicencePosition givenExecutedPosition(LicenceCorrection correction) {
    var licencePosition = LicencePositionTestUtil.newBuilder()
        .withId(POSITION_ID)
        .withLicence(correction.getLicence())
        .build();
    givenCorrectionPosition(new CorrectionPosition.Executed(correction, licencePosition));
    return licencePosition;
  }

  private LicencePositionStagedPayload givenAddedPositionStagedPayload(LicenceCorrection correction) {
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder()
        .withId(POSITION_STAGED_PAYLOAD_ID)
        .withLicenceCorrection(correction)
        .build();
    givenCorrectionPosition(new CorrectionPosition.Staged(positionStagedPayload));
    return positionStagedPayload;
  }

  @Test
  void renderForPosition_whenNotAllocated_forbidden() throws Exception {
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.empty());

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .renderForPosition(new CorrectionPosition.Executed(CORRECTION, POSITION))))
            .with(user(regulatorUser)))
        .andExpect(status().isForbidden());

    verifyNoInteractions(addPositionChangeFormValidator);
  }

  @Test
  void renderForPosition_whenCorrectionIsNotInProgress() throws Exception {
    var correction = LicenceCorrectionTestUtil.newBuilder()
        .withId(CORRECTION_ID)
        .withStatus(LicenceCorrectionStatus.COMPLETE)
        .withLicence(LICENCE)
        .build();
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(correction));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(correction));
    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .renderForPosition(new CorrectionPosition.Executed(correction, POSITION))))
            .with(user(regulatorUser)))
        .andExpect(status().isForbidden())
        .andExpect(status().reason(
            CorrectionHasStatusInterceptorRule.notInExpectedStatusMessage(CORRECTION_ID)
        ));
  }

  @Test
  void renderForPosition_whenCarbonStorage_offersCorrectOptions()
      throws Exception {
    var correction = givenCorrectionAllocatedToUser(CARBON_STORAGE_LICENCE);
    var licencePosition = givenExecutedPosition(correction);

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .renderForPosition(new CorrectionPosition.Executed(correction, licencePosition))))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attributeExists("form"),
            model().attribute("pageTitle", "Add change"),
            model().attribute("pageCaption", CARBON_STORAGE_LICENCE.getLicenceReference()),
            model().attribute("changeTypeOptions", Map.of(
                "SET_EQUITY", "Set equity",
                "TRANSFER_EQUITY", "Transfer equity",
                "PARTIAL_SURRENDER", "Partial surrender",
                "LICENSEE", "Licensee",
                "STORAGE_OPERATOR", "Storage operator",
                "EXPLORATION_OPERATOR", "Exploration operator")),
            model().attribute("backLinkUrl", LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(correction, licencePosition.getId())));
  }

  @Test
  void renderForPosition_whenProductionWithoutRelinquishedSubareas_thenSubareaEndNotOffered() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    when(subareaEquityOptionsService.getSubareaOptions(new CorrectionPosition.Executed(correction, licencePosition))).thenReturn(SUBAREA_OPTIONS);
    when(subareaEndCorrectionService.hasRelinquishedSubareas(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(false);

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .renderForPosition(new CorrectionPosition.Executed(correction, licencePosition))))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attribute("changeTypeOptions", Map.of(
                "ADMINISTRATOR", "Licence administrator",
                "PARTIAL_SURRENDER", "Partial surrender",
                "SUBAREA", "Subarea",
                "LICENSEE", "Licensee",
                "SUBAREA_SET_EQUITY", "Subarea set equity",
                "SUBAREA_TRANSFER_EQUITY", "Subarea transfer equity")),
            model().attribute("subareaSetEquityChangeType", AddPositionChangeType.SUBAREA_SET_EQUITY.name()),
            model().attribute("subareaTransferEquityChangeType", AddPositionChangeType.SUBAREA_TRANSFER_EQUITY.name()),
            model().attribute("subareaOptions", SUBAREA_OPTIONS));
  }

  @Test
  void renderForPosition_whenExploration_offersNothing() throws Exception {
    var correction = givenCorrectionAllocatedToUser(EXPLORATION_LICENCE);
    var licencePosition = givenExecutedPosition(correction);

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .renderForPosition(new CorrectionPosition.Executed(correction, licencePosition))))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attribute("changeTypeOptions", Map.of()));
  }

  @Test
  void submitForPosition_whenInvalid_rendersForm() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(positionStagedPayload);

    var form = new AddPositionChangeForm();
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(false)
    ))
        .thenReturn(true);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, licencePosition), null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attributeExists("form", "changeTypeOptions", "backLinkUrl"));
  }

  @Test
  void submitForPosition_whenStorageOperatorChange_redirectsToStorageOperatorChangeForm() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(positionStagedPayload);

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.STORAGE_OPERATOR.name());
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(false)
    )).thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, licencePosition), null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ChangeFormController.class).addToPosition(
            new CorrectionPosition.Executed(correction, licencePosition),
            AddPositionChangeType.STORAGE_OPERATOR,
            null,
            null,
            null
        ))));
  }

  @Test
  void submitForPosition_whenExplorationOperatorChange_redirectsToExplorationOperatorChangeForm() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var correctionPosition = new CorrectionPosition.Executed(correction, licencePosition);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(correctionPosition)).thenReturn(positionStagedPayload);

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.EXPLORATION_OPERATOR.name());
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(false)
    ))
        .thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(correctionPosition, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ChangeFormController.class).addToPosition(
            correctionPosition,
            AddPositionChangeType.EXPLORATION_OPERATOR,
            null,
            null,
            null
        ))));
  }

  @Test
  void submitForPosition_whenLicenseeChange_redirectsToLicenseeChangeForm() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(positionStagedPayload);

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.LICENSEE.name());
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(false)
    ))
        .thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, licencePosition), null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ChangeFormController.class).addToPosition(
            new CorrectionPosition.Executed(correction, licencePosition),
            AddPositionChangeType.LICENSEE,
            null,
            null,
            null
        ))));
  }

  @Test
  void submitForPosition_whenAdministratorChange_redirectsToAdministratorChangeForm() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(positionStagedPayload);

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.ADMINISTRATOR.name());
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(false)
    ))
        .thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, licencePosition), null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ChangeFormController.class).addToPosition(
            new CorrectionPosition.Executed(correction, licencePosition),
            AddPositionChangeType.ADMINISTRATOR,
            null,
            null,
            null
        ))));
  }

  @Test
  void submitForPosition_whenSetEquity_redirectsToSetEquityForm() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(positionStagedPayload);

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.SET_EQUITY.name());
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(false)
    ))
        .thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, licencePosition), null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicencePositionSetEquityController.class)
            .renderForPosition(new CorrectionPosition.Executed(correction, licencePosition)))));
  }

  @Test
  void submitForPosition_whenTransferEquity_redirectsToTransferEquityForm() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(positionStagedPayload);

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.TRANSFER_EQUITY.name());

    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(false)
    ))
        .thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, licencePosition), null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicencePositionTransferEquityController.class)
            .renderForPosition(new CorrectionPosition.Executed(correction, licencePosition)))));
  }

  @Test
  void submitForPosition_whenCorrectionIsNotInProgress() throws Exception {
    var correction = LicenceCorrectionTestUtil.newBuilder()
        .withId(CORRECTION_ID)
        .withStatus(LicenceCorrectionStatus.COMPLETE)
        .withLicence(LICENCE)
        .build();
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(correction));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(correction));
    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, POSITION), null, null)))
            .with(user(regulatorUser))
            .with(csrf()))
        .andExpect(status().isForbidden())
        .andExpect(status().reason(
            CorrectionHasStatusInterceptorRule.notInExpectedStatusMessage(CORRECTION_ID)
        ));
  }

  @Test
  void render_whenNotAllocatedToUser_forbidden() throws Exception {
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser)).thenReturn(Optional.empty());

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .renderForPosition(new CorrectionPosition.Staged(POSITION_STAGED_PAYLOAD))))
            .with(user(regulatorUser)))
        .andExpect(status().isForbidden())
        .andExpect(status().reason(
            InvokingUserCanViewCorrectionInterceptorRule.notAssignedMessage(CORRECTION_ID, regulatorUser.wuaId()))
        );

    verifyNoInteractions(addPositionChangeFormValidator);
  }

  @Test
  void submitForPosition_whenStagedPositionAndStorageOperatorChange_redirectsToStorageOperatorChangeForm() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var positionStagedPayload = givenAddedPositionStagedPayload(correction);

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.STORAGE_OPERATOR.name());
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(false)
    )).thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Staged(positionStagedPayload), null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(ChangeFormController.class).addToPosition(
            new CorrectionPosition.Staged(positionStagedPayload),
            AddPositionChangeType.STORAGE_OPERATOR,
            null,
            null,
            null
        ))));
  }

  @Test
  void submitForPosition_whenPartialSurrenderOfMoreThanOneBlock_redirectsToSurrenderDetailsForm()
      throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(positionStagedPayload);
    when(partialSurrenderCorrectionService.stageSingleBlockSurrender(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(Optional.empty());

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.PARTIAL_SURRENDER.name());
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(false)
    ))
        .thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, licencePosition), null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicencePositionPartialSurrenderController.class)
            .renderForPosition(new CorrectionPosition.Executed(correction, licencePosition)))));
  }

  @Test
  void submitForPosition_whenPartialSurrenderOfASingleBlock_redirectsToDefineAreaForTheStagedSurrender()
      throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    var stagedPositionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().withId(POSITION_STAGED_PAYLOAD_ID).build();
    var block = FeatureTestUtil.builder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(positionStagedPayload);
    when(partialSurrenderCorrectionService.stageSingleBlockSurrender(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(Optional.of(new SingleBlockSurrender(stagedPositionStagedPayload, block)));

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.PARTIAL_SURRENDER.name());
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(false)
    ))
        .thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, licencePosition), null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(PartialSurrenderDefineAreaController.class)
            .renderDefineArea(CORRECTION, POSITION_STAGED_PAYLOAD, block.getId()))));
  }

  @Test
  void submitForPosition_whenSubarea_redirectsToSubareaChangeStartForm() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(positionStagedPayload);

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.SUBAREA.name());
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(false)
    ))
        .thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, licencePosition), null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicencePositionSubareaChangeStartController.class)
            .renderForPosition(new CorrectionPosition.Executed(correction, licencePosition)))));
  }

  @Test
  void submitForPosition_whenSubareaSetEquityInvalid_rendersFormWithSubareaOptions() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(positionStagedPayload);
    when(subareaEquityOptionsService.getSubareaOptions(new CorrectionPosition.Executed(correction, licencePosition))).thenReturn(SUBAREA_OPTIONS);

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.SUBAREA_SET_EQUITY.name());
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(SUBAREA_OPTIONS.keySet()),
        eq(false)
    ))
        .thenReturn(true);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, licencePosition), null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attribute("subareaOptions", SUBAREA_OPTIONS));
  }

  @Test
  void submitForPosition_whenSubareaSetEquity_redirectsToSubareaSetEquityForm() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(new CorrectionPosition.Executed(correction, licencePosition)))
        .thenReturn(positionStagedPayload);
    when(subareaEquityOptionsService.getSubareaOptions(new CorrectionPosition.Executed(correction, licencePosition))).thenReturn(SUBAREA_OPTIONS);

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.SUBAREA_SET_EQUITY.name());
    form.setSubarea(SUBAREA_KEY);
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(SUBAREA_OPTIONS.keySet()),
        eq(false)
    ))
        .thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, licencePosition), null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicencePositionSubareaSetEquityController.class)
            .renderForPosition(new CorrectionPosition.Executed(correction, licencePosition), SUBAREA_KEY))));
  }

  @Test
  void submitForPosition_whenSubareaTransferEquity_redirectsToSubareaTransferEquityForm() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var correctionPosition = new CorrectionPosition.Executed(correction, licencePosition);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(correctionPosition))
        .thenReturn(positionStagedPayload);
    when(subareaEquityOptionsService.getSubareaOptions(correctionPosition)).thenReturn(SUBAREA_OPTIONS);

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.SUBAREA_TRANSFER_EQUITY.name());
    form.setTransferEquitySubarea(SUBAREA_KEY);
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(SUBAREA_OPTIONS.keySet()),
        eq(false)
    ))
        .thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(correctionPosition, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(
            on(LicencePositionSubareaTransferEquityController.class).renderForPosition(correctionPosition, null),
            Map.of(SubareaOptionArgumentResolver.SUBAREA_KEY, SUBAREA_KEY)
        )));

    verify(subareaEquityOptionsService, never()).getSubareaOptionOrThrow(any(), any());
  }

  @Test
  void renderForPosition_whenProductionWithRelinquishedSubareas_thenOffersSubareaEnd() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var correctionPosition = new CorrectionPosition.Executed(correction, licencePosition);
    when(subareaEndCorrectionService.hasRelinquishedSubareas(correctionPosition)).thenReturn(true);

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .renderForPosition(correctionPosition)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attribute(
                "changeTypeOptions",
                Map.of(
                    "ADMINISTRATOR", "Licence administrator",
                    "PARTIAL_SURRENDER", "Partial surrender",
                    "SUBAREA", "Subarea",
                    "LICENSEE", "Licensee",
                    "SUBAREA_SET_EQUITY", "Subarea set equity",
                    "SUBAREA_TRANSFER_EQUITY", "Subarea transfer equity",
                    "SUBAREA_END", "Subarea end"
                )
            )
        );
  }

  @Test
  void submitForPosition_whenSubareaEnd_redirectsToSubareaEndForm() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var correctionPosition = new CorrectionPosition.Executed(correction, licencePosition);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(correctionPosition))
        .thenReturn(positionStagedPayload);
    when(subareaEndCorrectionService.hasRelinquishedSubareas(correctionPosition)).thenReturn(true);

    var form = new AddPositionChangeForm();
    form.setChangeType(AddPositionChangeType.SUBAREA_END.name());
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(true)
    ))
        .thenReturn(false);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(correctionPosition, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .renderForPosition(correctionPosition))));
  }

  @Test
  void submitForPosition_whenInvalidWithRelinquishedSubareas_thenRendersFormOfferingSubareaEnd() throws Exception {
    var correction = givenCorrectionAllocatedToUser();
    var licencePosition = givenExecutedPosition(correction);
    var correctionPosition = new CorrectionPosition.Executed(correction, licencePosition);
    var positionStagedPayload = LicencePositionStagedPayloadTestUtil.newBuilder().build();
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(licencePosition);
    when(correctionStagedPayloadService.getOrBuildPositionStagedPayload(correctionPosition))
        .thenReturn(positionStagedPayload);
    when(subareaEndCorrectionService.hasRelinquishedSubareas(correctionPosition)).thenReturn(true);

    var form = new AddPositionChangeForm();
    when(addPositionChangeFormValidator.hasErrors(
        eq(form),
        any(BindingResult.class),
        eq(correction),
        eq(positionStagedPayload),
        eq(Set.of()),
        eq(true)
    ))
        .thenReturn(true);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionAddChangeController.class)
            .submitForPosition(correctionPosition, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attribute(
                "changeTypeOptions",
                Map.of(
                    "ADMINISTRATOR", "Licence administrator",
                    "PARTIAL_SURRENDER", "Partial surrender",
                    "SUBAREA", "Subarea",
                    "LICENSEE", "Licensee",
                    "SUBAREA_SET_EQUITY", "Subarea set equity",
                    "SUBAREA_TRANSFER_EQUITY", "Subarea transfer equity",
                    "SUBAREA_END", "Subarea end"
                )
            )
        );
  }
}
