CREATE TABLE `user_feedback` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `member_id` BIGINT NULL,
    `actor_name` VARCHAR(50) NOT NULL,
    `role` VARCHAR(30) NOT NULL,
    `page` VARCHAR(100) NULL,
    `rating` TINYINT NOT NULL,
    `message` VARCHAR(1000) NOT NULL,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    INDEX `idx_user_feedback_created_at` (`created_at`),
    CONSTRAINT `fk_user_feedback_member`
        FOREIGN KEY (`member_id`) REFERENCES `family_member` (`id`)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
