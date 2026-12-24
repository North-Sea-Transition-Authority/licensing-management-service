CREATE TABLE swp_record_of_decision_new_work_programme(
    id UUID PRIMARY KEY,
    application_detail_id UUID NOT NULL,
    category TEXT NOT NULL,
    other_category_name TEXT,
    description TEXT NOT NULL,
    commitment TEXT NOT NULL,
    date_option TEXT NOT NULL,
    licence_schedule_term_id UUID,
    licence_schedule_phase_id UUID,
    relative_duration_days INTEGER,
    relative_duration_months INTEGER,
    relative_duration_years INTEGER,
    comments TEXT,
    CONSTRAINT swp_record_of_decision_new_work_programme_fk FOREIGN KEY (application_detail_id)
        REFERENCES schedule_work_programme_application_details (id),
    CONSTRAINT swp_record_of_decision_new_work_programme_term_fk FOREIGN KEY (licence_schedule_term_id)
        REFERENCES licence_schedule_terms (id),
    CONSTRAINT swp_record_of_decision_new_work_programme_phase_fk FOREIGN KEY (licence_schedule_phase_id)
        REFERENCES licence_schedule_phases (id)
);

CREATE INDEX swp_record_of_decision_new_work_programme_idx
    ON swp_record_of_decision_new_work_programme(application_detail_id);

CREATE TABLE swp_record_of_decision_new_work_programme_aud(
    rev SERIAL,
    revtype NUMERIC,
    id UUID,
    application_detail_id UUID,
    category TEXT,
    other_category_name TEXT,
    description TEXT,
    commitment TEXT,
    date_option TEXT,
    licence_schedule_term_id UUID,
    licence_schedule_phase_id UUID,
    relative_duration_days INTEGER,
    relative_duration_months INTEGER,
    relative_duration_years INTEGER,
    comments TEXT,
    CONSTRAINT swp_record_of_decision_new_work_programme_aud_pk PRIMARY KEY (rev, id),
    CONSTRAINT swp_record_of_decision_new_work_programme_aud_rev_fk FOREIGN KEY (rev)
        REFERENCES audit_revisions (rev)
);

CREATE INDEX swp_record_of_decision_new_work_programme_aud_rev_idx
    ON swp_record_of_decision_new_work_programme_aud (rev);
