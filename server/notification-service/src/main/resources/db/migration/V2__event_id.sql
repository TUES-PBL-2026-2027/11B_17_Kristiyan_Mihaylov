ALTER TABLE notifications ADD COLUMN event_id UUID;

UPDATE notifications SET event_id = gen_random_uuid();

ALTER TABLE notifications
    ALTER COLUMN event_id SET NOT NULL,
    ALTER COLUMN job_request_id DROP NOT NULL,
    ADD CONSTRAINT uq_notifications_event_id_user_id UNIQUE (event_id, user_id);
