package uk.co.nstauthority.licensingmanagementservice.caseevent;

import java.util.UUID;

public class CaseEventTestUtil {

  private CaseEventTestUtil() {}

  public static CaseEvent withId(UUID id) {
    return new CaseEvent(id);
  }
}
