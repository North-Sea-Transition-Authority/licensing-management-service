ALTER TABLE licence_assignment_application_details
  ADD COLUMN has_supporting_documents BOOLEAN,
  ADD COLUMN additional_information TEXT;

ALTER TABLE licence_assignment_application_details_aud
  ADD COLUMN has_supporting_documents BOOLEAN,
  ADD COLUMN additional_information TEXT;
