CREATE TABLE devpulse.monitored_services (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    project_id UUID,
    name VARCHAR(255) NOT NULL,
    api_key_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ux_devpulse_monitored_services_api_key_hash UNIQUE (api_key_hash)
);

CREATE INDEX ix_devpulse_monitored_services_owner_id
    ON devpulse.monitored_services (owner_id);

CREATE INDEX ix_devpulse_monitored_services_project_id
    ON devpulse.monitored_services (project_id);

CREATE TABLE devpulse.error_events (
    id UUID PRIMARY KEY,
    service_id UUID NOT NULL,
    level VARCHAR(16) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    stack_trace TEXT,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_devpulse_error_events_service
        FOREIGN KEY (service_id) REFERENCES devpulse.monitored_services (id) ON DELETE CASCADE
);

CREATE INDEX ix_devpulse_error_events_service_occurred
    ON devpulse.error_events (service_id, occurred_at);
