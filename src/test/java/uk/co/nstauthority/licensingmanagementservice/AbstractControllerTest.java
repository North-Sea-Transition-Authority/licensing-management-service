package uk.co.nstauthority.licensingmanagementservice;

import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import uk.co.fivium.digitaldocumentlibrary.document.DocumentTemplateService;
import uk.co.fivium.energyportal.starter.accounts.EnergyPortalAccountsControllerAdvice;
import uk.co.fivium.energyportal.starter.configuration.EnergyPortalAccountsConfigurationProperties;
import uk.co.fivium.gisframework.grpc.GrpcRequestHandler;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceLogoutSuccessHandler;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.authentication.saml.SamlResponseParser;
import uk.co.nstauthority.licensingmanagementservice.authorisation.AccessHandlerInterceptor;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.HasAnyRoleInTeamTypeInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.HasRolesInTeamTypeInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InvokingUserCanStartApplicationInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.IsMemberOfRegulatorTeamInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.LicenceActionEndPointInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.LogWorkAreaItemViewInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.continuationapplication.ContinuationApplicationHasStatusInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.continuationapplication.InvokingUserCanAccessContinuationApplicationInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.CorrectionHasStatusInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.CorrectionLicenceIsTypeRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.InvokingUserCanRemoveLicencePositionInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.InvokingUserCanViewCorrectionInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.InvokingUserHasCorrectorRoleForCorrectionInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.LicencePositionCanBeReinstantiatedRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.LicencePositionIsNotRemovedInCorrectionRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction.LicencePositionStagedPayloadBelongsToCorrectionRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.position.LicencePositionBelongsToCorrectionLicenceRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.position.LicencePositionBelongsToLicenceRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.InvokingUserCanAccessScheduleApplicationInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleAmendmentApplicationHasStatusInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.branding.CustomerConfigurationProperties;
import uk.co.nstauthority.licensingmanagementservice.branding.ServiceConfigurationProperties;
import uk.co.nstauthority.licensingmanagementservice.configuration.AnalyticsConfiguration;
import uk.co.nstauthority.licensingmanagementservice.configuration.AnalyticsConfigurationProperties;
import uk.co.nstauthority.licensingmanagementservice.configuration.EnergyPortalConfiguration;
import uk.co.nstauthority.licensingmanagementservice.configuration.ErrorConfigurationProperties;
import uk.co.nstauthority.licensingmanagementservice.configuration.SamlProperties;
import uk.co.nstauthority.licensingmanagementservice.configuration.WebSecurityConfiguration;
import uk.co.nstauthority.licensingmanagementservice.document.DocumentTemplateArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.document.search.DocumentTemplateSearchStringToTabConverter;
import uk.co.nstauthority.licensingmanagementservice.energyportal.epa.EpaRequestHandler;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisationgroup.OrganisationGroupQueryService;
import uk.co.nstauthority.licensingmanagementservice.hibernate.HibernateQueryCounter;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTypeArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationAccessService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetailArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetailArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPositionArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.LicencePositionStagedPayloadViewService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOptionArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaequity.SubareaEquityOptionsService;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisationService;
import uk.co.nstauthority.licensingmanagementservice.licence.overview.LicenceSummaryCardService;
import uk.co.nstauthority.licensingmanagementservice.licence.overview.action.LicenceActionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionViewService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleStateService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionService;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.staged.LicencePositionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ControllerAdviceService;
import uk.co.nstauthority.licensingmanagementservice.mvc.DefaultPageControllerAdvice;
import uk.co.nstauthority.licensingmanagementservice.mvc.PostAuthenticationRequestMdcFilter;
import uk.co.nstauthority.licensingmanagementservice.mvc.RequestLogFilter;
import uk.co.nstauthority.licensingmanagementservice.mvc.WebMvcConfiguration;
import uk.co.nstauthority.licensingmanagementservice.mvc.error.ErrorService;
import uk.co.nstauthority.licensingmanagementservice.mvc.error.ErrorSummaryItemsHandlerInterceptor;
import uk.co.nstauthority.licensingmanagementservice.phasedrelease.FeatureFlagService;
import uk.co.nstauthority.licensingmanagementservice.phasedrelease.PhasedReleaseInterceptor;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamType;
import uk.co.nstauthority.licensingmanagementservice.teams.management.TeamManagementService;
import uk.co.nstauthority.licensingmanagementservice.teams.management.access.TeamManagementHandlerInterceptor;
import uk.co.nstauthority.licensingmanagementservice.topnavigation.TopNavigationService;
import uk.co.nstauthority.licensingmanagementservice.workarea.workareaitemview.WorkAreaItemViewService;

