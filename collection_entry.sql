-- Reference schema for MySQL 8+ / 9.x.
-- The running application also manages this table through Spring Data JPA
-- (spring.jpa.hibernate.ddl-auto=update), so this file is optional for normal startup.
-- Use it when you prefer to initialize the database by hand.

CREATE DATABASE IF NOT EXISTS collection_kb
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE collection_kb;

CREATE TABLE IF NOT EXISTS collection_entry (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    created_at  DATETIME(6)  NOT NULL,
    description VARCHAR(500) DEFAULT NULL,
    platform    VARCHAR(40)  NOT NULL,
    status      ENUM('ACTIVE', 'INVALID') NOT NULL,
    title       VARCHAR(120) NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    url         VARCHAR(2048) NOT NULL,
    why_saved   VARCHAR(50)  NOT NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
