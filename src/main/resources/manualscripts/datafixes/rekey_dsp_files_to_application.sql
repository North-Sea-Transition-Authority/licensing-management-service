-- Re-key DSP files and addendums (including superseded DSPs) from the application detail id to the application id.
-- Run once, as part of the LMS1-826 release. Safe to re-run: re-keyed rows no longer match an application detail id.
UPDATE lms.file_upload_library_uploaded_files f
SET usage_id = d.application_id::text
FROM lms.application_details d
WHERE f.usage_type IN ('FINAL-DECISION-SUPPORT-PAPER', 'FINAL-DECISION-SUPPORT-PAPER-ADDENDUM')
  AND f.usage_id = d.id::text;
