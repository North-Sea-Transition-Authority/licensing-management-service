package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.util.Arrays;
import uk.co.nstauthority.licensingmanagementservice.fds.TabView;

/**
 * Mockup stand-in for {@code DocumentTemplateSearchTab} with an APPLICATION_PROCESSING tab added for templates used
 * while processing an application, such as the not minded to letter.
 */
public enum MockDocumentTemplateTab {
  CONTINUATION("Continuation", "continuation"),
  EXTENSION_AMENDMENT("Extension Amendment", "extension-amendment"),
  APPLICATION_PROCESSING("Application processing", "application-processing");

  private final String label;
  private final String value;

  MockDocumentTemplateTab(String label, String value) {
    this.label = label;
    this.value = value;
  }

  public String getValue() {
    return value;
  }

  TabView getTabView(int count) {
    return new TabView(name(), "%s (%d)".formatted(label, count), value, value);
  }

  static MockDocumentTemplateTab fromValue(String value) {
    return Arrays.stream(values())
        .filter(tab -> tab.value.equals(value))
        .findFirst()
        .orElse(APPLICATION_PROCESSING);
  }
}
