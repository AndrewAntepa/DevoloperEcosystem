CREATE TABLE safebox.backups (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    project_id UUID,
    label VARCHAR(255) NOT NULL,
    storage_path VARCHAR(1024) NOT NULL,
    checksum_sha256 VARCHAR(64) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_safebox_backups_owner_id
    ON safebox.backups (owner_id);

CREATE INDEX ix_safebox_backups_project_id
    ON safebox.backups (project_id);

CREATE TABLE safebox.releases (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    project_id UUID,
    deployment_id UUID,
    version VARCHAR(100) NOT NULL,
    backup_id UUID,
    released_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ux_safebox_releases_deployment_id UNIQUE (deployment_id),
    CONSTRAINT fk_safebox_releases_backup
        FOREIGN KEY (backup_id) REFERENCES safebox.backups (id) ON DELETE SET NULL
);

CREATE INDEX ix_safebox_releases_owner_id
    ON safebox.releases (owner_id);

CREATE INDEX ix_safebox_releases_project_id
    ON safebox.releases (project_id);
