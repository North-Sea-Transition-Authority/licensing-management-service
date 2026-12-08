package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerMapping;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPositionArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaequity.SubareaEquityOptionsService;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.position.feature.FeatureTestUtil;

@ExtendWith(MockitoExtension.class)
class SubareaOptionArgumentResolverTest {

  private static final CorrectionPosition CORRECTION_POSITION = new CorrectionPosition.Executed(
      LicenceCorrectionTestUtil.newBuilder().build(),
      LicencePositionTestUtil.newBuilder().build()
  );
  private static final SubareaOption SUBAREA_OPTION = new SubareaOption(
      FeatureTestUtil.builder().withId(UUID.randomUUID()).build(),
      new SubareaDetails(UUID.randomUUID(), "Subarea A", "A")
  );

  @Mock
  private CorrectionPositionArgumentResolver correctionPositionArgumentResolver;

  @Mock
  private SubareaEquityOptionsService subareaEquityOptionsService;

  @InjectMocks
  private SubareaOptionArgumentResolver subareaOptionArgumentResolver;

  @Test
  void resolveArgument_whenSubareaKeyGiven_thenSubareaOptionOnThatPosition() {
    var webRequest = request(Map.of(SubareaOptionArgumentResolver.SUBAREA_KEY, SUBAREA_OPTION.key()));
    when(correctionPositionArgumentResolver.resolveArgument(null, null, webRequest, null)).thenReturn(CORRECTION_POSITION);
    when(subareaEquityOptionsService.getSubareaOptionOrThrow(CORRECTION_POSITION, SUBAREA_OPTION.key()))
        .thenReturn(SUBAREA_OPTION);

    var result = subareaOptionArgumentResolver.resolveArgument(null, null, webRequest, null);

    assertThat(result).isEqualTo(SUBAREA_OPTION);
  }

  @Test
  void resolveArgument_whenSubareaKeyMissing_thenNotFound() {
    var webRequest = request(Map.of());
    when(correctionPositionArgumentResolver.resolveArgument(null, null, webRequest, null)).thenReturn(CORRECTION_POSITION);

    assertThatThrownBy(() -> subareaOptionArgumentResolver.resolveArgument(null, null, webRequest, null))
        .isInstanceOfSatisfying(ResponseStatusException.class,
            exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
  }

  private static ServletWebRequest request(Map<String, String> uriTemplateVariables) {
    var request = new MockHttpServletRequest();
    request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, uriTemplateVariables);
    return new ServletWebRequest(request);
  }
}
