package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.supportinginformation;

import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileUsage;
import uk.co.nstauthority.licensingmanagementservice.file.FileUsageType;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;

record LicenceAssignmentApplicationSupportingInformationFileUsage(
    String usageId,
    String usageType,
    String documentType
) implements ApplicationFileUsage {

  static LicenceAssignmentApplicationSupportingInformationFileUsage fromApplication(
      LicenceAssignmentApplicationDetail licenceAssignmentApplicationDetail
  ) {
    return new LicenceAssignmentApplicationSupportingInformationFileUsage(
        licenceAssignmentApplicationDetail.getId().toString(),
        FileUsageType.LICENCE_ASSIGNMENT_APPLICATION_SUPPORTING_DOCUMENT.getUsageType(),
        "licence-assignment-application-supporting-document"
    );
  }
}
