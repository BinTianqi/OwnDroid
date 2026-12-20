CREATE TABLE security_logs (
    id INTEGER, -- Given by Android, maybe duplicate after reboot, thus shouldn't be a PRIMARY KEY
    tag INTEGER,
    level INTEGER,
    time INTEGER,
    data TEXT
)