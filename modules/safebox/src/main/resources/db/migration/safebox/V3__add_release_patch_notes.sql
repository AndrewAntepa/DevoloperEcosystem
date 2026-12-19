ALTER TABLE safebox.releases ADD COLUMN summary TEXT;
ALTER TABLE safebox.releases ADD COLUMN new_features TEXT;
ALTER TABLE safebox.releases ADD COLUMN bug_fixes TEXT;
ALTER TABLE safebox.releases ADD COLUMN known_issues TEXT;
ALTER TABLE safebox.releases ADD COLUMN updated_at TIMESTAMP WITH TIME ZONE;

UPDATE safebox.releases
SET updated_at = released_at
WHERE updated_at IS NULL;

ALTER TABLE safebox.releases
    ALTER COLUMN updated_at SET NOT NULL;
