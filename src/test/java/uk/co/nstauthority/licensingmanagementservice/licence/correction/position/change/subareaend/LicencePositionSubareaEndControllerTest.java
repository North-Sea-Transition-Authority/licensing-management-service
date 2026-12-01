package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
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

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.validation.BindingResult;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.CorrectionHasStatusInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.change.LicencePositionChangeIsOfTypeRule;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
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
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePosition;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChange;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@ContextConfiguration(classes = {LicencePositionSubareaEndController.class, LicencePositionChangeIsOfTypeRule.class})
@ActiveProfiles("test")
class LicencePositionSubareaEndControllerTest extends AbstractControllerTest {

  private static final String VIEW_NAME = "lms/licence/correction/change/subareaend/subareaEnd";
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
  private static final LicencePositionStagedPayload POSITION_STAGED_PAYLOAD = LicencePositionStagedPayloadTestUtil.newBuilder()
      .withId(UUID.randomUUID())
      .withLicenceCorrection(CORRECTION)
      .build();
  private static final SubareaOption RELINQUISHED_SUBAREA = new SubareaOption(
      FeatureTestUtil.builder().withId(UUID.randomUUID()).withFeatureName("30/1").build(),
      new SubareaDetails(UUID.randomUUID(), "Subarea A", "A")
  );
  private static final Map<String, String> SUBAREA_OPTIONS = Map.of(
      RELINQUISHED_SUBAREA.key(), "Block 30/1 - Subarea A"
  );
  private static final String CHANGE_ID = UUID.randomUUID().toString();
  private static final CorrectionPosition EXECUTED_POSITION = new CorrectionPosition.Executed(CORRECTION, POSITION);
  private static final SubareaEndOperation SUBAREA_END = new SubareaEndOperation(
      RELINQUISHED_SUBAREA.feature().getId(),
      RELINQUISHED_SUBAREA.subarea()
  );
  private static final LicencePositionChange LIVE_CHANGE = LicencePositionChangeTestUtil.newBuilder()
      .withId(UUID.randomUUID())
      .withLicencePosition(POSITION)
      .withOperations(List.of(SUBAREA_END))
      .build();

  @MockitoBean
  private SubareaEndCorrectionService subareaEndCorrectionService;

  @MockitoBean
  private SubareaEndFormValidator subareaEndFormValidator;

