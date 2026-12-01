package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaEndOperation;

public class SubareaEndForm {

  private String subarea;

  static SubareaEndForm from(SubareaEndOperation operation) {
    var form = new SubareaEndForm();
    form.setSubarea(operation.endedSubarea().keyForBlockFeatureId(operation.blockFeatureId()));
    return form;
  }

  public String getSubarea() {
    return subarea;
  }

  public void setSubarea(String subarea) {
    this.subarea = subarea;
  }
}
