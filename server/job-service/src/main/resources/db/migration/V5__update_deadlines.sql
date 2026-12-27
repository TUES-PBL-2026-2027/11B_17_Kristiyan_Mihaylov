ALTER TABLE offers
    ADD COLUMN update_interval_days INTEGER NOT NULL DEFAULT 2 CHECK (update_interval_days BETWEEN 1 AND 14);

ALTER TABLE offers
    ALTER COLUMN update_interval_days DROP DEFAULT;

ALTER TABLE job_updates
    ADD COLUMN late BOOLEAN NOT NULL DEFAULT FALSE;
