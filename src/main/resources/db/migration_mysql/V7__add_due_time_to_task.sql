ALTER TABLE `task`
    ADD COLUMN `due_time` DATETIME(6) NULL AFTER `created_at`;

CREATE INDEX `idx_task_owner_due_time` ON `task` (`owner_name`, `due_time`);
