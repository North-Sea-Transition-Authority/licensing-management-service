package uk.co.nstauthority.licensingmanagementservice.licence.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ApplicationTypeHandlerRegistryTest {

  @Test
  void getHandler_whenEveryTypeHasAHandler_thenReturnsTheHandlerForTheType() {
    var handlers = Arrays.stream(ApplicationType.values())
        .map(ApplicationTypeHandlerRegistryTest::handlerFor)
        .toList();

    var registry = new ApplicationTypeHandlerRegistry(handlers);

    assertThat(Arrays.stream(ApplicationType.values()).map(registry::getHandler).toList())
        .containsExactlyElementsOf(handlers);
  }

  @Test
  void applicationTypeHandlerRegistry_whenATypeHasNoHandler_thenThrows() {
    var handlers = List.of(
        handlerFor(ApplicationType.CONTINUATION_APPLICATION),
        handlerFor(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION)
    );

    assertThatThrownBy(() -> new ApplicationTypeHandlerRegistry(handlers))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("No ApplicationTypeHandler for [LICENCE_ASSIGNMENT_APPLICATION]");
  }

  @Test
  void applicationTypeHandlerRegistry_whenATypeHasTwoHandlers_thenThrows() {
    var handlers = new ArrayList<>(Arrays.stream(ApplicationType.values())
        .map(ApplicationTypeHandlerRegistryTest::handlerFor)
        .toList());
    handlers.add(handlerFor(ApplicationType.CONTINUATION_APPLICATION));

    assertThatThrownBy(() -> new ApplicationTypeHandlerRegistry(handlers))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageStartingWith("More than one ApplicationTypeHandler for CONTINUATION_APPLICATION");
  }

  private static ApplicationTypeHandler handlerFor(ApplicationType applicationType) {
    var handler = mock(ApplicationTypeHandler.class);
    when(handler.supportedType()).thenReturn(applicationType);
    return handler;
  }
}
