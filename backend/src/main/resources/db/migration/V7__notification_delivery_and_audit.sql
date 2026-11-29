ALTER TABLE notifications ADD COLUMN deliver_at timestamptz;
ALTER TABLE notifications ADD COLUMN dedup_key varchar(200);
ALTER TABLE notifications ADD COLUMN pushed_at timestamptz;

UPDATE notifications SET deliver_at = created_at WHERE deliver_at IS NULL;
UPDATE notifications
SET dedup_key = CASE
    WHEN activity_id IS NOT NULL THEN 'activity-published:' || activity_id::text
    ELSE type || ':' || id::text
END
WHERE dedup_key IS NULL;

ALTER TABLE notifications ALTER COLUMN deliver_at SET NOT NULL;

CREATE INDEX ix_notifications_user_deliver
    ON notifications (user_id, deliver_at, created_at DESC);

CREATE INDEX ix_notifications_due_unpushed
    ON notifications (deliver_at, pushed_at)
    WHERE pushed_at IS NULL;

CREATE UNIQUE INDEX ux_notifications_user_type_dedup
    ON notifications (user_id, type, dedup_key)
    WHERE dedup_key IS NOT NULL;

CREATE TABLE notification_preferences (
    user_id uuid PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    timezone varchar(64) NOT NULL DEFAULT 'UTC',
    quiet_hours_start time,
    quiet_hours_end time,
    email_enabled boolean NOT NULL DEFAULT false,
    muted_types text[] NOT NULL DEFAULT '{}',
    updated_at timestamptz NOT NULL,
    CONSTRAINT ck_notification_preferences_quiet_hours
        CHECK ((quiet_hours_start IS NULL AND quiet_hours_end IS NULL)
            OR (quiet_hours_start IS NOT NULL AND quiet_hours_end IS NOT NULL))
);

CREATE INDEX ix_notification_preferences_quiet_hours
    ON notification_preferences (timezone)
    WHERE quiet_hours_start IS NOT NULL;

CREATE TABLE audit_logs (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    school_id uuid,
    actor_id uuid REFERENCES users (id),
    action varchar(80) NOT NULL,
    entity_type varchar(40),
    entity_id uuid,
    ip inet,
    user_agent text,
    metadata jsonb,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX ix_audit_logs_school_created ON audit_logs (school_id, created_at DESC);
CREATE INDEX ix_audit_logs_actor_created ON audit_logs (actor_id, created_at DESC);
CREATE INDEX ix_audit_logs_entity ON audit_logs (entity_type, entity_id);
