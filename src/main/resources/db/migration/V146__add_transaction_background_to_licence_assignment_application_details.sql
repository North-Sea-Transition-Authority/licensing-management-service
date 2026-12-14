ALTER TABLE licence_assignment_application_details
  ADD COLUMN contractual_effective_date DATE,
  ADD COLUMN assignment_description TEXT,
  ADD COLUMN rationale TEXT;

ALTER TABLE licence_assignment_application_details_aud
  ADD COLUMN contractual_effective_date DATE,
  ADD COLUMN assignment_description TEXT,
  ADD COLUMN rationale TEXT;
