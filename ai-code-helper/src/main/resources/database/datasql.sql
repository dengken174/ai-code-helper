         CREATE TABLE `t_user` (
                          `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户主键ID',
                          `username` varchar(50) NOT NULL COMMENT '登录账号（唯一）',
                          `password` varchar(100) NOT NULL COMMENT '加密密码（BCrypt）',
                          `nickname` varchar(50) DEFAULT '' COMMENT '用户昵称',
                          `email` varchar(100) DEFAULT NULL COMMENT '邮箱（唯一）',
                          `avatar` varchar(255) DEFAULT '' COMMENT '头像URL',
                          `role` tinyint NOT NULL DEFAULT 0 COMMENT '角色：0-普通用户，1-管理员',
                          `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
                          `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
                          `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                          `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                          PRIMARY KEY (`id`),
                          UNIQUE KEY `uk_username` (`username`),
                          UNIQUE KEY `uk_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户信息表';
CREATE TABLE `t_chat_session` (
                                  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '会话主键ID',
                                  `user_id` bigint NOT NULL COMMENT '关联用户ID',
                                  `session_name` varchar(100) DEFAULT '新会话' COMMENT '会话名称',
                                  `is_collected` tinyint NOT NULL DEFAULT 0 COMMENT '是否收藏：0-否，1-是',
                                  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                  PRIMARY KEY (`id`),
                                  KEY `idx_user_id` (`user_id`) COMMENT '用户ID索引，提升查询效率'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天会话表';
CREATE TABLE `t_chat_message` (
                                  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '消息主键ID',
                                  `session_id` bigint NOT NULL COMMENT '关联会话ID',
                                  `user_id` bigint NOT NULL COMMENT '关联用户ID',
                                  `content` text NOT NULL COMMENT '消息原始内容',
                                  `clean_content` text DEFAULT NULL COMMENT '脱敏后内容',
                                  `message_type` tinyint NOT NULL COMMENT '消息类型：0-用户发送，1-AI回复',
                                  `response_time` int DEFAULT 0 COMMENT 'AI响应耗时（ms）',
                                  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                  PRIMARY KEY (`id`),
                                  KEY `idx_session_id` (`session_id`) COMMENT '会话ID索引',
                                  KEY `idx_user_time` (`user_id`,`create_time`) COMMENT '用户+时间索引，便于日志收集'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天消息表';

CREATE TABLE `t_daily_stats` (
    `id`               bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `stat_date`        date NOT NULL COMMENT '统计日期',
    `total_sessions`   bigint NOT NULL DEFAULT 0 COMMENT '参与对话的会话数(distinct)',
    `total_messages`   bigint NOT NULL DEFAULT 0 COMMENT '消息总数',
    `user_messages`    bigint NOT NULL DEFAULT 0 COMMENT '用户消息数',
    `ai_messages`      bigint NOT NULL DEFAULT 0 COMMENT 'AI回复数',
    `api_calls`        bigint NOT NULL DEFAULT 0 COMMENT 'AI API调用数',
    `active_users`     int NOT NULL DEFAULT 0 COMMENT '活跃用户数(distinct)',
    `new_users`        int NOT NULL DEFAULT 0 COMMENT '当日注册用户数',
    `new_sessions`     int NOT NULL DEFAULT 0 COMMENT '当日新建会话数',
    `avg_response_ms`  decimal(10,2) DEFAULT 0.00 COMMENT '平均响应时间(ms)',
    `max_response_ms`  int DEFAULT 0 COMMENT '最大响应时间(ms)',
    `p95_response_ms`  int DEFAULT 0 COMMENT 'P95响应时间(ms)',
    `error_count`      int NOT NULL DEFAULT 0 COMMENT '当日错误/异常数',
    `error_rate`       decimal(5,2) DEFAULT 0.00 COMMENT '异常率(%)',
    `create_time`      datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_stat_date` (`stat_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日统计数据表';

CREATE TABLE `t_skill_config` (
    `id`               bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id`          bigint NOT NULL COMMENT '归属用户ID',
    `name`             varchar(64) NOT NULL COMMENT 'Skill名称',
    `description`      varchar(256) DEFAULT '' COMMENT '简短描述',
    `icon`             varchar(32) DEFAULT 'Sparkles' COMMENT 'lucide图标名',
    `system_prompt`    text NOT NULL COMMENT '角色定义+行为指令',
    `enabled_tools`    varchar(512) DEFAULT '[]' COMMENT '启用的工具JSON数组',
    `temperature`      double DEFAULT 0.7 COMMENT 'LLM温度 0.0-2.0',
    `max_tokens`       int DEFAULT 2048 COMMENT '最大输出token',
    `max_react_loops`  int DEFAULT 5 COMMENT 'ReAct循环深度上限',
    `rag_max_results`  int DEFAULT 5 COMMENT 'RAG召回数量',
    `rag_min_score`    double DEFAULT 0.5 COMMENT 'RAG相似度阈值',
    `is_enabled`       tinyint NOT NULL DEFAULT 1 COMMENT '0-禁用 1-启用',
    `create_time`      datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户自定义Skill配置表';