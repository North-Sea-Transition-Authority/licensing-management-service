package uk.co.nstauthority.licensingmanagementservice.licence.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import static uk.co.nstauthority.licensingmanagementservice.authentication.TestUserProvider.user;
import static uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionController.FILTER_SESSION_ATTRIBUTE;
import static uk.co.nstauthority.licensingmanagementservice.util.RedirectedToLoginUrlMatcher.redirectionToLoginUrl;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import uk.co.nstauthority.licensingmanagementservice.AbstractControllerTest;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationNameView;
import uk.co.nstauthority.licensingmanagementservice.fds.notificationbanner.NotificationBanner;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;
import uk.co.nstauthority.licensingmanagementservice.licence.overview.LicenceOverviewService;
import uk.co.nstauthority.licensingmanagementservice.licence.overview.LicenceSummaryCardView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.ChangeViewUrls;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.change.SubareaEndChangeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.state.AdministratorStateView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.state.BeneficialInterestView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.state.BlockStateView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.state.LicencePositionStateView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.state.LicenseeStateView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.state.LicenseeView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.state.NameHistoryEntryView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.state.OrganisationMarker;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.state.OrganisationNameHistoryView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.view.state.SubareaStateView;
import uk.co.nstauthority.licensingmanagementservice.licence.position.filter.LicenceTimelineFilter;
import uk.co.nstauthority.licensingmanagementservice.licence.position.filter.LicenceTimelineFilterOptions;
import uk.co.nstauthority.licensingmanagementservice.licence.position.filter.LicenceTimelineFilterSession;
import uk.co.nstauthority.licensingmanagementservice.licence.tab.TabbedLicencePageService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryMapView;

@ContextConfiguration(classes = {
    LicencePositionController.class,
    TabbedLicencePageService.class,
    LicenceOverviewService.class,
    LicenceTimelinePositionTab.class
})
@ActiveProfiles("test")
class LicencePositionControllerTest extends AbstractControllerTest {

  private static final Integer LICENCE_ID = 1;
  private static final Licence LICENCE = LicenceTestUtil.builder()
      .withId(LICENCE_ID)
      .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
      .withLicenceReference("REF-1")
      .build();
  private static final UUID POSITION_ID = UUID.randomUUID();
  private static final Integer ORGANISATION_ID = 10;
  private static final Integer OTHER_ORGANISATION_ID = 11;
  private static final LicenceTimelineFilterOptions FILTER_OPTIONS = new LicenceTimelineFilterOptions(
      Map.of(LicenceOperation.SET_EQUITY, "Set equity"),
      Map.of(String.valueOf(ORGANISATION_ID), "Shell plc", String.valueOf(OTHER_ORGANISATION_ID), "BP plc")
  );
  private static final LicenceTimelineFilter SET_EQUITY_FILTER =
      new LicenceTimelineFilter(Set.of(LicenceOperation.SET_EQUITY), Set.of());

  @Autowired
  private LicenceOverviewService licenceOverviewService;

  @BeforeEach
  void setUp() {
    when(licenceService.findLicenceByIdOrThrow(LICENCE_ID)).thenReturn(LICENCE);
    when(licenceSummaryCardService.getLicenceSummaryCardView(LICENCE))
        .thenReturn(new LicenceSummaryCardView("Extant", List.of(new OrganisationNameView("Licensee Ltd", "SC204871")), false, null));
  }

  @Test
  void renderLicencePositionTimeline_whenNotLoggedIn() throws Exception {
    mockMvc.perform(get(timelineUrl()))
        .andExpect(redirectionToLoginUrl());
  }

