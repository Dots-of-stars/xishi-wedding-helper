CREATE TABLE `family_member_v2` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `username` VARCHAR(50) NOT NULL,
    `role` VARCHAR(30) NOT NULL,
    `name` VARCHAR(50) NOT NULL,
    `password` VARCHAR(255) NOT NULL,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_family_member_username` (`username`),
    UNIQUE KEY `uk_family_member_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO `family_member_v2` (`id`, `username`, `role`, `name`, `password`)
SELECT
    `id`,
    CASE `role`
        WHEN 'GROOM' THEN 'groom'
        WHEN 'BRIDE' THEN 'bride'
        WHEN 'SIBLING' THEN 'sibling'
        ELSE CONCAT('user-', `id`)
    END,
    `role`,
    `name`,
    `password`
FROM `family_member`;

DROP TABLE `family_member`;
RENAME TABLE `family_member_v2` TO `family_member`;

INSERT INTO `family_member` (`username`, `role`, `name`, `password`) VALUES
('father', 'FATHER', '爸爸', '$2a$10$Ig3EQ4OYxq3WDrAZNH3Ax./3djTLkbk7JGgAFlP8rwQS0qxiwQxTW'),
('mother', 'MOTHER', '妈妈', '$2a$10$Ig3EQ4OYxq3WDrAZNH3Ax./3djTLkbk7JGgAFlP8rwQS0qxiwQxTW'),
('host', 'HOST', '总管', '$2a$10$Ig3EQ4OYxq3WDrAZNH3Ax./3djTLkbk7JGgAFlP8rwQS0qxiwQxTW');

CREATE INDEX `idx_family_member_role` ON `family_member` (`role`);