  @Test
  void renderForPosition_whenRelinquishedSubareas_thenRendersForm() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    var correctionPosition = givenCorrectionPosition(new CorrectionPosition.Executed(CORRECTION, POSITION));
    when(subareaEndCorrectionService.getRelinquishedSubareas(correctionPosition)).thenReturn(List.of(RELINQUISHED_SUBAREA));

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .renderForPosition(correctionPosition)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attributeExists("form"),
            model().attribute("pageCaption", "P/1"),
            model().attribute("subareaOptions", SUBAREA_OPTIONS),
            model().attribute(
                "backLinkUrl",
                ReverseRouter.route(on(LicencePositionAddChangeController.class)
                    .renderForPosition(correctionPosition))
            )
        );
  }

  @Test
  void renderForPosition_whenNoRelinquishedSubareas_thenNotFound() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    var correctionPosition = givenCorrectionPosition(new CorrectionPosition.Executed(CORRECTION, POSITION));
    when(subareaEndCorrectionService.getRelinquishedSubareas(correctionPosition)).thenReturn(List.of());

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .renderForPosition(correctionPosition)))
            .with(user(regulatorUser)))
        .andExpect(status().isNotFound());
  }

  @Test
  void renderForPosition_whenLicenceIsNotProduction_forbidden() throws Exception {
    var carbonStorageCorrection = LicenceCorrectionTestUtil.newBuilder()
        .withId(CORRECTION_ID)
        .withLicence(LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build())
        .build();
    givenCorrectionAllocatedToUser(carbonStorageCorrection);

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .renderForPosition(new CorrectionPosition.Executed(carbonStorageCorrection, POSITION))))
            .with(user(regulatorUser)))
        .andExpect(status().isForbidden());

    verifyNoInteractions(subareaEndCorrectionService);
  }

  @Test
  void renderForPosition_whenNotAllocated_forbidden() throws Exception {
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.empty());

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .renderForPosition(new CorrectionPosition.Executed(CORRECTION, POSITION))))
            .with(user(regulatorUser)))
        .andExpect(status().isForbidden());

    verifyNoInteractions(subareaEndCorrectionService);
  }

  @Test
  void renderForPosition_whenCorrectionIsNotInProgress() throws Exception {
    var completeCorrection = givenCompleteCorrectionAllocatedToUser();

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .renderForPosition(new CorrectionPosition.Executed(completeCorrection, POSITION))))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isForbidden(),
            status().reason(CorrectionHasStatusInterceptorRule.notInExpectedStatusMessage(CORRECTION_ID))
        );

    verifyNoInteractions(subareaEndCorrectionService);
  }

  @Test
  void submitForPosition_whenCorrectionIsNotInProgress() throws Exception {
    var completeCorrection = givenCompleteCorrectionAllocatedToUser();

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .submitForPosition(new CorrectionPosition.Executed(completeCorrection, POSITION), null, null, null)))
            .with(user(regulatorUser)).with(csrf()))
        .andExpectAll(
            status().isForbidden(),
            status().reason(CorrectionHasStatusInterceptorRule.notInExpectedStatusMessage(CORRECTION_ID))
        );

    verifyNoInteractions(subareaEndCorrectionService);
  }

  @Test
  void submitForPosition_whenLicenceIsNotProduction_forbidden() throws Exception {
    var carbonStorageCorrection = LicenceCorrectionTestUtil.newBuilder()
        .withId(CORRECTION_ID)
        .withLicence(LicenceTestUtil.builder().withLicenceType(LicenceType.CARBON_STORAGE).build())
        .build();
    givenCorrectionAllocatedToUser(carbonStorageCorrection);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .submitForPosition(new CorrectionPosition.Executed(carbonStorageCorrection, POSITION), null, null, null)))
            .with(user(regulatorUser)).with(csrf()))
        .andExpect(status().isForbidden());

    verifyNoInteractions(subareaEndCorrectionService);
  }

  @Test
  void submitForPosition_whenInvalid_rendersFormWithoutCommitting() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    var correctionPosition = givenCorrectionPosition(new CorrectionPosition.Executed(CORRECTION, POSITION));
    when(subareaEndCorrectionService.getRelinquishedSubareas(correctionPosition)).thenReturn(List.of(RELINQUISHED_SUBAREA));
    var form = new SubareaEndForm();
    when(subareaEndFormValidator.hasErrors(eq(form), any(BindingResult.class), eq(SUBAREA_OPTIONS.keySet()), eq(correctionPosition), isNull()))
        .thenReturn(true);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .submitForPosition(correctionPosition, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attribute("subareaOptions", SUBAREA_OPTIONS)
        );

    verify(subareaEndCorrectionService).getRelinquishedSubareas(correctionPosition);
    verifyNoMoreInteractions(subareaEndCorrectionService);
  }

  @Test
  void submitForPosition_whenExecutedPositionValid_commitsSubareaEndAndRedirectsToPosition() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    var correctionPosition = givenCorrectionPosition(new CorrectionPosition.Executed(CORRECTION, POSITION));
    var form = givenValidSubmission(correctionPosition);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .submitForPosition(correctionPosition, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpectAll(
            status().is3xxRedirection(),
            redirectedUrl(LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(CORRECTION, POSITION_ID)),
            notificationBanner(NotificationBanner.newSuccessBanner()
                .withHeadingContent("Subarea end change added")
                .build())
        );

    verify(subareaEndFormValidator).hasErrors(eq(form), any(BindingResult.class), eq(SUBAREA_OPTIONS.keySet()), eq(correctionPosition), isNull());
    verify(subareaEndCorrectionService).commitSubareaEnd(correctionPosition, RELINQUISHED_SUBAREA);
  }

  @Test
  void submitForPosition_whenAddedPositionValid_commitsSubareaEndAndRedirectsToPosition() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    var correctionPosition = givenCorrectionPosition(new CorrectionPosition.Staged(POSITION_STAGED_PAYLOAD));
    var form = givenValidSubmission(correctionPosition);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .submitForPosition(correctionPosition, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpectAll(
            status().is3xxRedirection(),
            redirectedUrl(LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(
                CORRECTION,
                POSITION_STAGED_PAYLOAD.getPositionId()
            )),
            notificationBanner(NotificationBanner.newSuccessBanner()
                .withHeadingContent("Subarea end change added")
                .build())
        );

    verify(subareaEndFormValidator).hasErrors(eq(form), any(BindingResult.class), eq(SUBAREA_OPTIONS.keySet()), eq(correctionPosition), isNull());
    verify(subareaEndCorrectionService).commitSubareaEnd(correctionPosition, RELINQUISHED_SUBAREA);
  }

  @Test
  void renderCorrectAddedChange_rendersFormWithEndedSubareaSelected() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    var correctionPosition = givenCorrectionPosition(new CorrectionPosition.Executed(CORRECTION, POSITION));
    when(subareaEndCorrectionService.getAddedSubareaEnd(correctionPosition, CHANGE_ID)).thenReturn(new SubareaEndOperation(
        RELINQUISHED_SUBAREA.feature().getId(),
        RELINQUISHED_SUBAREA.subarea()
    ));
    when(subareaEndCorrectionService.getRelinquishedSubareasWithoutChange(correctionPosition, CHANGE_ID))
        .thenReturn(List.of(RELINQUISHED_SUBAREA));

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .renderCorrectAddedChange(correctionPosition, CHANGE_ID)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attribute("form", hasProperty("subarea", is(RELINQUISHED_SUBAREA.key()))),
            model().attribute("pageCaption", "P/1"),
            model().attribute("subareaOptions", SUBAREA_OPTIONS),
            model().attribute("backLinkUrl", LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(CORRECTION, POSITION_ID))
        );
  }

  @Test
  void submitCorrectAddedChange_whenInvalid_rendersFormWithoutCorrecting() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    var correctionPosition = givenCorrectionPosition(new CorrectionPosition.Executed(CORRECTION, POSITION));
    when(subareaEndCorrectionService.getRelinquishedSubareasWithoutChange(correctionPosition, CHANGE_ID))
        .thenReturn(List.of(RELINQUISHED_SUBAREA));
    var form = new SubareaEndForm();
    when(subareaEndFormValidator.hasErrors(eq(form), any(BindingResult.class), eq(SUBAREA_OPTIONS.keySet()), eq(correctionPosition), eq(CHANGE_ID)))
        .thenReturn(true);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .submitCorrectAddedChange(correctionPosition, CHANGE_ID, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attribute("subareaOptions", SUBAREA_OPTIONS),
            model().attribute("backLinkUrl", LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(CORRECTION, POSITION_ID))
        );

    verify(subareaEndCorrectionService).getRelinquishedSubareasWithoutChange(correctionPosition, CHANGE_ID);
    verifyNoMoreInteractions(subareaEndCorrectionService);
  }

  @Test
  void submitCorrectAddedChange_whenValid_correctsChangeAndRedirectsToPosition() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    var correctionPosition = givenCorrectionPosition(new CorrectionPosition.Staged(POSITION_STAGED_PAYLOAD));
    when(subareaEndCorrectionService.getRelinquishedSubareasWithoutChange(correctionPosition, CHANGE_ID))
        .thenReturn(List.of(RELINQUISHED_SUBAREA));
    var form = new SubareaEndForm();
    form.setSubarea(RELINQUISHED_SUBAREA.key());

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .submitCorrectAddedChange(correctionPosition, CHANGE_ID, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpectAll(
            status().is3xxRedirection(),
            redirectedUrl(LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(
                CORRECTION,
                POSITION_STAGED_PAYLOAD.getPositionId()
            )),
            notificationBanner(NotificationBanner.newSuccessBanner()
                .withHeadingContent("Subarea end change corrected")
                .build())
        );

    verify(subareaEndFormValidator).hasErrors(eq(form), any(BindingResult.class), eq(SUBAREA_OPTIONS.keySet()), eq(correctionPosition), eq(CHANGE_ID));
    verify(subareaEndCorrectionService).correctAddedSubareaEnd(correctionPosition, CHANGE_ID, RELINQUISHED_SUBAREA);
  }

  @Test
  void renderCorrectLiveChange_rendersFormWithEndedSubareaSelected() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    givenLiveChange(LIVE_CHANGE);
    when(subareaEndCorrectionService.getCorrectedSubareaEnd(CORRECTION, POSITION, LIVE_CHANGE)).thenReturn(SUBAREA_END);
    when(subareaEndCorrectionService.getRelinquishedSubareasWithoutChange(EXECUTED_POSITION, LIVE_CHANGE.getId().toString()))
        .thenReturn(List.of(RELINQUISHED_SUBAREA));

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .renderCorrectLiveChange(CORRECTION, POSITION, LIVE_CHANGE)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attribute("form", hasProperty("subarea", is(RELINQUISHED_SUBAREA.key()))),
            model().attribute("pageCaption", "P/1"),
            model().attribute("subareaOptions", SUBAREA_OPTIONS),
            model().attribute("backLinkUrl", LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(CORRECTION, POSITION_ID))
        );
  }

  @Test
  void submitCorrectLiveChange_whenInvalid_rendersFormWithoutCorrecting() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    givenLiveChange(LIVE_CHANGE);
    when(subareaEndCorrectionService.getRelinquishedSubareasWithoutChange(EXECUTED_POSITION, LIVE_CHANGE.getId().toString()))
        .thenReturn(List.of(RELINQUISHED_SUBAREA));
    var form = new SubareaEndForm();
    when(subareaEndFormValidator.hasErrors(eq(form), any(BindingResult.class), eq(SUBAREA_OPTIONS.keySet()), eq(EXECUTED_POSITION), eq(LIVE_CHANGE.getId().toString())))
        .thenReturn(true);

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .submitCorrectLiveChange(CORRECTION, POSITION, LIVE_CHANGE, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpectAll(
            status().isOk(),
            view().name(VIEW_NAME),
            model().attribute("subareaOptions", SUBAREA_OPTIONS),
            model().attribute("backLinkUrl", LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(CORRECTION, POSITION_ID))
        );

    verify(subareaEndCorrectionService).getRelinquishedSubareasWithoutChange(EXECUTED_POSITION, LIVE_CHANGE.getId().toString());
    verifyNoMoreInteractions(subareaEndCorrectionService);
  }

  @Test
  void submitCorrectLiveChange_whenValid_correctsChangeAndRedirectsToPosition() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    givenLiveChange(LIVE_CHANGE);
    when(subareaEndCorrectionService.getRelinquishedSubareasWithoutChange(EXECUTED_POSITION, LIVE_CHANGE.getId().toString()))
        .thenReturn(List.of(RELINQUISHED_SUBAREA));
    var form = new SubareaEndForm();
    form.setSubarea(RELINQUISHED_SUBAREA.key());

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .submitCorrectLiveChange(CORRECTION, POSITION, LIVE_CHANGE, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpectAll(
            status().is3xxRedirection(),
            redirectedUrl(LicencePositionStagedPayloadRouteUtil.getPositionPageUrl(CORRECTION, POSITION_ID)),
            notificationBanner(NotificationBanner.newSuccessBanner()
                .withHeadingContent("Subarea end change corrected")
                .build())
        );

    verify(subareaEndFormValidator).hasErrors(eq(form), any(BindingResult.class), eq(SUBAREA_OPTIONS.keySet()), eq(EXECUTED_POSITION), eq(LIVE_CHANGE.getId().toString()));
    verify(subareaEndCorrectionService).correctLiveSubareaEnd(
        CORRECTION,
        POSITION,
        LIVE_CHANGE.getId().toString(),
        RELINQUISHED_SUBAREA
    );
  }

  @Test
  void renderCorrectLiveChange_whenChangeIsNotSubareaEnd_thenNotFound() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    var administratorChange = administratorChange();
    givenLiveChange(administratorChange);

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .renderCorrectLiveChange(CORRECTION, POSITION, administratorChange)))
            .with(user(regulatorUser)))
        .andExpect(status().isNotFound());

    verifyNoInteractions(subareaEndCorrectionService);
  }

  @Test
  void submitCorrectLiveChange_whenChangeIsNotSubareaEnd_thenNotFound() throws Exception {
    givenCorrectionAllocatedToUser(CORRECTION);
    var administratorChange = administratorChange();
    givenLiveChange(administratorChange);
    var form = new SubareaEndForm();
    form.setSubarea(RELINQUISHED_SUBAREA.key());

    mockMvc.perform(post(ReverseRouter.route(on(LicencePositionSubareaEndController.class)
            .submitCorrectLiveChange(CORRECTION, POSITION, administratorChange, null, null, null)))
            .with(user(regulatorUser)).with(csrf())
            .flashAttr("form", form))
        .andExpect(status().isNotFound());

    verifyNoInteractions(subareaEndCorrectionService, subareaEndFormValidator);
  }

  private void givenLiveChange(LicencePositionChange change) {
    when(licencePositionService.getPositionForLicence(LICENCE, POSITION_ID)).thenReturn(POSITION);
    when(licencePositionService.findById(POSITION_ID)).thenReturn(Optional.of(POSITION));
    givenCorrectionPosition(EXECUTED_POSITION);
    when(licencePositionChangeService.findById(change.getId())).thenReturn(Optional.of(change));
  }

  private static LicencePositionChange administratorChange() {
    return LicencePositionChangeTestUtil.newBuilder()
        .withId(UUID.randomUUID())
        .withLicencePosition(POSITION)
        .withOperations(List.of(LicenceOperation.newAdministratorChange().withOperator(1).build()))
        .build();
  }

  private SubareaEndForm givenValidSubmission(CorrectionPosition correctionPosition) {
    var form = new SubareaEndForm();
    form.setSubarea(RELINQUISHED_SUBAREA.key());
    when(subareaEndCorrectionService.getRelinquishedSubareas(correctionPosition)).thenReturn(List.of(RELINQUISHED_SUBAREA));
    return form;
  }

  private LicenceCorrection givenCompleteCorrectionAllocatedToUser() {
    var completeCorrection = LicenceCorrectionTestUtil.newBuilder()
        .withId(CORRECTION_ID)
        .withStatus(LicenceCorrectionStatus.COMPLETE)
        .withLicence(LICENCE)
        .build();
    givenCorrectionAllocatedToUser(completeCorrection);
    return completeCorrection;
  }

  private void givenCorrectionAllocatedToUser(LicenceCorrection correction) {
    when(licenceCorrectionService.findByIdAndAllocatedToWuaId(CORRECTION_ID, regulatorUser))
        .thenReturn(Optional.of(correction));
    when(licenceCorrectionService.findById(CORRECTION_ID)).thenReturn(Optional.of(correction));
  }
}
