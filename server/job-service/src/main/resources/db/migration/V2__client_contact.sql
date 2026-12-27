ALTER TABLE job_requests
    ADD COLUMN client_name  VARCHAR(201) NOT NULL,
    ADD COLUMN client_phone VARCHAR(20)  NOT NULL;
