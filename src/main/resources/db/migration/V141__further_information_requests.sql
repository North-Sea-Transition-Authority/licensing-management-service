CREATE TABLE further_information_requests (
    id                UUID PRIMARY KEY,
    application_id    UUID        NOT NULL,
    status            TEXT        NOT NULL,
    deadline_date     DATE        NOT NULL,
    request_reason    TEXT        NOT NULL,
    response          TEXT,
    response_date     DATE,
    response_wua_id   BIGINT,
    CONSTRAINT further_information_requests_application_fk FOREIGN KEY (application_id) REFERENCES applications (id)
);

CREATE INDEX further_information_requests_application_idx ON further_information_requests (application_id);

CREATE TABLE further_information_requests_aud (
    rev               SERIAL,
    revtype           NUMERIC,
    id                UUID,
    application_id    UUID,
    status            TEXT,
    deadline_date     DATE,
    request_reason    TEXT,
    response          TEXT,
    response_date     DATE,
    response_wua_id   BIGINT,
    CONSTRAINT further_information_requests_aud_pk PRIMARY KEY (rev, id),
    CONSTRAINT further_information_requests_aud_rev_fk FOREIGN KEY (rev) REFERENCES audit_revisions (rev)
);

CREATE INDEX further_information_requests_aud_rev_idx ON further_information_requests_aud (rev);
