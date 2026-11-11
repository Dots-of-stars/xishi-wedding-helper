ALTER TABLE `family_member`
    ADD COLUMN `phone` VARCHAR(20) NULL AFTER `password`,
    ADD COLUMN `phone_verified_at` DATETIME(6) NULL AFTER `phone`;

CREATE UNIQUE INDEX `uk_family_member_phone` ON `family_member` (`phone`);

CREATE TABLE `sms_verification_code` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `phone` VARCHAR(20) NOT NULL,
    `purpose` VARCHAR(20) NOT NULL,
    `code_hash` VARCHAR(100) NOT NULL,
    `expires_at` DATETIME(6) NOT NULL,
    `attempts` INT NOT NULL DEFAULT 0,
    `consumed` BOOLEAN NOT NULL DEFAULT FALSE,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX `idx_sms_code_lookup`
    ON `sms_verification_code` (`phone`, `purpose`, `created_at`);
