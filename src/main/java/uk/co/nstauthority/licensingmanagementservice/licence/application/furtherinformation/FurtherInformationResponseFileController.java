package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import uk.co.fivium.fileuploadlibrary.fds.FileDeleteResponse;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanAccessApplication;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanRespondToFurtherInformationRequest;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;

@Controller
@RequestMapping(
    "/application/{applicationType}/{applicationDetailId}" +
        "/further-information-request/{furtherInformationRequestId}/response-files"
)
@InvokingUserCanAccessApplication(viewOnly = true)
public class FurtherInformationResponseFileController {

  private final ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;
  private final FurtherInformationRequestService furtherInformationRequestService;
  private final FileControllerHelperService fileControllerHelperService;

  public FurtherInformationResponseFileController(
      ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry,
      FurtherInformationRequestService furtherInformationRequestService,
      FileControllerHelperService fileControllerHelperService
  ) {
    this.applicationTypeHandlerRegistry = applicationTypeHandlerRegistry;
    this.furtherInformationRequestService = furtherInformationRequestService;
    this.fileControllerHelperService = fileControllerHelperService;
  }

  @GetMapping("/{fileId}")
  public ResponseEntity<InputStreamResource> download(
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId,
      @PathVariable UUID furtherInformationRequestId,
      @PathVariable UUID fileId,
      ServiceUserDetail user
  ) {
    var application = applicationTypeHandlerRegistry.getHandler(applicationType)
        .getDetail(applicationDetailId)
        .getApplication();

    furtherInformationRequestService.findRequestOnApplication(furtherInformationRequestId, application.getId())
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "No further information request %s on application %s".formatted(
                furtherInformationRequestId,
                application.getId()
            )
        ));

    return fileControllerHelperService.download(
        fileId,
        () -> FurtherInformationResponseFileUsage.fromRequestId(furtherInformationRequestId),
        user
    );
  }

  @PostMapping("/delete/{fileId}")
  @InvokingUserCanRespondToFurtherInformationRequest
  ResponseEntity<FileDeleteResponse> delete(
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId,
      @PathVariable UUID furtherInformationRequestId,
      @PathVariable UUID fileId,
      ServiceUserDetail user
  ) {
    return fileControllerHelperService.deleteUnlinked(fileId, user);
  }
}
