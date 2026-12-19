ALTER TABLE devpulse.error_events ADD COLUMN fingerprint VARCHAR(64);

CREATE INDEX ix_devpulse_error_events_service_fingerprint_occurred
    ON devpulse.error_events (service_id, fingerprint, occurred_at DESC);