  @Test
  void renderLicencePositionTimeline_whenFilterInSession_thenFilteredLatestPositionIsRendered() throws Exception {
    var filter = new LicenceTimelineFilter(
        Set.of(LicenceOperation.SET_EQUITY),
        Set.of(ORGANISATION_ID, OTHER_ORGANISATION_ID)
    );
    var pageView = LicencePositionPageView.noMatchingPositions(LICENCE.getType(), FILTER_OPTIONS);

    when(licencePositionViewService.getLatestPositionPageView(LICENCE, filter)).thenReturn(pageView);

    mockMvc.perform(get(timelineUrl())
            .sessionAttr(FILTER_SESSION_ATTRIBUTE, filterSession(LICENCE.getLicenceReference(), filter))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name("lms/licence/position/licencePositions"),
            model().attribute("licencePositionPageView", pageView),
            model().attribute("form", allOf(
                hasProperty("changeTypes", contains(LicenceOperation.SET_EQUITY)),
                hasProperty("organisationIds", containsInAnyOrder(ORGANISATION_ID, OTHER_ORGANISATION_ID))
            )),
            content().string(allOf(
                containsString("<option value=\"10\" selected>Shell plc</option>"),
                containsString("<option value=\"11\" selected>BP plc</option>")
            )),
            model().attribute("filterUrl", timelineUrl()),
            model().attribute("clearFilterUrl", clearFiltersUrl())
        );
  }

  @Test
  void renderLicencePositionTimeline_whenFilterIsForAnotherLicence_thenUnfilteredLatestPositionIsRendered()
      throws Exception {
    var pageView = LicencePositionPageView.empty();

    when(licencePositionViewService.getLatestPositionPageView(LICENCE, LicenceTimelineFilter.empty()))
        .thenReturn(pageView);

    mockMvc.perform(get(timelineUrl())
            .sessionAttr(FILTER_SESSION_ATTRIBUTE, filterSession("OTHER-REF", SET_EQUITY_FILTER))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name("lms/licence/position/licencePositions"),
            model().attribute("licenceOverviewView", licenceOverviewService.getLicenceOverviewView(LICENCE)),
            model().attribute("licencePositionPageView", pageView)
        );
  }

  @Test
  void renderLicencePositionTimeline_whenNotificationBannerIsFlashed_thenItIsRenderedOnTheLatestPosition()
      throws Exception {
    var banner = NotificationBanner.newSuccessBanner().withHeadingContent("Correction COR-1 applied").build();

    when(licencePositionViewService.getLatestPositionPageView(LICENCE, LicenceTimelineFilter.empty()))
        .thenReturn(LicencePositionPageView.empty());

    mockMvc.perform(get(timelineUrl())
            .flashAttr("notificationBanner", banner)
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            model().attribute("notificationBanner", banner)
        );
  }

  @Test
  void filterLicencePositionTimeline_whenNotLoggedIn() throws Exception {
    mockMvc.perform(post(timelineUrl()).with(csrf()))
        .andExpect(redirectionToLoginUrl());
  }

  @Test
  void filterLicencePositionTimeline_whenFiltersSubmitted_thenOnlyThoseOnTheLicenceAreHeldForTheLicence()
      throws Exception {
    var filterSession = new LicenceTimelineFilterSession();

    when(licencePositionViewService.getFilterOptions(LICENCE)).thenReturn(FILTER_OPTIONS);

    mockMvc.perform(post(timelineUrl())
            .param("changeTypes", LicenceOperation.SET_EQUITY, "not-a-change-type")
            .param("organisationIds", String.valueOf(ORGANISATION_ID), "999")
            .sessionAttr(FILTER_SESSION_ATTRIBUTE, filterSession)
            .with(csrf())
            .with(user(regulatorUser)))
        .andExpect(redirectedUrl(timelineUrl()));

    assertThat(filterSession.getFilter(LICENCE.getLicenceReference()))
        .isEqualTo(new LicenceTimelineFilter(Set.of(LicenceOperation.SET_EQUITY), Set.of(ORGANISATION_ID)));
  }

  @Test
  void filterLicencePositionTimeline_whenNothingOnTheLicenceSubmitted_thenLicenceFilterIsRemoved() throws Exception {
    var filterSession = filterSession(LICENCE.getLicenceReference(), SET_EQUITY_FILTER);

    when(licencePositionViewService.getFilterOptions(LICENCE)).thenReturn(FILTER_OPTIONS);

    mockMvc.perform(post(timelineUrl())
            .param("organisationIds", "999")
            .sessionAttr(FILTER_SESSION_ATTRIBUTE, filterSession)
            .with(csrf())
            .with(user(regulatorUser)))
        .andExpect(redirectedUrl(timelineUrl()));

    assertThat(filterSession.isEmpty()).isTrue();
  }