@WebMvcTest
@AutoConfigureMockMvc
@Import({
    AbstractControllerTest.TestConfig.class,
    ControllerAdviceService.class,
    DefaultPageControllerAdvice.class,
    ErrorService.class,
    ServiceUserDetailArgumentResolver.class,
    WorkProgrammeActivityArgumentResolver.class,
    WebSecurityConfiguration.class,
    WebMvcConfiguration.class,
    UserDetailService.class,
    TopNavigationService.class,
    TeamManagementHandlerInterceptor.class,
    AccessHandlerInterceptor.class,
    ErrorSummaryItemsHandlerInterceptor.class,
    RequestLogFilter.class,
    PostAuthenticationRequestMdcFilter.class,
    HasRolesInTeamTypeInterceptorRule.class,
    ScheduleAmendmentApplicationHasStatusInterceptorRule.class,
    AnalyticsConfiguration.class,
    LicenceArgumentResolver.class,
    ScheduleWorkProgrammeApplicationDetailArgumentResolver.class,
    LicenceContinuationApplicationDetailArgumentResolver.class,
    LicenceScheduleDetailArgumentResolver.class,
    InvokingUserCanAccessScheduleApplicationInterceptorRule.class,
    InvokingUserCanStartApplicationInterceptorRule.class,
    DocumentTemplateSearchStringToTabConverter.class,
    FeatureFlagService.class,
    PhasedReleaseInterceptor.class,
    LicenceActionEndPointInterceptorRule.class,
    InvokingUserCanAccessContinuationApplicationInterceptorRule.class,
    ContinuationApplicationHasStatusInterceptorRule.class,
    DocumentTemplateArgumentResolver.class,
    ApplicationTypeArgumentResolver.class,
    LicenceTypeArgumentResolver.class,
    HasAnyRoleInTeamTypeInterceptorRule.class,
    ContinuationApplicationHasStatusInterceptorRule.class,
    ScheduleWorkProgrammeApplicationActionEndPointInterceptorRule.class,
    LogWorkAreaItemViewInterceptorRule.class,
    EnergyPortalAccountsControllerAdvice.class,
    InvokingUserCanViewCorrectionInterceptorRule.class,
    InvokingUserCanRemoveLicencePositionInterceptorRule.class,
    LicencePositionCanBeReinstantiatedRule.class,
    CorrectionHasStatusInterceptorRule.class,
    CorrectionLicenceIsTypeRule.class,
    LicencePositionIsNotRemovedInCorrectionRule.class,
    LicencePositionArgumentResolver.class,
    LicencePositionStagedPayloadArgumentResolver.class,
    CorrectionPositionArgumentResolver.class,
    SubareaOptionArgumentResolver.class,
    LicencePositionChangeArgumentResolver.class,
    LicencePositionBelongsToLicenceRule.class,
    LicencePositionBelongsToCorrectionLicenceRule.class,
    LicencePositionStagedPayloadBelongsToCorrectionRule.class,
    LicenceCorrectionArgumentResolver.class,
    LicenceAssignmentApplicationDetailArgumentResolver.class,
    InvokingUserHasCorrectorRoleForCorrectionInterceptorRule.class,
    IsMemberOfRegulatorTeamInterceptorRule.class
})
@EnableConfigurationProperties({
    SamlProperties.class,
    EnergyPortalConfiguration.class,
    ErrorConfigurationProperties.class,
    CustomerConfigurationProperties.class,
    ServiceConfigurationProperties.class,
    AnalyticsConfigurationProperties.class,
    EnergyPortalAccountsConfigurationProperties.class,
})
@ActiveProfiles("test")
public abstract class AbstractControllerTest {

  @MockitoBean
  protected SamlResponseParser samlResponseParser;

  @MockitoBean
  protected ServiceLogoutSuccessHandler serviceLogoutSuccessHandler;

