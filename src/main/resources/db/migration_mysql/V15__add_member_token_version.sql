ALTER TABLE `family_member`
    ADD COLUMN `token_version` BIGINT NOT NULL DEFAULT 0 AFTER `custom_role_title`;
