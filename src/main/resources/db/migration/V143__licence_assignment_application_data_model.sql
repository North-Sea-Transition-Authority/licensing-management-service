ALTER TABLE applications ALTER COLUMN licence_id DROP NOT NULL;

CREATE TABLE licence_assignment_application_details (
  id                  UUID PRIMARY KEY,
  licence_type        TEXT NOT NULL,
  applicant_reference TEXT NOT NULL,
  planned_date        DATE NOT NULL,
  CONSTRAINT laad_application_detail_fk FOREIGN KEY (id) REFERENCES application_details (id)
);

CREATE TABLE licence_assignment_application_details_aud (
  rev                 INTEGER NOT NULL,
  id                  UUID NOT NULL,
  licence_type        TEXT,
  applicant_reference TEXT,
  planned_date        DATE,
  CONSTRAINT licence_assignment_application_details_aud_pk PRIMARY KEY (rev, id),
  CONSTRAINT licence_assignment_application_details_aud_rev_fk FOREIGN KEY (rev) REFERENCES audit_revisions (rev)
);

CREATE INDEX licence_assignment_application_details_aud_rev_idx ON licence_assignment_application_details_aud (rev);

CREATE TABLE licence_assignment_application_licences (
  id                    UUID PRIMARY KEY,
  application_detail_id UUID NOT NULL,
  licence_id            INTEGER NOT NULL,
  display_order         INTEGER NOT NULL,
  CONSTRAINT laal_application_detail_fk FOREIGN KEY (application_detail_id)
    REFERENCES licence_assignment_application_details (id),
  CONSTRAINT laal_licence_fk FOREIGN KEY (licence_id) REFERENCES licences (id),
  CONSTRAINT laal_application_detail_licence_uk UNIQUE (application_detail_id, licence_id)
);

CREATE INDEX laal_licence_idx ON licence_assignment_application_licences (licence_id);

CREATE TABLE licence_assignment_application_licences_aud (
  rev                   INTEGER NOT NULL,
  revtype               NUMERIC,
  id                    UUID NOT NULL,
  application_detail_id UUID,
  licence_id            INTEGER,
  display_order         INTEGER,
  CONSTRAINT licence_assignment_application_licences_aud_pk PRIMARY KEY (rev, id),
  CONSTRAINT licence_assignment_application_licences_aud_rev_fk FOREIGN KEY (rev) REFERENCES audit_revisions (rev)
);

CREATE INDEX licence_assignment_application_licences_aud_rev_idx ON licence_assignment_application_licences_aud (rev);

CREATE TABLE licence_assignment_application_changes (
  id                     UUID PRIMARY KEY,
  application_licence_id UUID NOT NULL,
  change_type            TEXT NOT NULL,
  CONSTRAINT laac_application_licence_fk FOREIGN KEY (application_licence_id)
    REFERENCES licence_assignment_application_licences (id),
  CONSTRAINT laac_application_licence_change_type_uk UNIQUE (application_licence_id, change_type)
);

CREATE TABLE licence_assignment_application_changes_aud (
  rev                    INTEGER NOT NULL,
  revtype                NUMERIC,
  id                     UUID NOT NULL,
  application_licence_id UUID,
  change_type            TEXT,
  CONSTRAINT licence_assignment_application_changes_aud_pk PRIMARY KEY (rev, id),
  CONSTRAINT licence_assignment_application_changes_aud_rev_fk FOREIGN KEY (rev) REFERENCES audit_revisions (rev)
);

CREATE INDEX licence_assignment_application_changes_aud_rev_idx ON licence_assignment_application_changes_aud (rev);
