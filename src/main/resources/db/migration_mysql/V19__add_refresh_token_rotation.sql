CREATE TABLE `auth_refresh_token` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `token_hash` CHAR(64) NOT NULL,
    `member_id` BIGINT NOT NULL,
    `family_id` CHAR(36) NOT NULL,
    `expires_at` DATETIME(6) NOT NULL,
    `consumed_at` DATETIME(6) NULL,
    `revoked_at` DATETIME(6) NULL,
    `replaced_by_hash` CHAR(64) NULL,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_auth_refresh_token_hash` (`token_hash`),
    INDEX `idx_auth_refresh_member_family` (`member_id`, `family_id`),
    CONSTRAINT `fk_auth_refresh_member`
        FOREIGN KEY (`member_id`) REFERENCES `family_member` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
