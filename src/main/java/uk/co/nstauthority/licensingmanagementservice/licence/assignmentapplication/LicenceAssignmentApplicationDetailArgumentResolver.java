package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import uk.co.nstauthority.licensingmanagementservice.argumentresolver.HandlerMethodEntityResolver;

@Component
class LicenceAssignmentApplicationDetailArgumentResolver
    implements HandlerMethodEntityResolver<LicenceAssignmentApplicationDetail> {

  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  LicenceAssignmentApplicationDetailArgumentResolver(
      LicenceAssignmentApplicationService licenceAssignmentApplicationService
  ) {
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
  }

  @Override
  public Class<LicenceAssignmentApplicationDetail> entityClass() {
    return LicenceAssignmentApplicationDetail.class;
  }

  @Override
  public Optional<LicenceAssignmentApplicationDetail> resolve(String id) {
    return licenceAssignmentApplicationService.findDetailById(UUID.fromString(id));
  }
}
