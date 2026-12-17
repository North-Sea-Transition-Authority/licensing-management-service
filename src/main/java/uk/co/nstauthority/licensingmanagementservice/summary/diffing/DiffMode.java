package uk.co.nstauthority.licensingmanagementservice.summary.diffing;

import java.util.Arrays;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

public enum DiffMode {

  NO_DIFF("no-diffing"),
  DIFF_WITH_PREVIOUS("diff-with-previous");

  private final String anchor;

  DiffMode(String anchor) {
    this.anchor = anchor;
  }

  public static DiffMode of(boolean compareWithPrevious) {
    return compareWithPrevious ? DIFF_WITH_PREVIOUS : NO_DIFF;
  }

  public String getAnchor() {
    return anchor;
  }

  @Component
  public static class StringToEnumConverter implements Converter<String, DiffMode> {

    @Override
    public DiffMode convert(String source) {
      return Arrays.stream(DiffMode.values())
          .filter(diffMode -> diffMode.getAnchor().equalsIgnoreCase(source) || diffMode.name().equalsIgnoreCase(source))
          .findFirst()
          .orElse(NO_DIFF);
    }
  }

  @Component
  public static class EnumToStringConverter implements Converter<DiffMode, String> {

    @Override
    public String convert(DiffMode source) {
      return source.getAnchor();
    }
  }
}
