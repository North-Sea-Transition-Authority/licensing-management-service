package uk.co.nstauthority.licensingmanagementservice.authorisation.rules;

import org.springframework.core.Ordered;

/**
 * {@code @Order} values for {@link AccessInterceptorRule}s. The first failing rule decides the response, so cheaper and
 * broader checks run first. Rules in the same band run in no guaranteed order and must not depend on each other.
 */
public final class AccessInterceptorRuleOrder {

  /** Checks on the user alone, such as team membership and roles. */
  public static final int USER_PERMISSION = 1;

  /** Checks that the user can access the entity in the path. */
  public static final int ENTITY_ACCESS = 8;

  /**
   * Checks on the entity's state, that the entities in the path belong together, or the actions the user can take on
   * it. Runs after access is confirmed.
   */
  public static final int ENTITY_STATE = 9;

  /** Checks that a licence position change in the path exists, is of the right type and belongs to its position. */
  public static final int CHANGE_VALIDITY = 10;

  /** Rules with side effects, which must only run once every check has passed. */
  public static final int AFTER_ACCESS_CHECKS = Ordered.LOWEST_PRECEDENCE;

  private AccessInterceptorRuleOrder() {
  }
}
