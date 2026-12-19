CREATE INDEX ix_safebox_backups_owner_created
    ON safebox.backups (owner_id, created_at DESC);

CREATE INDEX ix_safebox_backups_owner_project_created
    ON safebox.backups (owner_id, project_id, created_at DESC);

CREATE INDEX ix_safebox_releases_owner_released
    ON safebox.releases (owner_id, released_at DESC);

CREATE INDEX ix_safebox_releases_owner_project_released
    ON safebox.releases (owner_id, project_id, released_at DESC);

CREATE INDEX ix_safebox_releases_backup_id
    ON safebox.releases (backup_id);
