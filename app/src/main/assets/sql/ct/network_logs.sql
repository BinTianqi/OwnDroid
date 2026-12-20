CREATE TABLE network_logs (
    -- Given by Android, maybe duplicate after reboot, maybe NULL on older Android versions,
    -- thus shouldn't be a PRIMARY KEY
    id INTEGER,
    package TEXT,
    time INTEGER,
    type TEXT NOT NULL,

    -- Used for DNS events
    host TEXT,
    count INTEGER,
    addresses TEXT,

    -- Used for CONNECT events
    address TEXT,
    port INTEGER
)