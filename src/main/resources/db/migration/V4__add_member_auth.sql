CREATE TABLE family_member (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    role VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(50) NOT NULL,
    password VARCHAR(255) NOT NULL
);

INSERT INTO family_member (role, name, password) VALUES
('GROOM', '新郎', '888888'),
('BRIDE', '新娘', '888888'),
('SIBLING', '兄弟姐妹', '888888');
