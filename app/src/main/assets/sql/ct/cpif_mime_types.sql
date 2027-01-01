CREATE TABLE cpif_mime_types (
    filter_id INTEGER NOT NULL REFERENCES cpif2 (id) ON DELETE CASCADE,
    mime TEXT NOT NULL
)