  @MockitoBean
  protected TeamManagementService teamManagementService;

  @MockitoBean
  protected TeamQueryService teamQueryService;

  @MockitoBean
  protected WorkProgrammeActivityService workProgrammeActivityService;

  @MockitoBean
  protected LicenceService licenceService;

  @MockitoBean
  protected ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService;

  @MockitoBean
  protected LicenceScheduleDetailService licenceScheduleDetailService;

  @MockitoBean
  protected LicenceContinuationService licenceContinuationService;

  @MockitoBean
  protected ApplicationAccessService applicationAccessService;

  @MockitoBean
  protected IndustryRoleService industryRoleService;

  @MockitoBean
  protected LicenceResponsibleOrganisationService licenceResponsibleOrganisationService;

  @MockitoBean
  protected LicenceActionService licenceActionService;

  @MockitoBean
  protected LicenceSummaryCardService licenceSummaryCardService;

  @MockitoBean
  protected ScheduleWorkProgrammeApplicationActionService scheduleWorkProgrammeApplicationActionService;

  @Autowired
  protected TeamManagementHandlerInterceptor teamManagementHandlerInterceptor;

  @Autowired
  protected AccessHandlerInterceptor accessHandlerInterceptor;

  @Autowired
  protected ControllerAdviceService controllerAdviceService;

  @Autowired
  protected ErrorService errorService;

  @Autowired
  protected UserDetailService userDetailService;

  @MockitoBean
  protected OrganisationGroupQueryService organisationGroupQueryService;

  @MockitoBean
  protected DocumentTemplateService documentTemplateService;

  @MockitoBean
  protected LicenceScheduleStateService licenceScheduleStateService;

  @MockitoBean
  protected WorkAreaItemViewService workAreaItemViewService;

  @MockitoBean
  protected LicenceCorrectionService licenceCorrectionService;

  @MockitoBean
  protected CorrectionStagedPayloadService correctionStagedPayloadService;

  @MockitoBean
  protected LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  @MockitoBean
  protected LicencePositionStagedPayloadService licencePositionStagedPayloadService;

  @MockitoBean
  protected LicencePositionStagedPayloadViewService licencePositionStagedPayloadViewService;

  @MockitoBean
  protected CorrectionPositionService correctionPositionService;

  @MockitoBean
  protected SubareaEquityOptionsService subareaEquityOptionsService;

  @MockitoBean
  protected LicencePositionService licencePositionService;

  @MockitoBean
  protected LicencePositionViewService licencePositionViewService;

  @MockitoBean
  protected LicencePositionChangeService licencePositionChangeService;

  @Autowired
  protected TopNavigationService topNavigationService;

  @Autowired
  protected MockMvc mockMvc;

  protected ServiceUserDetail regulatorUser;
  protected static final Long REGULATOR_USER_WUA_ID = 1L;

  /**
   * Resolves the correction position from its correction and position path variables.
   */
  protected CorrectionPosition givenCorrectionPosition(CorrectionPosition correctionPosition) {
    when(correctionPositionService.findCorrectionPosition(
        correctionPosition.correction(),
        correctionPosition.positionId()
    )).thenReturn(Optional.of(correctionPosition));
    return correctionPosition;
  }

  @BeforeEach
  void setupAbstractControllerTest() {
    regulatorUser = ServiceUserDetailTestUtil.newBuilder()
        .withWuaId(REGULATOR_USER_WUA_ID)
        .build();

    when(teamManagementService.getTeamTypesUserIsMemberOf(regulatorUser.wuaId())).thenReturn(Set.of(TeamType.LICENCE_MANAGEMENT));
  }

  @TestConfiguration
  public static class TestConfig {

    @Bean
    public HibernateQueryCounter hibernateQueryInterceptor() {
      return new HibernateQueryCounter();
    }

    @Bean
    public EpaRequestHandler epaRequestHandler() {
      return new EpaRequestHandler();
    }

    @Bean
    public GrpcRequestHandler grpcRequestHandler() {
      return new GrpcRequestHandler();
    }

    @Bean("messageSource")
    public MessageSource messageSource() {
      ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
      messageSource.setBasename("messages");
      messageSource.setDefaultEncoding("UTF-8");
      return messageSource;
    }
  }
}