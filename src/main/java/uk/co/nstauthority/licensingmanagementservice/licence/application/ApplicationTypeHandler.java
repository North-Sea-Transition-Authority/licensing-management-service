package uk.co.nstauthority.licensingmanagementservice.licence.application;

import jakarta.annotation.Nullable;
import java.time.LocalDate;
import java.util.UUID;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;

/**
 * {@link ApplicationTypeHandlerRegistry} fails at startup unless every {@link ApplicationType} has exactly one.
 */
public interface ApplicationTypeHandler {

  ApplicationType supportedType();

  ApplicationDetail getDetail(UUID applicationDetailId);

  boolean userCanUseAction(ApplicationDetail detail, ServiceUserDetail user, CommonApplicationAction action);

  String getOverviewUrl(ApplicationDetail detail, @Nullable OverviewTab tab);

  ApplicationDetail createUpdateVersion(
      ApplicationDetail detail,
      ServiceUserDetail user,
      @Nullable LocalDate updateDeadlineDate,
      String updateReason
  );

  /**
   * Moves every version of the application to withdrawn and saves the reason. The case event and emails are left to
   * the caller.
   */
  void withdraw(ApplicationDetail detail, String withdrawalReason);
}
