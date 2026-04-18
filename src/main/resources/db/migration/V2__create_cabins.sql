CREATE TABLE cabins (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    location VARCHAR(100),
    price_per_night DECIMAL(10, 2) NOT NULL,
    max_guests INT NOT NULL,
    owner_id BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cabin_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
);
