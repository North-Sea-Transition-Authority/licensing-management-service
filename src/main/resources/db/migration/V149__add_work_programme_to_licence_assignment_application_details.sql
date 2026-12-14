ALTER TABLE licence_assignment_application_details
  ADD COLUMN work_programme_completed BOOLEAN,
  ADD COLUMN remaining_obligations TEXT;

ALTER TABLE licence_assignment_application_details_aud
  ADD COLUMN work_programme_completed BOOLEAN,
  ADD COLUMN remaining_obligations TEXT;
