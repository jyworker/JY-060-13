-- 为record表添加replay_url字段，用于存储录像回放的OSS地址
-- 执行时间: 2026-06-07
-- 说明: 增量迁移，不影响现有数据

ALTER TABLE `record`
ADD COLUMN `replay_url` VARCHAR(512) DEFAULT NULL COMMENT '录像回放OSS地址'
AFTER `game_time`;

-- 添加索引，提升按replay_url查询的性能
CREATE INDEX `idx_record_replay_url` ON `record`(`replay_url`(100));
