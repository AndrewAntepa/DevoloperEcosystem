CREATE TABLE devvault.project_notes (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    project_id UUID NOT NULL,
    type VARCHAR(16) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_devvault_project_notes_project
        FOREIGN KEY (project_id) REFERENCES devvault.projects (id) ON DELETE CASCADE
);

CREATE INDEX ix_devvault_project_notes_owner_project_updated
    ON devvault.project_notes (owner_id, project_id, updated_at DESC);
