CREATE TABLE cpif2 (
    id INTEGER PRIMARY KEY,
    action_str TEXT,
    category TEXT,
    mime_type TEXT,
    direction INTEGER,
    created_at INTEGER,
    enabled INTEGER DEFAULT TRUE,
    empty_mime INTEGER NOT NULL DEFAULT FALSE
)