  @Test
  void clearLicencePositionTimelineFilters_whenOtherLicencesFiltered_thenOnlyThisLicenceFilterIsCleared()
      throws Exception {
    var otherLicenceFilter = new LicenceTimelineFilter(Set.of(), Set.of(ORGANISATION_ID));
    var filterSession = filterSession(LICENCE.getLicenceReference(), SET_EQUITY_FILTER);
    filterSession.update("OTHER-REF", otherLicenceFilter);

    mockMvc.perform(get(clearFiltersUrl())
            .sessionAttr(FILTER_SESSION_ATTRIBUTE, filterSession)
            .with(user(regulatorUser)))
        .andExpectAll(
            redirectedUrl(timelineUrl()),
            request().sessionAttribute(FILTER_SESSION_ATTRIBUTE, filterSession)
        );

    assertThat(filterSession.getFilter(LICENCE.getLicenceReference())).isEqualTo(LicenceTimelineFilter.empty());
    assertThat(filterSession.getFilter("OTHER-REF")).isEqualTo(otherLicenceFilter);
  }

  @Test
  void clearLicencePositionTimelineFilters_whenNoOtherLicencesFiltered_thenFilterIsRemovedFromSession()
      throws Exception {
    mockMvc.perform(get(clearFiltersUrl())
            .sessionAttr(FILTER_SESSION_ATTRIBUTE, filterSession(LICENCE.getLicenceReference(), SET_EQUITY_FILTER))
            .with(user(regulatorUser)))
        .andExpectAll(
            redirectedUrl(timelineUrl()),
            request().sessionAttributeDoesNotExist(FILTER_SESSION_ATTRIBUTE)
        );
  }

