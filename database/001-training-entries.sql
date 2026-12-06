CREATE TABLE IF NOT EXISTS training_entries (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    kind VARCHAR(16) NOT NULL,
    entry_date DATE NOT NULL,
    payload LONGTEXT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    INDEX ix_training_entries_user_kind_date (user_id, kind, entry_date)
);
