CREATE TABLE events (
    id VARCHAR(36) PRIMARY KEY,
    name TEXT NOT NULL,
    description TEXT NOT NULL,
    event_type VARCHAR(32) NOT NULL,
    start_date VARCHAR(10) NOT NULL,
    end_date VARCHAR(10) NOT NULL
);
