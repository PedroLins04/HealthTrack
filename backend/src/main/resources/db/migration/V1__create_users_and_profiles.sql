CREATE TABLE users (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE profiles (
    user_id UUID PRIMARY KEY,
    birth_date DATE NOT NULL,
    sex VARCHAR(20) NOT NULL,
    height_cm INTEGER NOT NULL,
    objective VARCHAR(30) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_profiles_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_profiles_sex
        CHECK (sex IN ('MALE', 'FEMALE')),
    CONSTRAINT chk_profiles_objective
        CHECK (objective IN ('LOSE_WEIGHT', 'MAINTAIN', 'GAIN_WEIGHT')),
    CONSTRAINT chk_profiles_height
        CHECK (height_cm > 0)
);