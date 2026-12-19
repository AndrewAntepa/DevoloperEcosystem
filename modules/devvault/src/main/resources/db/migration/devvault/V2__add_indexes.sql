CREATE INDEX ix_devvault_projects_owner_created
    ON devvault.projects (owner_id, created_at DESC);
