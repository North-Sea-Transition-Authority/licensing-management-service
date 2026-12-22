---
applyTo: "src/main/resources/db/migration/**"
---

# Flyway migration rules

* Never edit a versioned migration that is already on `develop`. Add a new one.
* Columns are `NOT NULL` unless the value is genuinely optional.
* Timestamps use `TIMESTAMPTZ`.
* Table and column names are snake_case with no `lms_` prefix.
* Every foreign key column has an index.
* Deletes run in foreign-key order, children first.
* One concern per script.
* The column type matches the entity field that maps it. Persisted enums are stored as their name, matching
  `@Enumerated(EnumType.STRING)`.
* If the migration changes a table in one of the documented licence areas, check that
  `documentation/businessandtechnical/data-models/` is updated in the same PR.
