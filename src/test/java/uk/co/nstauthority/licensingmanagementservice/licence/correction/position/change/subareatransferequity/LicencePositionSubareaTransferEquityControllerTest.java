package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareatransferequity;

import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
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
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitRestController;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.fds.searchselector.SearchSelectorService;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.LicencePositionStagedPayloadRouteUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.LicencePositionAddChangeController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.LicencePositionTransferEquityForm;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.LicencePositionTransferEquityFormValidator;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.TransferEquityCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.TransferEquitySummaryRow;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.TransferEquityWithdrawForm;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.TransferEquityWithdrawFormValidator;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaTransferEquityOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.TransferEquityHoldingView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.spatial.LicencePositionSpatialService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = LicencePositionSubareaTransferEquityController.class)
@ActiveProfiles("test")
class LicencePositionSubareaTransferEquityControllerTest extends AbstractControllerTest {

  private static final Licence LICENCE = LicenceTestUtil.builder()
      .withId(10)
      .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
      .withLicenceReference("P/1")
      .build();
  private static final UUID CORRECTION_ID = UUID.randomUUID();
  private static final UUID POSITION_ID = UUID.randomUUID();
  private static final LicenceCorrection CORRECTION = LicenceCorrectionTestUtil.newBuilder()
      .withId(CORRECTION_ID)
      .withLicence(LICENCE)
      .build();
  private static final LicencePosition POSITION = LicencePositionTestUtil.newBuilder()
      .withId(POSITION_ID)
      .withLicence(LICENCE)
      .build();
  private static final CorrectionPosition CORRECTION_POSITION = new CorrectionPosition.Executed(CORRECTION, POSITION);
  private static final LicencePositionStagedPayload POSITION_STAGED_PAYLOAD = LicencePositionStagedPayloadTestUtil.newBuilder()
      .withId(UUID.randomUUID())
      .withLicenceCorrection(CORRECTION)
      .build();
  private static final CorrectionPosition STAGED_CORRECTION_POSITION = new CorrectionPosition.Staged(POSITION_STAGED_PAYLOAD);
  private static final UUID BLOCK_FEATURE_ID = UUID.randomUUID();
  private static final SubareaDetails SUBAREA = new SubareaDetails(UUID.randomUUID(), "Subarea A", "A");
  private static final SubareaOption SUBAREA_OPTION = new SubareaOption(
      FeatureTestUtil.builder().withId(BLOCK_FEATURE_ID).withFeatureName("30/1").build(),
      SUBAREA
  );
  private static final String SUBAREA_KEY = SUBAREA_OPTION.key();

  @MockitoBean
  private LicencePositionSpatialService licencePositionSpatialService;

  @MockitoBean
  private TransferEquityCorrectionService transferEquityCorrectionService;

  @MockitoBean
  private SubareaTransferEquityCorrectionService subareaTransferEquityCorrectionService;

  @MockitoBean
  private LicencePositionTransferEquityFormValidator validator;

  @MockitoBean
  private TransferEquityWithdrawFormValidator withdrawValidator;

  @MockitoBean
  private OrganisationUnitQueryService organisationUnitQueryService;

