CREATE TABLE cpif_categories (
    filter_id INTEGER NOT NULL REFERENCES cpif2 (id) ON DELETE CASCADE,
    category TEXT NOT NULL
)