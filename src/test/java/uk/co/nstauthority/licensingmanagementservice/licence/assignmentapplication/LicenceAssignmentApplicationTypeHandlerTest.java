package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationTypeHandlerTest {

  @Mock
  private LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  @InjectMocks
  private LicenceAssignmentApplicationTypeHandler handler;

  @Test
  void getDetail_whenFound_thenReturnsDetail() {
    var detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());
    when(licenceAssignmentApplicationService.findDetailById(detail.getId())).thenReturn(Optional.of(detail));

    var result = handler.getDetail(detail.getId());

    assertThat(result).isSameAs(detail);
  }

  @Test
  void getDetail_whenNotFound_thenNotFound() {
    var detailId = UUID.randomUUID();
    when(licenceAssignmentApplicationService.findDetailById(detailId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> handler.getDetail(detailId))
        .isInstanceOf(ResponseStatusException.class)
        .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
        .isEqualTo(HttpStatus.NOT_FOUND);
  }

  @ParameterizedTest
  @EnumSource(CommonApplicationAction.class)
  void userCanUseAction_alwaysFalse(CommonApplicationAction action) {
    var detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

    var result = handler.userCanUseAction(detail, ServiceUserDetailTestUtil.newBuilder().build(), action);

    assertThat(result).isFalse();
  }
}
