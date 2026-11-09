-- 智能体调用可观测性记录表
CREATE TABLE agent_trace (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_role VARCHAR(50),
    user_message TEXT,
    ai_response TEXT,
    latency_ms INTEGER,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);
