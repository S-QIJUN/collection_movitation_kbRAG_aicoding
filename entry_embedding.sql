-- Optional reference schema for the semantic index (MySQL 8+ / 9.x).
-- Hibernate creates this table automatically when the application starts.
-- The vector is a normalized 2,560-dimensional float32 array encoded as 10,240 bytes.

CREATE DATABASE IF NOT EXISTS collection_kb
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE collection_kb;

CREATE TABLE IF NOT EXISTS entry_embedding (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    entry_id     BIGINT       NOT NULL,
    model        VARCHAR(80)  NOT NULL,
    dimensions   INT          NOT NULL,
    vector       LONGBLOB     NOT NULL,
    content_hash VARCHAR(64)  NOT NULL,
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_entry_embedding_entry (entry_id),
    KEY idx_entry_embedding_model (model, dimensions)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
