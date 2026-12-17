package uk.co.nstauthority.licensingmanagementservice;

import static org.mockito.Mockito.when;

import java.io.IOException;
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
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.type.classreading.MetadataReader;
import org.springframework.core.type.classreading.MetadataReaderFactory;
import org.springframework.core.type.filter.TypeFilter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import uk.co.fivium.digitaldocumentlibrary.document.DocumentTemplateService;
import uk.co.fivium.energyportal.starter.accounts.EnergyPortalAccountsControllerAdvice;
import uk.co.fivium.energyportal.starter.configuration.EnergyPortalAccountsConfigurationProperties;
import uk.co.fivium.gisframework.grpc.GrpcRequestHandler;
import uk.co.nstauthority.licensingmanagementservice.argumentresolver.HandlerMethodEntityResolver;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceLogoutSuccessHandler;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.authentication.saml.SamlResponseParser;
import uk.co.nstauthority.licensingmanagementservice.authorisation.AccessHandlerInterceptor;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.AccessInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.branding.CustomerConfigurationProperties;
import uk.co.nstauthority.licensingmanagementservice.branding.ServiceConfigurationProperties;
import uk.co.nstauthority.licensingmanagementservice.configuration.AnalyticsConfiguration;
import uk.co.nstauthority.licensingmanagementservice.configuration.AnalyticsConfigurationProperties;
import uk.co.nstauthority.licensingmanagementservice.configuration.EnergyPortalConfiguration;
import uk.co.nstauthority.licensingmanagementservice.configuration.ErrorConfigurationProperties;
import uk.co.nstauthority.licensingmanagementservice.configuration.SamlProperties;
import uk.co.nstauthority.licensingmanagementservice.configuration.WebSecurityConfiguration;
import uk.co.nstauthority.licensingmanagementservice.document.search.DocumentTemplateSearchStringToTabConverter;
import uk.co.nstauthority.licensingmanagementservice.energyportal.epa.EpaRequestHandler;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisationgroup.OrganisationGroupQueryService;
import uk.co.nstauthority.licensingmanagementservice.hibernate.HibernateQueryCounter;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationAccessService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action.LicenceContinuationActionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionStagedPayloadService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.LicencePositionStagedPayloadViewService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.SubareaOptionArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaequity.SubareaEquityOptionsService;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisationService;
import uk.co.nstauthority.licensingmanagementservice.licence.overview.LicenceSummaryCardService;
import uk.co.nstauthority.licensingmanagementservice.licence.overview.action.LicenceActionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionViewService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleStateService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetailService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulephase.LicenceSchedulePhaseService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulerate.LicenceScheduleRateService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduleterm.LicenceScheduleTermService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.otherscheduleevent.OtherScheduleEventService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.requestpurpose.SwpApplicationRequestPurposeService;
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
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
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
    AbstractControllerTest.AccessRulesAndArgumentResolvers.class,
    ControllerAdviceService.class,
    DefaultPageControllerAdvice.class,
    ErrorService.class,
    WebSecurityConfiguration.class,
    WebMvcConfiguration.class,
    UserDetailService.class,
    TopNavigationService.class,
    TeamManagementHandlerInterceptor.class,
    AccessHandlerInterceptor.class,
    ErrorSummaryItemsHandlerInterceptor.class,
    RequestLogFilter.class,
    PostAuthenticationRequestMdcFilter.class,
    AnalyticsConfiguration.class,
    DocumentTemplateSearchStringToTabConverter.class,
    FeatureFlagService.class,
    PhasedReleaseInterceptor.class,
    EnergyPortalAccountsControllerAdvice.class,
    SubareaOptionArgumentResolver.class,
    RegulatorRoleService.class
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
  protected FurtherInformationRequestService furtherInformationRequestService;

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

  @MockitoBean
  protected LicenceScheduleTermService licenceScheduleTermService;

  @MockitoBean
  protected LicenceSchedulePhaseService licenceSchedulePhaseService;

  @MockitoBean
  protected LicenceScheduleRateService licenceScheduleRateService;

  @MockitoBean
  protected OtherScheduleEventService otherScheduleEventService;

  @MockitoBean
  protected SwpApplicationRequestPurposeService swpApplicationRequestPurposeService;

  @MockitoBean
  protected LicenceContinuationActionService licenceContinuationActionService;

  @MockitoBean
  protected ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;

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

  protected void givenUserIsMemberOfTeamTypes(ServiceUserDetail user, TeamType... teamTypes) {
    when(teamManagementService.getTeamTypesUserIsMemberOf(user.wuaId())).thenReturn(Set.of(teamTypes));
  }

  @BeforeEach
  void setupAbstractControllerTest() {
    regulatorUser = ServiceUserDetailTestUtil.newBuilder()
        .withWuaId(REGULATOR_USER_WUA_ID)
        .build();
  }

  /**
   * Loads every access rule and argument resolver in main code, so a controller test cannot pass because a rule
   * was never registered. {@link AccessRuleRegistrationTest} fails if this scan stops finding one.
   */
  @TestConfiguration
  @ComponentScan(
      basePackageClasses = AbstractControllerTest.class,
      useDefaultFilters = false,
      includeFilters = @ComponentScan.Filter(
          type = FilterType.ASSIGNABLE_TYPE,
          classes = {
              AccessInterceptorRule.class,
              HandlerMethodArgumentResolver.class,
              HandlerMethodEntityResolver.class
          }
      ),
      excludeFilters = @ComponentScan.Filter(type = FilterType.CUSTOM, classes = TestSourceSetFilter.class)
  )
  public static class AccessRulesAndArgumentResolvers {
  }

  static class TestSourceSetFilter implements TypeFilter {

    private static final String TEST_CLASSES_LOCATION = AbstractControllerTest.class.getProtectionDomain()
        .getCodeSource()
        .getLocation()
        .toString();

    @Override
    public boolean match(MetadataReader metadataReader, MetadataReaderFactory metadataReaderFactory) throws IOException {
      return metadataReader.getResource().getURL().toString().startsWith(TEST_CLASSES_LOCATION);
    }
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