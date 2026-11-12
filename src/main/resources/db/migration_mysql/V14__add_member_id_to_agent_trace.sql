ALTER TABLE `agent_trace`
    ADD COLUMN `member_id` BIGINT NULL AFTER `id`;

CREATE INDEX `idx_agent_trace_member_created`
    ON `agent_trace` (`member_id`, `created_at`);

ALTER TABLE `agent_trace`
    ADD CONSTRAINT `fk_agent_trace_member`
        FOREIGN KEY (`member_id`) REFERENCES `family_member` (`id`)
        ON DELETE SET NULL;
