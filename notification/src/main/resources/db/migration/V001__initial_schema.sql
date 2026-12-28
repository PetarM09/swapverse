-- user_id is the id from the core service; there is no foreign key between two databases.
CREATE TABLE notification (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, user_id bigint NOT NULL,
 kind text NOT NULL, payload jsonb NOT NULL DEFAULT '{}', created_at timestamptz NOT NULL DEFAULT now(), read_at timestamptz
);
CREATE INDEX ix_notification_user ON notification(user_id,created_at DESC);