  @Test
  void renderLicencePosition_whenNotLoggedIn() throws Exception {
    var position = LicencePositionTestUtil.newBuilder().withId(POSITION_ID).withLicence(LICENCE).build();
    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionController.class)
            .renderLicencePosition(LICENCE, position, null, null))))
        .andExpect(redirectionToLoginUrl());
  }

  @Test
  void renderLicencePosition() throws Exception {
    var position = LicencePositionTestUtil.newBuilder().withId(POSITION_ID).withLicence(LICENCE).build();
    var pageView = new LicencePositionPageView(
        List.of(new LicencePositionTimelineView(
            POSITION_ID, "url1", "REF-2", "5 June 2026", false, null, false, null, null, false, null, null, false)),
        position.getFormattedPositionDate(),
        position.getLicence().getLicenceReference(),
        List.of(),
        new LicencePositionStateView(
            new AdministratorStateView("admin organisation"),
            new LicenseeStateView(List.of(
                new LicenseeView("licenseeNames", "SC204871", null),
                new LicenseeView("no number licensee", null, OrganisationMarker.NO_BENEFICIAL_INTEREST)
            )),
            "",
            "",
            List.of(),
            List.of(new OrganisationNameHistoryView(
                "licenseeNames",
                "SC204871",
                List.of(new NameHistoryEntryView("Old licensee name", "to 3 March 1999")),
                List.of(new NameHistoryEntryView("New licensee name", "from 22 January 2022"))
            )),
            List.of()
        ),
        false,
        POSITION_ID,
        false,
        LicencePositionPageView.Actions.none(),
        LICENCE.getType(),
        List.of(),
        FILTER_OPTIONS,
        true
    );

    when(licencePositionService.findById(POSITION_ID)).thenReturn(Optional.of(position));
    when(licencePositionViewService.getPositionPageView(position, SET_EQUITY_FILTER)).thenReturn(pageView);

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionController.class)
            .renderLicencePosition(LICENCE, position, null, null)))
            .sessionAttr(FILTER_SESSION_ATTRIBUTE, filterSession(LICENCE.getLicenceReference(), SET_EQUITY_FILTER))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name("lms/licence/position/licencePositions"),
            // the timeline tab shows the same header as every other licence tab
            model().attribute("licenceOverviewView", licenceOverviewService.getLicenceOverviewView(LICENCE)),
            model().attribute("licencePositionPageView", pageView),
            content().string(stringContainsInOrder(
                "licenseeNames", "<td class=\"govuk-table__cell lms-organisation-table__registered-number\">SC204871</td>",
                "no number licensee", "<td class=\"govuk-table__cell lms-organisation-table__registered-number\">-</td>"
            ))
        );
  }

  @Test
  void renderLicencePosition_whenBlocksHeld_thenBlockAccordionRendered() throws Exception {
    var position = LicencePositionTestUtil.newBuilder().withId(POSITION_ID).withLicence(LICENCE).build();
    var blockId = UUID.randomUUID();
    var subareaId = UUID.randomUUID();
    var stateView = new LicencePositionStateView(
        new AdministratorStateView("admin organisation"),
        new LicenseeStateView(List.of()),
        "",
        "",
        List.of(),
        List.of(),
        List.of(new BlockStateView(
            "Block 21/1",
            "100.00\u00A0km²",
            new SummaryMapView(List.of(blockId), 4230, blockId),
            List.of(new SubareaStateView(
                "Subarea Alpha",
                "40.00\u00A0km²",
                new SummaryMapView(List.of(subareaId), 4230, subareaId),
                List.of(new BeneficialInterestView("Shell plc", new BigDecimal("100"), null)),
                false
            ))
        ))
    );
    var pageView = new LicencePositionPageView(
        List.of(new LicencePositionTimelineView(
            POSITION_ID, "url1", "REF-2", "5 June 2026", false, null, false, null, null, false, null, null, false)),
        position.getFormattedPositionDate(),
        position.getLicence().getLicenceReference(),
        List.of(),
        stateView,
        false,
        POSITION_ID,
        false,
        LicencePositionPageView.Actions.none(),
        LICENCE.getType(),
        List.of(),
        FILTER_OPTIONS,
        true
    );

    when(licencePositionService.findById(POSITION_ID)).thenReturn(Optional.of(position));
    when(licencePositionViewService.getPositionPageView(position, LicenceTimelineFilter.empty())).thenReturn(pageView);

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionController.class)
            .renderLicencePosition(LICENCE, position, null, null)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            view().name("lms/licence/position/licencePositions"),
            model().attribute("licencePositionPageView", pageView),
            content().string(allOf(
                containsString("id=\"licence-blocks\""),
                containsString("Block 21/1"),
                containsString("Subarea Alpha"),
                containsString("Shell plc"),
                containsString("data-gis-described-feature-id=\"%s\"".formatted(blockId)),
                containsString("data-gis-described-feature-id=\"%s\"".formatted(subareaId))
            ))
        );
  }

  @Test
  void renderLicencePosition_whenSubareaRelinquishedAndSubareaEndChange_thenTagAndCardRendered() throws Exception {
    var position = LicencePositionTestUtil.newBuilder().withId(POSITION_ID).withLicence(LICENCE).build();
    var blockId = UUID.randomUUID();
    var stateView = new LicencePositionStateView(
        new AdministratorStateView("admin organisation"),
        new LicenseeStateView(List.of()),
        "",
        "",
        List.of(),
        List.of(),
        List.of(new BlockStateView(
            "Block 21/1",
            "100.00 km²",
            new SummaryMapView(List.of(blockId), 4230, blockId),
            List.of(new SubareaStateView("Subarea Alpha", null, null, List.of(), true))
        ))
    );
    var subareaEndChangeView = new SubareaEndChangeView(
        "21/1",
        "Subarea Bravo (B)",
        null,
        ChangeViewUrls.none()
    );
    var pageView = new LicencePositionPageView(
        List.of(new LicencePositionTimelineView(
            POSITION_ID,
            "url1",
            "REF-2",
            "5 June 2026",
            false,
            null,
            false,
            null,
            null,
            false,
            null,
            null,
            false
        )),
        position.getFormattedPositionDate(),
        position.getLicence().getLicenceReference(),
        List.of(subareaEndChangeView),
        stateView,
        false,
        POSITION_ID,
        false,
        LicencePositionPageView.Actions.none(),
        LICENCE.getType(),
        List.of(),
        FILTER_OPTIONS,
        true
    );

    when(licencePositionService.findById(POSITION_ID)).thenReturn(Optional.of(position));
    when(licencePositionViewService.getPositionPageView(position, LicenceTimelineFilter.empty())).thenReturn(pageView);

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionController.class)
            .renderLicencePosition(LICENCE, position, null, null)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            content().string(allOf(
                containsString("Relinquished"),
                containsString("Subarea end change"),
                containsString("Subarea ended"),
                containsString("Subarea Bravo (B)")
            ))
        );
  }

  @Test
  void renderLicencePosition_whenSubareaHasNoFeature_thenSubareaCardRenderedWithoutAreaOrMap() throws Exception {
    var position = LicencePositionTestUtil.newBuilder().withId(POSITION_ID).withLicence(LICENCE).build();
    var blockId = UUID.randomUUID();
    var stateView = new LicencePositionStateView(
        new AdministratorStateView("admin organisation"),
        new LicenseeStateView(List.of()),
        "",
        "",
        List.of(),
        List.of(),
        List.of(new BlockStateView(
            "Block 21/1",
            "100.00 km²",
            new SummaryMapView(List.of(blockId), 4230, blockId),
            List.of(new SubareaStateView(
                "Subarea a",
                null,
                null,
                List.of(new BeneficialInterestView("Shell plc", new BigDecimal("100"), null)),
                false
            ))
        ))
    );
    var pageView = new LicencePositionPageView(
        List.of(new LicencePositionTimelineView(
            POSITION_ID, "url1", "REF-2", "5 June 2026", false, null, false, null, null, false, null, null, false)),
        position.getFormattedPositionDate(),
        position.getLicence().getLicenceReference(),
        List.of(),
        stateView,
        false,
        POSITION_ID,
        false,
        LicencePositionPageView.Actions.none(),
        LICENCE.getType(),
        List.of(),
        FILTER_OPTIONS,
        true
    );

    when(licencePositionService.findById(POSITION_ID)).thenReturn(Optional.of(position));
    when(licencePositionViewService.getPositionPageView(position, LicenceTimelineFilter.empty())).thenReturn(pageView);

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionController.class)
            .renderLicencePosition(LICENCE, position, null, null)))
            .with(user(regulatorUser)))
        .andExpectAll(
            status().isOk(),
            content().string(allOf(
                containsString("Subarea a"),
                containsString("Shell plc")
            ))
        );
  }

  @Test
  void renderLicencePosition_whenPositionBelongsToAnotherLicence_thenNotFound() throws Exception {
    var licence = LicenceTestUtil.builder().withId(123).build();
    var position = LicencePositionTestUtil.newBuilder().withLicence(licence).withId(POSITION_ID).build();

    when(licencePositionService.findById(POSITION_ID)).thenReturn(Optional.of(position));

    mockMvc.perform(get(ReverseRouter.route(on(LicencePositionController.class)
            .renderLicencePosition(LICENCE, position, null, null)))
            .with(user(regulatorUser)))
        .andExpect(
            status().isNotFound()
        );
  }

  private static String timelineUrl() {
    return ReverseRouter.route(on(LicencePositionController.class).renderLicencePositionTimeline(LICENCE, null, null));
  }

  private static String clearFiltersUrl() {
    return ReverseRouter.route(on(LicencePositionController.class)
        .clearLicencePositionTimelineFilters(LICENCE, null, null));
  }

  private static LicenceTimelineFilterSession filterSession(String licenceReference, LicenceTimelineFilter filter) {
    var filterSession = new LicenceTimelineFilterSession();
    filterSession.update(licenceReference, filter);
    return filterSession;
  }
}
