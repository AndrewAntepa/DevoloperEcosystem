CREATE INDEX ix_devpulse_monitored_services_owner_created
    ON devpulse.monitored_services (owner_id, created_at DESC);

CREATE INDEX ix_devpulse_monitored_services_owner_project_created
    ON devpulse.monitored_services (owner_id, project_id, created_at DESC);
