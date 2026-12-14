package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions;

import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;

public interface LicenceAssignmentApplicationQuestionTask {

  LicenceAssignmentApplicationQuestionCategory getCategory();

  boolean isComplete(LicenceAssignmentApplicationDetail detail);

  String getUrl(LicenceAssignmentApplicationDetail detail);

}
