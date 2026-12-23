CREATE TABLE IF NOT EXISTS gis_framework_failed_shape_migrations (
  si_id INTEGER PRIMARY KEY
, errors JSONB NOT NULL
, failed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS gis_framework_failed_shape_migrations_aud (
  rev SERIAL
, revtype NUMERIC
, si_id INTEGER
, errors JSONB
, failed_at TIMESTAMPTZ
, CONSTRAINT gis_framework_failed_shape_migrations_aud_pk PRIMARY KEY (rev, si_id)
, CONSTRAINT gis_framework_failed_shape_migrations_aud_fk FOREIGN KEY (rev) REFERENCES audit_revisions (rev)
);

CREATE INDEX gis_framework_failed_shape_migrations_aud_rev_idx ON gis_framework_failed_shape_migrations_aud (rev);
