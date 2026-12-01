-- Reference schema for MySQL 8+ / 9.x.
-- The running application also manages this table through Spring Data JPA
-- (spring.jpa.hibernate.ddl-auto=update), so this file is optional for normal startup.
-- Run collection_entry.sql first when initializing both tables manually.

CREATE DATABASE IF NOT EXISTS collection_kb
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE collection_kb;

CREATE TABLE IF NOT EXISTS tree_node (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    name       VARCHAR(80) NOT NULL,
    node_type  ENUM('LEAF', 'PURPOSE', 'ROOT') NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    entry_id   BIGINT      DEFAULT NULL,
    parent_id  BIGINT      DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_tree_node_entry (entry_id),
    KEY idx_tree_node_parent (parent_id),
    KEY idx_tree_node_type (node_type),
    KEY idx_tree_node_entry (entry_id),
    CONSTRAINT fk_tree_node_parent FOREIGN KEY (parent_id) REFERENCES tree_node (id),
    CONSTRAINT fk_tree_node_entry FOREIGN KEY (entry_id) REFERENCES collection_entry (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
