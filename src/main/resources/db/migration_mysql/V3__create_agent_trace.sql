CREATE TABLE `agent_trace` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_role` VARCHAR(50),
    `user_message` TEXT,
    `ai_response` TEXT,
    `latency_ms` BIGINT,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX `idx_agent_trace_role` ON `agent_trace` (`user_role`);
