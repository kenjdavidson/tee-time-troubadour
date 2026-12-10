CREATE TABLE user_profiles (
    id VARCHAR(36) PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    role VARCHAR(16) NOT NULL CHECK (role IN ('USER', 'ADMIN'))
);

CREATE TABLE local_credentials (
    profile_id VARCHAR(36) PRIMARY KEY REFERENCES user_profiles(id),
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL
);
