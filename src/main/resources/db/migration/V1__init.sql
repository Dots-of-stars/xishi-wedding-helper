CREATE TABLE task (
                      id INTEGER PRIMARY KEY AUTOINCREMENT,
                      title VARCHAR(255) NOT NULL,
                      owner_name VARCHAR(50) NOT NULL,
                      status VARCHAR(20) DEFAULT 'TODO',
                      created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);