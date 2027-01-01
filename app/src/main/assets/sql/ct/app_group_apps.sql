CREATE TABLE app_group_apps(
    group_id INTEGER REFERENCES app_groups (id) ON DELETE CASCADE,
    package_name TEXT NOT NULL,
    UNIQUE(group_id, package_name) ON CONFLICT IGNORE
)