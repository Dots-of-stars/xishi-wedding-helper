CREATE TABLE `game` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(100) NOT NULL,
    `tags` VARCHAR(200),
    `min_people` INT,
    `max_people` INT,
    `duration_min` INT,
    `props` VARCHAR(500),
    `rules` TEXT,
    `is_safe` BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO `game` (`name`, `tags`, `min_people`, `max_people`, `duration_min`, `props`, `rules`, `is_safe`) VALUES
('猜歌名', '接亲,破冰,适老', 2, 20, 15, '手机或音箱、歌单', '播放歌曲前奏或旋律片段，参与者举手抢答歌名，答对积一分，规定时间内积分高者获胜。可选红歌、老歌方便长辈参与。', TRUE),
('夹气球', '破冰,适老,儿童', 2, 30, 10, '气球若干、打气筒', '两人一组用身体（不得用手）夹住气球，从起点运到终点，中途掉落需回起点重来，先完成的组获胜。动作幅度适中，避免推搡。', TRUE),
('文明版找婚鞋', '接亲,青年', 4, 15, 20, '婚鞋、藏鞋提示卡', '伴郎团在指定房间内寻找被藏起的婚鞋，伴娘团可给口头提示。禁止翻箱倒柜、损坏物品，超时可用答题或发红包兑换提示。', TRUE),
('你画我猜', '破冰,儿童,青年', 4, 20, 15, '白板或纸、笔、题卡', '一人按题卡作画（不能写字、不能出声），其余人猜答案，猜对换题。用婚礼相关词汇（如婚纱、花轿）增加趣味，限时内猜对多者获胜。', TRUE),
('投壶', '适老,儿童,传统', 2, 20, 15, '投壶筒、箭矢若干', '参与者站在规定线后把箭矢投入壶中，每人固定次数，投入多者获胜。可设不同距离难度，老少皆宜，注意场地安全。', TRUE);
