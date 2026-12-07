package uk.co.nstauthority.licensingmanagementservice.mockups.decisionjourney;

import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import uk.co.nstauthority.licensingmanagementservice.components.duration.ThreeFieldDurationInput;

public final class MockupPeriods {

  private MockupPeriods() {
  }

  public static Period parse(ThreeFieldDurationInput input) {
    if (input == null) {
      return Period.ZERO;
    }
    return Period.of(toInt(input.getYears()), toInt(input.getMonths()), toInt(input.getDays()));
  }

  public static String format(Period period) {
    var parts = new ArrayList<String>();
    addPart(parts, period.getYears(), "year");
    addPart(parts, period.getMonths(), "month");
    addPart(parts, period.getDays(), "day");
    return parts.isEmpty() ? "0 days" : String.join(", ", parts);
  }

  // Mockups skip validation, so blank or invalid input counts as zero
  private static int toInt(String value) {
    try {
      return Integer.parseInt(value.trim());
    } catch (RuntimeException e) {
      return 0;
    }
  }

  private static void addPart(List<String> parts, int amount, String unit) {
    if (amount != 0) {
      parts.add(amount + " " + unit + (Math.abs(amount) == 1 ? "" : "s"));
    }
  }
}
