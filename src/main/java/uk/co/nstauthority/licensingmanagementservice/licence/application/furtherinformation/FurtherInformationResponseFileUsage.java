package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import java.util.UUID;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileUsage;
import uk.co.nstauthority.licensingmanagementservice.file.FileUsageType;

public record FurtherInformationResponseFileUsage(
    String usageId,
    String usageType,
    String documentType
) implements ApplicationFileUsage {

  public static FurtherInformationResponseFileUsage fromRequestId(UUID furtherInformationRequestId) {
    return new FurtherInformationResponseFileUsage(
        furtherInformationRequestId.toString(),
        FileUsageType.FURTHER_INFORMATION_RESPONSE_DOCUMENT.getUsageType(),
        "further-information-response-document"
    );
  }
}
