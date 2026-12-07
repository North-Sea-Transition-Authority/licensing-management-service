---
applyTo: "src/test/**"
---

# Test rules

These come from the `writing-tests` skill in `.claude/skills/`. Apply them to new and changed tests only.

## Coverage

* New logic and new branches need tests, including small methods on records and enums. Ask whether a test would
  fail if the new `if` were removed.
* Test the forks in logic, not plumbing. A service method that only wraps a repository call needs one test.
* Use `@IntegrationTest` only when the wiring is what's being tested: interceptor rules, argument resolvers,
  migrations or custom `@Query` methods. Don't write one that just exercises JPA.

## Structure

* Setup, act and assert, separated by blank lines.
* Name tests `methodName_whenSomething_thenSomething`, or just `methodName` when there is only one test.
* Use a parameterised test rather than near-identical copies.
* Build entities with the matching `*TestUtil` builder. Don't hand-roll helpers or mock entities.

## Assertions

* Assert on the whole object with an expected value or `usingRecursiveComparison()`, not field by field,
  `isNotNull()` or `hasErrors()`.
* Assert exactly what was saved with `assertArg`, e.g.
  `verify(repository).save(assertArg(saved -> assertThat(saved).usingRecursiveComparison().isEqualTo(expected)))`.
  Use an `ArgumentCaptor` only as a last resort, e.g. to avoid `any()` in a `when()`.
* Validator tests assert the field and message of each error.
* Controller tests assert every model attribute. Tests expecting a 403 assert `status().reason()`, so each rule is
  told apart.

## Mocking

* Unit tests use `@ExtendWith(MockitoExtension.class)` and `@InjectMocks`.
* Stub and verify with real values, not `any()` or `argThat()`. Use a typed matcher only when the value can't be
  built in the test.
* No `lenient()`, unused mocks, or `verify` of a call that is already stubbed.
* Don't mock simple utilities, records or entities.
* Don't mock `Clock`. Use a `Clock.fixed(...)` constant and pass it to the class under test's constructor.
