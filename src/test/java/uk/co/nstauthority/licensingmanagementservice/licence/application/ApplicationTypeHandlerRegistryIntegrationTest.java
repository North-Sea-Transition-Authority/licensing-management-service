package uk.co.nstauthority.licensingmanagementservice.licence.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import uk.co.nstauthority.licensingmanagementservice.util.IntegrationTest;

@IntegrationTest
class ApplicationTypeHandlerRegistryIntegrationTest {

  @Autowired
  private ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;

  @Test
  void getHandler_everyApplicationTypeHasAHandlerForThatType() {
    var supportedTypes = Arrays.stream(ApplicationType.values())
        .map(type -> applicationTypeHandlerRegistry.getHandler(type).supportedType())
        .toList();

    assertThat(supportedTypes).containsExactly(ApplicationType.values());
  }
}
