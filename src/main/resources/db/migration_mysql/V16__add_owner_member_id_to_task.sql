ALTER TABLE `task`
    ADD COLUMN `owner_member_id` BIGINT NULL AFTER `owner_name`;

UPDATE `task` t
JOIN `family_member` m ON m.`name` = t.`owner_name`
SET t.`owner_member_id` = m.`id`
WHERE t.`owner_member_id` IS NULL;

CREATE INDEX `idx_task_owner_member_status`
    ON `task` (`owner_member_id`, `status`);

CREATE INDEX `idx_task_owner_member_due_time`
    ON `task` (`owner_member_id`, `due_time`);

ALTER TABLE `task`
    ADD CONSTRAINT `fk_task_owner_member`
        FOREIGN KEY (`owner_member_id`) REFERENCES `family_member` (`id`)
        ON DELETE SET NULL;
