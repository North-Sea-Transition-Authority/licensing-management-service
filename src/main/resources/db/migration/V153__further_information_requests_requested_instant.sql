ALTER TABLE further_information_requests ADD COLUMN requested_instant TIMESTAMPTZ NOT NULL DEFAULT now();
ALTER TABLE further_information_requests_aud ADD COLUMN requested_instant TIMESTAMPTZ;
