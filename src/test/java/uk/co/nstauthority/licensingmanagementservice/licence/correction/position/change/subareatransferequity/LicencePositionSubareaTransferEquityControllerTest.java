package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareatransferequity;

import static org.hamcrest.Matchers.isA;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.CorrectionHasStatusInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrection;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.LicencePositionAddChangeController;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOption;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.LicencePositionTransferEquityForm;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity.TransferEquityCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.LicencePositionState;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.spatial.LicencePositionSpatialService;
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
            model().attribute("form", isA(LicencePositionTransferEquityForm.class)),
            model().attribute("licenseeOptions", transferFromOptions),
            model().attribute("transferToOptions", transferToOptions),
            model().attribute("backLinkUrl", ReverseRouter.route(on(LicencePositionAddChangeController.class)
                .renderForPosition(CORRECTION_POSITION))));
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
  }

  private void givenCorrectionAllocatedToUser() {
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(CORRECTION));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(CORRECTION));
  }
}
