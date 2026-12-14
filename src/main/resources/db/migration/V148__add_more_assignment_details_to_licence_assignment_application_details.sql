ALTER TABLE licence_assignment_application_details
  ADD COLUMN pre_emption_agreements BOOLEAN,
  ADD COLUMN pre_emption_rights_invokable BOOLEAN,
  ADD COLUMN pre_emption_latest_date DATE,
  ADD COLUMN has_suspended_wells BOOLEAN,
  ADD COLUMN suspended_wells TEXT,
  ADD COLUMN has_pipeline_changes BOOLEAN,
  ADD COLUMN pipeline_references TEXT,
  ADD COLUMN third_party_approvals_obtained BOOLEAN,
  ADD COLUMN outstanding_approvals TEXT;

ALTER TABLE licence_assignment_application_details_aud
  ADD COLUMN pre_emption_agreements BOOLEAN,
  ADD COLUMN pre_emption_rights_invokable BOOLEAN,
  ADD COLUMN pre_emption_latest_date DATE,
  ADD COLUMN has_suspended_wells BOOLEAN,
  ADD COLUMN suspended_wells TEXT,
  ADD COLUMN has_pipeline_changes BOOLEAN,
  ADD COLUMN pipeline_references TEXT,
  ADD COLUMN third_party_approvals_obtained BOOLEAN,
  ADD COLUMN outstanding_approvals TEXT;
