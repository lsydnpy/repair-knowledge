/*
 Navicat Premium Dump SQL

 Source Server         : localhost
 Source Server Type    : MySQL
 Source Server Version : 80025 (8.0.25)
 Source Host           : localhost:3306
 Source Schema         : repair_db

 Target Server Type    : MySQL
 Target Server Version : 80025 (8.0.25)
 File Encoding         : 65001

 Date: 19/06/2026 11:33:42
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for ai_correction
-- ----------------------------
DROP TABLE IF EXISTS `ai_correction`;
CREATE TABLE `ai_correction`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `source_type` tinyint NOT NULL COMMENT '来源: 0检索结果/1AI对话/2作业方案',
  `source_id` bigint NOT NULL COMMENT '来源记录ID',
  `original_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '原始AI输出内容',
  `corrected_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '人工修正后内容',
  `correction_reason` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '修正原因',
  `create_by` bigint NULL DEFAULT NULL COMMENT '修正人ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_source`(`source_type` ASC, `source_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI输出修正表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of ai_correction
-- ----------------------------

-- ----------------------------
-- Table structure for chat_message
-- ----------------------------
DROP TABLE IF EXISTS `chat_message`;
CREATE TABLE `chat_message`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `session_id` bigint NOT NULL COMMENT '会话ID',
  `role` tinyint NOT NULL COMMENT '角色: 0用户/1助手/2系统',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '消息内容',
  `message_type` tinyint NOT NULL DEFAULT 0 COMMENT '类型: 0文本',
  `image_urls` json NULL COMMENT '图片URL列表',
  `token_count` int NULL DEFAULT NULL COMMENT 'Token消耗',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_session_id`(`session_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '对话消息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of chat_message
-- ----------------------------

-- ----------------------------
-- Table structure for chat_session
-- ----------------------------
DROP TABLE IF EXISTS `chat_session`;
CREATE TABLE `chat_session`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `session_no` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '会话编号',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '会话标题',
  `model_id` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '使用的模型ID',
  `message_count` int NOT NULL DEFAULT 0 COMMENT '消息数量',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_session_no`(`session_no` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '对话会话表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of chat_session
-- ----------------------------

-- ----------------------------
-- Table structure for feedback
-- ----------------------------
DROP TABLE IF EXISTS `feedback`;
CREATE TABLE `feedback`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `source_type` tinyint NOT NULL COMMENT '来源类型: 0检索结果/1AI对话/2作业方案',
  `source_id` bigint NOT NULL COMMENT '来源ID',
  `rating` tinyint NOT NULL COMMENT '评分: 1差/2一般/3好',
  `comment` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '评价内容',
  `create_by` bigint NULL DEFAULT NULL COMMENT '评价人ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_source`(`source_type` ASC, `source_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '反馈评价表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of feedback
-- ----------------------------

-- ----------------------------
-- Table structure for knowledge_document
-- ----------------------------
DROP TABLE IF EXISTS `knowledge_document`;
CREATE TABLE `knowledge_document`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文档标题',
  `content` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文档内容',
  `doc_type` tinyint NOT NULL DEFAULT 0 COMMENT '类型: 0手册/1案例/2标准',
  `device_model` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '设备型号',
  `fault_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '故障类型',
  `file_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '原始文件地址',
  `vector_id` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '向量数据库ID',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0草稿/1已发布/2已下架',
  `create_by` bigint NULL DEFAULT NULL COMMENT '创建人ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_device_model`(`device_model` ASC) USING BTREE,
  INDEX `idx_fault_type`(`fault_type` ASC) USING BTREE,
  INDEX `idx_doc_type`(`doc_type` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE,
  FULLTEXT INDEX `ft_content`(`title`, `content`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '知识库文档表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of knowledge_document
-- ----------------------------

-- ----------------------------
-- Table structure for model_config
-- ----------------------------
DROP TABLE IF EXISTS `model_config`;
CREATE TABLE `model_config`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `model_id` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '模型标识',
  `model_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '模型名称',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '类型: chat/embedding',
  `access_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '接入方式: local/cloud',
  `api_endpoint` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'API地址',
  `api_key` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'API密钥',
  `model_identifier` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '调用标识',
  `params` json NULL COMMENT '模型参数(JSON)',
  `is_default` tinyint NOT NULL DEFAULT 0 COMMENT '是否默认: 0否/1是',
  `is_enabled` tinyint NOT NULL DEFAULT 1 COMMENT '是否启用: 0否/1是',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_model_id`(`model_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '模型配置表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of model_config
-- ----------------------------
INSERT INTO `model_config` VALUES (1, 'qwen-72b', 'Qwen-72B云端版', 'chat', 'cloud', 'https://dashscope.aliyuncs.com/compatible-mode/v1', NULL, 'qwen-plus', '{\"topP\": 0.9, \"maxTokens\": 4096, \"temperature\": 0.3}', 1, 1, '2026-06-18 21:57:49', '2026-06-18 21:57:49');
INSERT INTO `model_config` VALUES (2, 'text-embedding-v3', 'Text Embedding V3', 'embedding', 'cloud', 'https://dashscope.aliyuncs.com/compatible-mode/v1', NULL, 'text-embedding-v3', '{}', 1, 1, '2026-06-18 21:57:49', '2026-06-18 21:57:49');
INSERT INTO `model_config` VALUES (3, 'deepseek-chat', 'DeepSeek Chat V3', 'chat', 'cloud', 'https://api.deepseek.com', NULL, 'deepseek-chat', '{"topP": 0.9, "maxTokens": 4096, "temperature": 0.3}', 0, 1, NOW(), NOW());

-- ----------------------------
-- Table structure for repair_case
-- ----------------------------
DROP TABLE IF EXISTS `repair_case`;
CREATE TABLE `repair_case`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '案例标题',
  `device_model` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '设备型号',
  `fault_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '故障类型',
  `fault_desc` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '故障现象描述',
  `cause_analysis` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '原因分析',
  `solution` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '处理措施',
  `experience` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '经验总结',
  `images` json NULL COMMENT '图片URL列表',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0草稿/1待审核/2已通过/3已驳回',
  `reviewer_id` bigint NULL DEFAULT NULL COMMENT '审核人ID',
  `review_comment` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '审核意见',
  `review_time` datetime NULL DEFAULT NULL COMMENT '审核时间',
  `create_by` bigint NULL DEFAULT NULL COMMENT '创建人ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_device_model`(`device_model` ASC) USING BTREE,
  INDEX `idx_fault_type`(`fault_type` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE,
  INDEX `idx_create_by`(`create_by` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '检修案例表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of repair_case
-- ----------------------------

-- ----------------------------
-- Table structure for repair_plan
-- ----------------------------
DROP TABLE IF EXISTS `repair_plan`;
CREATE TABLE `repair_plan`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `plan_no` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '方案编号',
  `device_model` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '设备型号',
  `fault_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '故障类型',
  `fault_desc` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '故障描述',
  `repair_level` tinyint NOT NULL COMMENT '检修等级: 0日常/1大修/2紧急',
  `plan_content` json NOT NULL COMMENT '方案内容(JSON)',
  `total_time` int NULL DEFAULT NULL COMMENT '预计总耗时(分钟)',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0生成中/1待执行/2执行中/3已完成',
  `create_by` bigint NULL DEFAULT NULL COMMENT '创建人ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_plan_no`(`plan_no` ASC) USING BTREE,
  INDEX `idx_create_by`(`create_by` ASC) USING BTREE,
  INDEX `idx_device_model`(`device_model` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '检修方案表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of repair_plan
-- ----------------------------

-- ----------------------------
-- Table structure for repair_record
-- ----------------------------
DROP TABLE IF EXISTS `repair_record`;
CREATE TABLE `repair_record`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `plan_id` bigint NOT NULL COMMENT '关联方案ID',
  `executor_id` bigint NOT NULL COMMENT '执行人ID',
  `start_time` datetime NULL DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime NULL DEFAULT NULL COMMENT '结束时间',
  `step_details` json NULL COMMENT '各步骤执行详情(JSON)',
  `actual_time` int NULL DEFAULT NULL COMMENT '实际耗时(分钟)',
  `remark` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '备注',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0进行中/1已完成/2已中断',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_plan_id`(`plan_id` ASC) USING BTREE,
  INDEX `idx_executor_id`(`executor_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '检修记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of repair_record
-- ----------------------------

-- ----------------------------
-- Table structure for search_history
-- ----------------------------
DROP TABLE IF EXISTS `search_history`;
CREATE TABLE `search_history`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `search_type` tinyint NOT NULL DEFAULT 0 COMMENT '检索类型: 0文本',
  `search_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '检索内容',
  `result_count` int NULL DEFAULT 0 COMMENT '结果数量',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '检索历史表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of search_history
-- ----------------------------

-- ----------------------------
-- Table structure for sys_config
-- ----------------------------
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `config_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '配置键',
  `config_value` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '配置值',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '说明',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_config_key`(`config_key` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统配置表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sys_config
-- ----------------------------
INSERT INTO `sys_config` VALUES (1, 'retrieval_top_k', '5', '检索返回Top-K数量', '2026-06-18 21:57:49', '2026-06-18 21:57:49');
INSERT INTO `sys_config` VALUES (2, 'retrieval_similarity_threshold', '0.6', '相似度阈值', '2026-06-18 21:57:49', '2026-06-18 21:57:49');
INSERT INTO `sys_config` VALUES (3, 'default_chat_model', 'qwen-72b', '默认对话模型ID', '2026-06-18 21:57:49', '2026-06-18 21:57:49');
INSERT INTO `sys_config` VALUES (4, 'default_embedding_model', 'text-embedding-v3', '默认嵌入模型ID', '2026-06-18 21:57:49', '2026-06-18 21:57:49');

-- ----------------------------
-- Table structure for sys_file
-- ----------------------------
DROP TABLE IF EXISTS `sys_file`;
CREATE TABLE `sys_file`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `file_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '原始文件名',
  `file_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '存储路径',
  `file_size` bigint NOT NULL COMMENT '文件大小(字节)',
  `file_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'MIME类型',
  `file_ext` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '文件扩展名',
  `biz_type` tinyint NOT NULL COMMENT '业务类型: 0知识库/1案例/2对话',
  `biz_id` bigint NULL DEFAULT NULL COMMENT '业务ID',
  `create_by` bigint NULL DEFAULT NULL COMMENT '上传人ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_biz`(`biz_type` ASC, `biz_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文件信息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sys_file
-- ----------------------------
INSERT INTO `sys_file` VALUES (1, '外卖logo.jpg', '2026/06/19/573bd15a-c269-49db-881d-24adbb14c654.jpg', 2387454, 'image/jpeg', 'jpg', 0, NULL, 1, '2026-06-19 11:00:08', 0);
INSERT INTO `sys_file` VALUES (2, '外卖logo.jpg', '2026/06/19/08e11e32-0481-4c47-ab64-212c8e5aef52.jpg', 2387454, 'image/jpeg', 'jpg', 0, NULL, 1, '2026-06-19 11:10:56', 0);
INSERT INTO `sys_file` VALUES (3, '外卖logo.jpg', '2026/06/19/e660f0ad-42c6-4b34-868c-09c370477bf1.jpg', 2387454, 'image/jpeg', 'jpg', 0, NULL, 1, '2026-06-19 11:14:37', 0);
INSERT INTO `sys_file` VALUES (4, '外卖logo.jpg', '2026/06/19/35fd04e4-71c5-43d9-8edd-fc570f282522.jpg', 2387454, 'image/jpeg', 'jpg', 0, NULL, 1, '2026-06-19 11:20:15', 0);

-- ----------------------------
-- Table structure for sys_log
-- ----------------------------
DROP TABLE IF EXISTS `sys_log`;
CREATE TABLE `sys_log`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户名快照',
  `action_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '操作类型: LOGIN/CASE_SUBMIT/CASE_REVIEW/PLAN_GENERATE/CHAT/SEARCH',
  `action_desc` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作描述',
  `ip_address` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'IP地址',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '操作日志表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sys_log
-- ----------------------------

-- ----------------------------
-- Table structure for sys_user
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户名',
  `password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '密码(BCrypt)',
  `real_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '真实姓名',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '手机号',
  `role` tinyint NOT NULL COMMENT '角色: 0管理员/1班组长/2检修员',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0禁用/1启用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0正常/1删除',
  `avatar` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '头像URL',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_username`(`username` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sys_user
-- ----------------------------
INSERT INTO `sys_user` VALUES (1, 'admin', '$2a$10$rdgwF7Dk22E3HSwgUZHdiuL.KN4glghaaeSIEihD2Jx1ZYKnOfTz.', '', '', 0, 1, '2026-06-18 21:57:49', '2026-06-19 11:20:15', 0, '/api/file/download/4');

-- ----------------------------
-- Table structure for case_ai_review
-- ----------------------------
DROP TABLE IF EXISTS `case_ai_review`;
CREATE TABLE `case_ai_review`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `case_id` bigint NOT NULL COMMENT '关联案例ID',
  `review_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '审核类型: quality/consistency',
  `field_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '问题字段',
  `issue_desc` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'AI发现的问题描述',
  `suggestion` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'AI建议的修改方向',
  `reference_source` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '知识库参考来源',
  `admin_response` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '管理员回应内容',
  `response_status` tinyint NOT NULL DEFAULT 0 COMMENT '回应状态: 0待回应/1已采纳/2已驳回',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_case_id`(`case_id` ASC) USING BTREE,
  INDEX `idx_review_type`(`review_type` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '案例AI审核明细表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of case_ai_review
-- ----------------------------

ALTER TABLE `repair_case`
  ADD COLUMN `ai_review_status` tinyint NOT NULL DEFAULT 0 COMMENT 'AI审核状态: 0未审核/1审核中/2审核完成/3审核失败' AFTER `create_by`;

-- ----------------------------
-- Table structure for diagnosis_record
-- ----------------------------
DROP TABLE IF EXISTS `diagnosis_record`;
CREATE TABLE `diagnosis_record` (
  `id`                BIGINT PRIMARY KEY AUTO_INCREMENT,
  `device_model`      VARCHAR(100) COMMENT '设备型号(选填)',
  `image_urls`        TEXT NOT NULL COMMENT '图片URL列表(JSON数组)',
  `fault_type`        VARCHAR(100) COMMENT 'AI识别的故障类型',
  `confidence`        DECIMAL(5,2) COMMENT 'AI置信度',
  `diagnosis_result`  TEXT COMMENT 'AI诊断详细结果(JSON)',
  `repair_suggestions` TEXT COMMENT '检修建议(JSON)',
  `status`            TINYINT DEFAULT 0 COMMENT '0诊断中/1完成/2失败',
  `create_by`         BIGINT NOT NULL,
  `create_time`       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY `idx_create_by` (`create_by`),
  KEY `idx_fault_type` (`fault_type`),
  KEY `idx_device_model` (`device_model`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拍照诊断记录';

-- ----------------------------
-- Table structure for device
-- ----------------------------
DROP TABLE IF EXISTS `device`;
CREATE TABLE `device` (
  `id`                BIGINT PRIMARY KEY AUTO_INCREMENT,
  `device_name`       VARCHAR(100) NOT NULL COMMENT '设备名称',
  `device_model`      VARCHAR(100) NOT NULL COMMENT '设备型号',
  `device_type`       VARCHAR(50) COMMENT '设备类别',
  `manufacturer`      VARCHAR(100) COMMENT '制造商',
  `install_date`      DATE COMMENT '安装日期',
  `warranty_years`    INT DEFAULT 1 COMMENT '保修年限',
  `health_score`      DECIMAL(5,2) DEFAULT 100.00 COMMENT '健康评分',
  `risk_level`        TINYINT DEFAULT 0 COMMENT '风险等级:0正常/1关注/2预警/3危险',
  `last_repair_date`  DATE COMMENT '最近维修日期',
  `total_repairs`     INT DEFAULT 0 COMMENT '累计维修次数',
  `status`            TINYINT DEFAULT 1 COMMENT '0停用/1运行中',
  `create_time`       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY `idx_model` (`device_model`),
  KEY `idx_health` (`health_score`),
  KEY `idx_risk` (`risk_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备资产表';

-- ----------------------------
-- Records of device
-- ----------------------------
INSERT INTO `device` (`device_name`, `device_model`, `device_type`, `manufacturer`, `install_date`, `warranty_years`, `health_score`, `risk_level`, `last_repair_date`, `total_repairs`, `status`) VALUES
('螺杆式空压机', 'LG-75A', '压缩机', '某知名空压机厂', '2020-03-15', 5, 45.50, 2, '2026-07-01', 8, 1),
('卧式离心泵', 'ISW-200-315', '泵', '某水泵厂', '2023-08-20', 3, 88.00, 0, NULL, 1, 1),
('三相异步电机', 'Y2-280M-4', '电机', '某电机厂', '2021-01-10', 3, 62.30, 1, '2026-05-12', 4, 1),
('10kV油浸式变压器', 'S11-M-1000/10', '变压器', '某变压器厂', '2019-06-01', 8, 35.00, 3, '2026-06-28', 12, 1),
('DCS控制系统', 'DCS-3000', '控制系统', '某自动化公司', '2024-02-01', 5, 95.00, 0, NULL, 0, 1),
('螺杆式空压机', 'LG-110A', '压缩机', '某知名空压机厂', '2022-11-20', 5, 72.80, 1, '2026-04-15', 3, 1),
('离心引风机', 'Y4-73', '风机', '江苏风机', '2023-06-10', 3, 78.50, 1, '2026-06-10', 2, 1),
('高压开关柜', 'KYN28-12', '配电', '正泰电器', '2018-09-15', 8, 25.00, 3, '2026-07-05', 15, 1);

SET FOREIGN_KEY_CHECKS = 1;
