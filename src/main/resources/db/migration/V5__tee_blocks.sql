CREATE TABLE tee_blocks (
    id VARCHAR(36) PRIMARY KEY,
    event_id VARCHAR(36) NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    date VARCHAR(10) NOT NULL,
    start_time VARCHAR(8) NOT NULL,
    end_time VARCHAR(8) NOT NULL,
    spacing_interval INTEGER NOT NULL CHECK (spacing_interval > 0)
);
