ALTER TABLE appdock.deployments ADD COLUMN log_output TEXT;
ALTER TABLE appdock.deployments ADD COLUMN previous_deployment_id UUID;

CREATE INDEX ix_appdock_deployments_previous_id
    ON appdock.deployments (previous_deployment_id);
