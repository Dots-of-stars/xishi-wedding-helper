ALTER TABLE `family_member`
    ADD COLUMN `is_custom` BOOLEAN NOT NULL DEFAULT FALSE AFTER `phone_verified_at`,
    ADD COLUMN `custom_role_title` VARCHAR(50) NULL AFTER `is_custom`;
