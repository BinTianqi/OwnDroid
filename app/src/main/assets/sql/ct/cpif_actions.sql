CREATE TABLE cpif_actions (
    filter_id INTEGER NOT NULL REFERENCES cpif2 (id) ON DELETE CASCADE,
    action_str TEXT NOT NULL
)