  @Test
  void renderForPosition_whenSubareaGoesIntoChange_rendersFormWithSubareaHolders() throws Exception {
    givenCorrectionAllocatedToUser();
    givenCorrectionPosition(CORRECTION_POSITION);
    when(subareaEquityOptionsService.getSubareaOptionOrThrow(CORRECTION_POSITION, SUBAREA_KEY)).thenReturn(SUBAREA_OPTION);
    var holdings = Map.of(1, new BigDecimal("60"), 2, new BigDecimal("40"), 3, BigDecimal.ZERO);
    var positionState = LicencePositionState.EMPTY.withSubareaEquity(BLOCK_FEATURE_ID, SUBAREA, holdings);
    when(licencePositionSpatialService.getStateGoingIntoChange(CORRECTION, POSITION_ID, null)).thenReturn(positionState);
    var transferFromOptions = Map.of("1", "Org 1 (60%)", "2", "Org 2 (40%)");
    var transferToOptions = Map.of("1", "Org 1 (60%)", "2", "Org 2 (40%)", "3", "Org 3 (0%)");
    when(transferEquityCorrectionService.getLicenseeOptions(holdings)).thenReturn(transferFromOptions);
    when(transferEquityCorrectionService.getTransferToOptions(holdings)).thenReturn(transferToOptions);

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .renderForPosition(CORRECTION_POSITION, SUBAREA_OPTION)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name("lms/licence/correction/transferEquity"),
            model().attribute("pageTitle", "Add equity transfer"),
            model().attribute("pageCaption", "P/1 - Block 30/1 - Subarea A"),
            model().attribute("form", hasProperty("transferringToNewOrganisation", is(false))),
            model().attribute("licenseeOptions", transferFromOptions),
            model().attribute("transferToOptions", transferToOptions),
            model().attribute("transferToNewOrganisationUrl", transferToNewOrganisationUrl()),
            model().attribute("newOrganisationSearchUrl",
                SearchSelectorService.route(on(OrganisationUnitRestController.class).searchOrganisationUnits(null))),
            model().attribute("backLinkUrl", ReverseRouter.route(on(LicencePositionAddChangeController.class)
                .renderForPosition(CORRECTION_POSITION))));
  }

  @Test
  void renderForPosition_whenTransferringToNewOrganisation_thenFormIsOnTheNewOrganisationRoute() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    var holdings = Map.of(1, new BigDecimal("60"), 2, new BigDecimal("40"), 3, BigDecimal.ZERO);
    var positionState = LicencePositionState.EMPTY.withSubareaEquity(BLOCK_FEATURE_ID, SUBAREA, holdings);
    when(licencePositionSpatialService.getStateGoingIntoChange(CORRECTION, POSITION_ID, null)).thenReturn(positionState);
    var transferFromOptions = Map.of("1", "Org 1 (60%)", "2", "Org 2 (40%)");
    var transferToOptions = Map.of("1", "Org 1 (60%)", "2", "Org 2 (40%)", "3", "Org 3 (0%)");
    when(transferEquityCorrectionService.getLicenseeOptions(holdings)).thenReturn(transferFromOptions);
    when(transferEquityCorrectionService.getTransferToOptions(holdings)).thenReturn(transferToOptions);

    mockMvc.perform(get(transferToNewOrganisationUrl()).with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name("lms/licence/correction/transferEquity"),
            model().attribute("pageTitle", "Add equity transfer"),
            model().attribute("pageCaption", "P/1 - Block 30/1 - Subarea A"),
            model().attribute("form", hasProperty("transferringToNewOrganisation", is(true))),
            model().attribute("licenseeOptions", transferFromOptions),
            model().attribute("transferToOptions", transferToOptions),
            model().attribute("transferToNewOrganisationUrl", transferToNewOrganisationUrl()),
            model().attribute("newOrganisationSearchUrl",
                SearchSelectorService.route(on(OrganisationUnitRestController.class).searchOrganisationUnits(null))),
            model().attribute("preselectedNewOrganisationTransferTo", Map.of()),
            model().attribute("backLinkUrl", ReverseRouter.route(on(LicencePositionAddChangeController.class)
                .renderForPosition(CORRECTION_POSITION))));
  }

  @Test
  void submitForPosition_whenTransferringToNewOrganisation_addsTransferToThatOrganisation() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    var holdings = Map.of(1, new BigDecimal("60"), 2, new BigDecimal("40"));
    when(licencePositionSpatialService.getStateGoingIntoChange(CORRECTION, POSITION_ID, null))
        .thenReturn(stateWithSubareaHoldingsAndLicensee(holdings, 3));
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of());
    var form = new LicencePositionTransferEquityForm();
    form.setTransferFrom("1");
    form.setTransferTo("3");
    form.setNewOrganisationTransferTo("7");
    form.getEquity().setInputValue("25");
    when(validator.hasErrors(eq(form), any(BindingResult.class), eq(holdings), eq(Set.of(3)))).thenReturn(false);
    when(subareaTransferEquityCorrectionService.getWithdrawApplicable(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(false));

    mockMvc.perform(post(transferToNewOrganisationUrl())
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection());

    var addedOperation = LicenceOperation.newSubareaTransferEquityOperation()
        .withBlockFeatureId(BLOCK_FEATURE_ID)
        .withSubarea(SUBAREA)
        .withTransferFrom(1)
        .withTransferTo(7)
        .withEquity(new BigDecimal("25"))
        .build();
    verify(subareaTransferEquityCorrectionService)
        .commitSubareaTransferEquity(CORRECTION_POSITION, SUBAREA_OPTION, List.of(addedOperation));
  }

  @Test
  void submitForPosition_whenInvalidOnNewOrganisationRoute_thenKeepsTheChosenOrganisation() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    var holdings = Map.of(1, new BigDecimal("100"));
    when(licencePositionSpatialService.getStateGoingIntoChange(CORRECTION, POSITION_ID, null))
        .thenReturn(stateWithSubareaHoldingsAndLicensee(holdings, 3));
    var form = new LicencePositionTransferEquityForm();
    form.setNewOrganisationTransferTo("7");
    when(validator.hasErrors(eq(form), any(BindingResult.class), eq(holdings), eq(Set.of(3)))).thenReturn(true);
    when(organisationUnitQueryService.getOrganisationUnitSelectOption("7")).thenReturn(Map.of("7", "Org 7"));

    mockMvc.perform(post(transferToNewOrganisationUrl())
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpectAll(
            status().isOk(),
            model().attribute("form", hasProperty("transferringToNewOrganisation", is(true))),
            model().attribute("preselectedNewOrganisationTransferTo", Map.of("7", "Org 7")));
  }

  @Test
  void renderForPosition_whenSubareaUnknown_thenNotFound() throws Exception {
    givenCorrectionAllocatedToUser();
    givenCorrectionPosition(CORRECTION_POSITION);
    when(subareaEquityOptionsService.getSubareaOptionOrThrow(CORRECTION_POSITION, SUBAREA_KEY))
        .thenThrow(new LmsEntityNotFoundException("subarea", SUBAREA_KEY));

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .renderForPosition(CORRECTION_POSITION, SUBAREA_OPTION)))
            .with(user(regulatorUser)))
        .andExpect(status().isNotFound());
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

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .renderForPosition(new CorrectionPosition.Executed(correction, POSITION), SUBAREA_OPTION)))
            .with(user(regulatorUser)))
        .andExpect(status().isForbidden())
        .andExpect(status().reason(
            CorrectionHasStatusInterceptorRule.notInExpectedStatusMessage(CORRECTION_ID)
        ));

    verifyNoInteractions(subareaEquityOptionsService);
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

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .submitForPosition(new CorrectionPosition.Executed(correction, POSITION), SUBAREA_OPTION, null, null, null)))
            .with(user(regulatorUser))
            .with(csrf()))
        .andExpect(status().isForbidden())
        .andExpect(status().reason(
            CorrectionHasStatusInterceptorRule.notInExpectedStatusMessage(CORRECTION_ID)
        ));

    verify(subareaTransferEquityCorrectionService, never()).commitSubareaTransferEquity(any(), any(), any());
  }

  @Test
  void renderForPosition_whenStagedPositionAndLicenceIsCarbonStorage_forbidden() throws Exception {
    var carbonStorageCorrection = LicenceCorrectionTestUtil.newBuilder()
        .withId(CORRECTION_ID)
        .withLicence(LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build())
        .build();
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(carbonStorageCorrection));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(carbonStorageCorrection));

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .renderForPosition(STAGED_CORRECTION_POSITION, SUBAREA_OPTION)))
            .with(user(regulatorUser)))
        .andExpect(status().isForbidden());

    verifyNoInteractions(subareaEquityOptionsService);
  }

  @Test
  void renderForPosition_whenStagedPositionAndNotAllocated_forbidden() throws Exception {
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.empty());

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .renderForPosition(STAGED_CORRECTION_POSITION, SUBAREA_OPTION)))
            .with(user(regulatorUser)))
        .andExpect(status().isForbidden());

    verifyNoInteractions(subareaEquityOptionsService);
  }

  @Test
  void renderForPosition_whenTransfersAlreadyAdded_thenBackLinkIsTheSummary() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    when(licencePositionSpatialService.getStateGoingIntoChange(CORRECTION, POSITION_ID, null))
        .thenReturn(LicencePositionState.EMPTY);
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(operation(1, 2, 10)));

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .renderForPosition(CORRECTION_POSITION, SUBAREA_OPTION)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            model().attribute("backLinkUrl", ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
                .renderSummaryForPosition(CORRECTION_POSITION, SUBAREA_OPTION))));
  }

  @Test
  void submitForPosition_whenValid_addsTransferToSubareaAndRedirectsToSummary() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    var holdings = Map.of(1, new BigDecimal("60"), 2, new BigDecimal("40"));
    when(licencePositionSpatialService.getStateGoingIntoChange(CORRECTION, POSITION_ID, null))
        .thenReturn(stateWithSubareaHoldingsAndLicensee(holdings, 3));
    var committedOperation = operation(1, 2, 10);
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(committedOperation));
    var form = new LicencePositionTransferEquityForm();
    form.setTransferFrom("1");
    form.setTransferTo("3");
    form.getEquity().setInputValue("25.5");
    when(validator.hasErrors(eq(form), any(BindingResult.class), eq(holdings), eq(Set.of(3)))).thenReturn(false);
    when(subareaTransferEquityCorrectionService.getWithdrawApplicable(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(false, false));

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .submitForPosition(CORRECTION_POSITION, SUBAREA_OPTION, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .renderSummaryForPosition(CORRECTION_POSITION, SUBAREA_OPTION))));

    var addedOperation = LicenceOperation.newSubareaTransferEquityOperation()
        .withBlockFeatureId(BLOCK_FEATURE_ID)
        .withSubarea(SUBAREA)
        .withTransferFrom(1)
        .withTransferTo(3)
        .withEquity(new BigDecimal("25.5"))
        .build();
    verify(subareaTransferEquityCorrectionService).commitSubareaTransferEquity(
        CORRECTION_POSITION,
        SUBAREA_OPTION,
        List.of(committedOperation, addedOperation)
    );
  }

  @Test
  void submitForPosition_whenStagedPosition_addsTransferToSubareaAndRedirectsToSummary() throws Exception {
    givenCorrectionAllocatedToUser();
    givenCorrectionPosition(STAGED_CORRECTION_POSITION);
    when(subareaEquityOptionsService.getSubareaOptionOrThrow(STAGED_CORRECTION_POSITION, SUBAREA_KEY))
        .thenReturn(SUBAREA_OPTION);
    var holdings = Map.of(1, new BigDecimal("60"), 2, new BigDecimal("40"));
    when(licencePositionSpatialService.getStateGoingIntoChange(CORRECTION, STAGED_CORRECTION_POSITION.positionId(), null))
        .thenReturn(stateWithSubareaHoldingsAndLicensee(holdings, 3));
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(STAGED_CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of());
    var form = new LicencePositionTransferEquityForm();
    form.setTransferFrom("1");
    form.setTransferTo("3");
    form.getEquity().setInputValue("10");
    when(validator.hasErrors(eq(form), any(BindingResult.class), eq(holdings), eq(Set.of(3)))).thenReturn(false);
    when(subareaTransferEquityCorrectionService.getWithdrawApplicable(STAGED_CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(false));

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .submitForPosition(STAGED_CORRECTION_POSITION, SUBAREA_OPTION, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .renderSummaryForPosition(STAGED_CORRECTION_POSITION, SUBAREA_OPTION))));

    verify(subareaTransferEquityCorrectionService).commitSubareaTransferEquity(
        STAGED_CORRECTION_POSITION,
        SUBAREA_OPTION,
        List.of(operation(1, 3, 10))
    );
  }

  @Test
  void submitForPosition_whenInvalid_rendersFormAndDoesNotPersist() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    var holdings = Map.of(1, new BigDecimal("100"));
    when(licencePositionSpatialService.getStateGoingIntoChange(CORRECTION, POSITION_ID, null))
        .thenReturn(stateWithSubareaHoldingsAndLicensee(holdings, 3));
    var form = new LicencePositionTransferEquityForm();
    form.setTransferFrom("1");
    when(validator.hasErrors(eq(form), any(BindingResult.class), eq(holdings), eq(Set.of(3)))).thenReturn(true);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .submitForPosition(CORRECTION_POSITION, SUBAREA_OPTION, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpectAll(
            status().isOk(),
            view().name("lms/licence/correction/transferEquity"),
            model().attribute("pageCaption", "P/1 - Block 30/1 - Subarea A"),
            model().attribute("form", form));

    verify(subareaTransferEquityCorrectionService, never()).commitSubareaTransferEquity(any(), any(), any());
  }

  @Test
  void submitForPosition_whenTransferorHoldsNoEquityAfterTransfer_redirectsToWithdraw() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    var holdings = Map.of(1, new BigDecimal("60"), 2, new BigDecimal("40"));
    when(licencePositionSpatialService.getStateGoingIntoChange(CORRECTION, POSITION_ID, null))
        .thenReturn(stateWithSubareaHoldingsAndLicensee(holdings, 3));
    var committedOperation = operation(2, 1, 10);
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(committedOperation));
    var form = new LicencePositionTransferEquityForm();
    form.setTransferFrom("1");
    form.setTransferTo("2");
    form.getEquity().setInputValue("60");
    when(validator.hasErrors(eq(form), any(BindingResult.class), eq(holdings), eq(Set.of(3)))).thenReturn(false);
    when(subareaTransferEquityCorrectionService.getWithdrawApplicable(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(false, true));

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .submitForPosition(CORRECTION_POSITION, SUBAREA_OPTION, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(withdrawUrl(1)))
        .andExpect(flash().attributeCount(0));

    verify(subareaTransferEquityCorrectionService).commitSubareaTransferEquity(
        CORRECTION_POSITION,
        SUBAREA_OPTION,
        List.of(committedOperation, operation(1, 2, 60))
    );
  }

  @Test
  void renderWithdrawForPosition_rendersWithdrawPageWithPreviousAnswer() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    var operation = LicenceOperation.newSubareaTransferEquityOperation()
        .withBlockFeatureId(BLOCK_FEATURE_ID)
        .withSubarea(SUBAREA)
        .withTransferFrom(1)
        .withTransferTo(2)
        .withEquity(BigDecimal.TEN)
        .withRetainBeneficialInterest(true)
        .build();
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(operation));
    when(transferEquityCorrectionService.getTransferEquityViews(List.of(operation)))
        .thenReturn(List.of(new TransferEquityHoldingView("Org one", "Org two", BigDecimal.TEN, true)));

    mockMvc.perform(get(withdrawUrl(0)).with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name("lms/licence/correction/transferEquityWithdraw"),
            model().attribute("pageCaption", "P/1 - Block 30/1 - Subarea A"),
            model().attribute("form", hasProperty("retainBeneficialInterest", is(true))),
            model().attribute("organisationName", "Org one"),
            model().attribute("beneficialInterestSubject", "Block 30/1 - Subarea A"),
            model().attribute("submitUrl", withdrawUrl(0)),
            model().attribute("backLinkUrl", summaryUrl()));
  }

  @Test
  void renderWithdrawForPosition_whenIndexOutOfRange_redirectsToSummary() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of());

    mockMvc.perform(get(withdrawUrl(0)).with(user(regulatorUser)))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(summaryUrl()));
  }

  @Test
  void submitWithdrawForPosition_whenValid_persistsRetentionAndRedirectsToSummary() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    var otherOperation = operation(2, 3, 5);
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(operation(1, 2, 10), otherOperation));
    var form = withdrawForm(false);
    when(withdrawValidator.hasErrors(eq(form), any(BindingResult.class))).thenReturn(false);

    mockMvc.perform(post(withdrawUrl(0)).with(user(regulatorUser)).with(csrf()).flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(summaryUrl()));

    verify(subareaTransferEquityCorrectionService).commitSubareaTransferEquity(
        CORRECTION_POSITION,
        SUBAREA_OPTION,
        List.of(operation(1, 2, 10).withRetainBeneficialInterest(false), otherOperation)
    );
  }

  @Test
  void submitWithdrawForPosition_whenInvalid_rendersWithdrawPageAndDoesNotPersist() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    var operation = operation(1, 2, 10);
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(operation));
    when(transferEquityCorrectionService.getTransferEquityViews(List.of(operation)))
        .thenReturn(List.of(new TransferEquityHoldingView("Org one", "Org two", BigDecimal.TEN, null)));
    var form = new TransferEquityWithdrawForm();
    when(withdrawValidator.hasErrors(eq(form), any(BindingResult.class))).thenReturn(true);

    mockMvc.perform(post(withdrawUrl(0)).with(user(regulatorUser)).with(csrf()).flashAttr("form", form))
        .andExpectAll(
            status().isOk(),
            view().name("lms/licence/correction/transferEquityWithdraw"),
            model().attribute("pageCaption", "P/1 - Block 30/1 - Subarea A"),
            model().attribute("form", form),
            model().attribute("organisationName", "Org one"),
            model().attribute("beneficialInterestSubject", "Block 30/1 - Subarea A"),
            model().attribute("submitUrl", withdrawUrl(0)),
            model().attribute("backLinkUrl", summaryUrl()));

    verify(subareaTransferEquityCorrectionService, never()).commitSubareaTransferEquity(any(), any(), any());
  }

  @Test
  void submitWithdrawForPosition_whenIndexOutOfRange_redirectsToSummaryAndDoesNotPersist() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of());
    var form = withdrawForm(true);

    mockMvc.perform(post(withdrawUrl(0)).with(user(regulatorUser)).with(csrf()).flashAttr("form", form))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(summaryUrl()));

    verify(subareaTransferEquityCorrectionService, never()).commitSubareaTransferEquity(any(), any(), any());
  }

  @Test
  void renderSummaryForPosition_rendersTheSubareasTransfers() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    var operations = List.of(operation(1, 2, 10), operation(2, 3, 5));
    var views = List.of(
        new TransferEquityHoldingView("Org one", "Org two", BigDecimal.TEN, null),
        new TransferEquityHoldingView("Org two", "Org three", BigDecimal.valueOf(5), null)
    );
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(operations);
    when(transferEquityCorrectionService.getTransferEquityViews(operations)).thenReturn(views);
    when(subareaTransferEquityCorrectionService.getWithdrawApplicable(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(true, false));

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .renderSummaryForPosition(CORRECTION_POSITION, SUBAREA_OPTION)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name("lms/licence/correction/transferEquitySummary"),
            model().attribute("pageTitle", "Transfer equity"),
            model().attribute("pageCaption", "P/1 - Block 30/1 - Subarea A"),
            model().attribute("transferEquityRows", List.of(
                new TransferEquitySummaryRow(views.get(0), removeUrl(0), withdrawUrl(0), true),
                new TransferEquitySummaryRow(views.get(1), removeUrl(1), withdrawUrl(1), false))),
            model().attribute("addTransferUrl", ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
                .renderForPosition(CORRECTION_POSITION, SUBAREA_OPTION))),
            model().attribute("backLinkUrl", LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(CORRECTION_POSITION)),
            model().attribute("saveAndContinueUrl", LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(CORRECTION_POSITION)));
  }

  @Test
  void removeForPosition_whenIndexInRange_thenRemovesThatTransferAndRedirectsToSummary() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(operation(1, 2, 10), operation(2, 3, 5)));

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .removeForPosition(CORRECTION_POSITION, SUBAREA_OPTION, 0, null)))
            .with(user(regulatorUser)).with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .renderSummaryForPosition(CORRECTION_POSITION, SUBAREA_OPTION))))
        .andExpect(flash().attribute("notificationBanner", NotificationBanner.newSuccessBanner()
            .withHeadingContent("Equity transfer removed")
            .build()));

    verify(subareaTransferEquityCorrectionService)
        .commitSubareaTransferEquity(CORRECTION_POSITION, SUBAREA_OPTION, List.of(operation(2, 3, 5)));
  }

  @Test
  void removeForPosition_whenIndexOutOfRange_thenCommitsNothing() throws Exception {
    givenCorrectionAllocatedToUser();
    givenSubareaOnPosition();
    when(subareaTransferEquityCorrectionService.getCommittedSubareaTransferEquityOperations(CORRECTION_POSITION, SUBAREA_OPTION))
        .thenReturn(List.of(operation(1, 2, 10)));

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
            .removeForPosition(CORRECTION_POSITION, SUBAREA_OPTION, 1, null)))
            .with(user(regulatorUser)).with(csrf()))
        .andExpect(status().is3xxRedirection());

    verify(subareaTransferEquityCorrectionService, never()).commitSubareaTransferEquity(any(), any(), any());
  }

  private void givenSubareaOnPosition() {
    givenCorrectionPosition(CORRECTION_POSITION);
    when(subareaEquityOptionsService.getSubareaOptionOrThrow(CORRECTION_POSITION, SUBAREA_KEY)).thenReturn(SUBAREA_OPTION);
  }

  private static String removeUrl(int index) {
    return ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
        .removeForPosition(CORRECTION_POSITION, SUBAREA_OPTION, index, null));
  }

  private static String withdrawUrl(int index) {
    return ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
        .renderWithdrawForPosition(CORRECTION_POSITION, SUBAREA_OPTION, index));
  }

  private static String transferToNewOrganisationUrl() {
    return ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
        .renderNewOrganisationForPosition(CORRECTION_POSITION, SUBAREA_OPTION));
  }

  private static String summaryUrl() {
    return ReverseRouter.route(on(LicencePositionSubareaTransferEquityController.class)
        .renderSummaryForPosition(CORRECTION_POSITION, SUBAREA_OPTION));
  }

  private static TransferEquityWithdrawForm withdrawForm(boolean retainBeneficialInterest) {
    var form = new TransferEquityWithdrawForm();
    form.setRetainBeneficialInterest(retainBeneficialInterest);
    return form;
  }

  private static LicencePositionState stateWithSubareaHoldingsAndLicensee(Map<Integer, BigDecimal> holdings, int licenseeId) {
    return LicencePositionState.EMPTY
        .withSubareaEquity(BLOCK_FEATURE_ID, SUBAREA, holdings)
        .withLicenseeIds(List.of(licenseeId), Collections.emptyList());
  }

  private static SubareaTransferEquityOperation operation(int transferFrom, int transferTo, int equity) {
    return LicenceOperation.newSubareaTransferEquityOperation()
        .withBlockFeatureId(BLOCK_FEATURE_ID)
        .withSubarea(SUBAREA)
        .withTransferFrom(transferFrom)
        .withTransferTo(transferTo)
        .withEquity(BigDecimal.valueOf(equity))
        .build();
  }

  private void givenCorrectionAllocatedToUser() {
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(CORRECTION));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(CORRECTION));
  }
}
