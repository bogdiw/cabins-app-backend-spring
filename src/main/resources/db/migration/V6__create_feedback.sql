CREATE TABLE feedback (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    category VARCHAR(30) NOT NULL,
    rating INT NOT NULL CHECK (rating >= 1 AND rating <= 5),
    contact_back BOOLEAN NOT NULL DEFAULT FALSE,
    message TEXT NOT NULL,
    user_id BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_feedback_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);
