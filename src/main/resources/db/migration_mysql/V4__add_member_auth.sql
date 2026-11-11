CREATE TABLE `family_member` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `role` VARCHAR(30) NOT NULL,
    `name` VARCHAR(50) NOT NULL,
    `password` VARCHAR(255) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_family_member_role_legacy` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO `family_member` (`role`, `name`, `password`) VALUES
('GROOM', '新郎', '888888'),
('BRIDE', '新娘', '888888'),
('SIBLING', '兄弟姐妹', '888888');
