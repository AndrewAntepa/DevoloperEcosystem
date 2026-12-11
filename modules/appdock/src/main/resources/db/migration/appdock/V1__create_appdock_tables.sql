CREATE TABLE appdock.servers (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    host VARCHAR(255) NOT NULL,
    environment VARCHAR(16) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_appdock_servers_owner_id
    ON appdock.servers (owner_id);

CREATE TABLE appdock.deployments (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    server_id UUID NOT NULL,
    project_id UUID,
    version VARCHAR(100) NOT NULL,
    status VARCHAR(32) NOT NULL,
    deployed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_appdock_deployments_server
        FOREIGN KEY (server_id) REFERENCES appdock.servers (id) ON DELETE CASCADE
);

CREATE INDEX ix_appdock_deployments_owner_id
    ON appdock.deployments (owner_id);

CREATE INDEX ix_appdock_deployments_server_id
    ON appdock.deployments (server_id);

CREATE INDEX ix_appdock_deployments_project_id
    ON appdock.deployments (project_id);
