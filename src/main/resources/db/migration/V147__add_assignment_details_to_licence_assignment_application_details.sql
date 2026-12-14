ALTER TABLE licence_assignment_application_details
  ADD COLUMN retained_interest TEXT,
  ADD COLUMN master_deed_used BOOLEAN,
  ADD COLUMN counterparty_deed BOOLEAN,
  ADD COLUMN controlling_interest_voting_arrangements TEXT,
  ADD COLUMN bare_beneficiaries TEXT;

ALTER TABLE licence_assignment_application_details_aud
  ADD COLUMN retained_interest TEXT,
  ADD COLUMN master_deed_used BOOLEAN,
  ADD COLUMN counterparty_deed BOOLEAN,
  ADD COLUMN controlling_interest_voting_arrangements TEXT,
  ADD COLUMN bare_beneficiaries TEXT;
