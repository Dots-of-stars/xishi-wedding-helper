CREATE TABLE `family_activity` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `actor_member_id` BIGINT NULL,
    `actor_name` VARCHAR(50) NOT NULL,
    `action` VARCHAR(40) NOT NULL,
    `summary` VARCHAR(255) NOT NULL,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    INDEX `idx_family_activity_created_at` (`created_at`),
    CONSTRAINT `fk_family_activity_member`
        FOREIGN KEY (`actor_member_id`) REFERENCES `family_member` (`id`)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
