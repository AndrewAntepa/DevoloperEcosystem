CREATE INDEX ix_appdock_servers_owner_created
    ON appdock.servers (owner_id, created_at DESC);

CREATE INDEX ix_appdock_deployments_owner_deployed
    ON appdock.deployments (owner_id, deployed_at DESC);

CREATE INDEX ix_appdock_deployments_owner_project_deployed
    ON appdock.deployments (owner_id, project_id, deployed_at DESC);

CREATE INDEX ix_appdock_deployments_owner_server_deployed
    ON appdock.deployments (owner_id, server_id, deployed_at DESC);
