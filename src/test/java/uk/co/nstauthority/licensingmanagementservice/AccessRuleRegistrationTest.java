package uk.co.nstauthority.licensingmanagementservice;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.argumentresolver.HandlerMethodEntityResolver;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.AccessInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.InterceptorRuleTestEndpoints;

@ContextConfiguration(classes = InterceptorRuleTestEndpoints.class)
class AccessRuleRegistrationTest extends AbstractControllerTest {

  private static final List<Class<?>> REGISTERED_TYPES = List.of(
      AccessInterceptorRule.class,
      HandlerMethodArgumentResolver.class,
      HandlerMethodEntityResolver.class
  );

  @Autowired
  private ApplicationContext applicationContext;

  @Test
  void everyAccessRuleAndArgumentResolverIsRegisteredOnce() {
    var productionImplementations = productionImplementations();

    var notRegisteredOnce = productionImplementations.stream()
        .filter(implementation -> applicationContext.getBeanNamesForType(implementation).length != 1)
        .map(Class::getName)
        .toList();

    assertThat(productionImplementations).isNotEmpty();
    assertThat(notRegisteredOnce)
        .withFailMessage("Not registered exactly once in the AbstractControllerTest context, so controller tests "
            + "would skip or double-apply them: %s", notRegisteredOnce)
        .isEmpty();
  }

  private static List<Class<?>> productionImplementations() {
    return new ClassFileImporter()
        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
        .importPackages("uk.co.nstauthority.licensingmanagementservice")
        .stream()
        .filter(javaClass -> !javaClass.isInterface() && !javaClass.getModifiers().contains(JavaModifier.ABSTRACT))
        .filter(javaClass -> REGISTERED_TYPES.stream().anyMatch(javaClass::isAssignableTo))
        .<Class<?>>map(JavaClass::reflect)
        .toList();
  }
}
