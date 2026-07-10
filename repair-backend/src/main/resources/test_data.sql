-- 禁用外键检查
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 1. 系统用户表 (sys_user)
-- 密码均为 123456 的 BCrypt 加密值
-- ----------------------------
INSERT INTO `sys_user` (`id`, `username`, `password`, `real_name`, `phone`, `role`, `status`) VALUES
(1, 'admin', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '系统管理员', '13800000000', 0, 1),
(2, 'leader_zhang', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '张班长', '13911112222', 1, 1),
(3, 'worker_li', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '李检修员', '13733334444', 2, 1);

-- ----------------------------
-- 2. 系统配置表 (sys_config)
-- ----------------------------
INSERT INTO `sys_config` (`config_key`, `config_value`, `description`) VALUES
('site_name', '设备检修知识系统', '系统全局名称'),
('retrieval_top_k', '5', 'RAG 默认检索数量');

-- ----------------------------
-- 3. 检修方案表 (repair_plan)
-- ----------------------------
INSERT INTO `repair_plan` (`id`, `plan_no`, `device_model`, `fault_type`, `fault_desc`, `repair_level`, `plan_content`, `total_time`, `status`, `create_by`) VALUES
(1, 'P202607030001', '摩托车通用', '发动机异响', '运行时轴承部位有异响，温度偏高', 1, '{"steps": [{"step": 1, "desc": "断电并挂牌"}, {"step": 2, "desc": "拆卸发动机外壳"}, {"step": 3, "desc": "检查轴承磨损程度并更换"}]}', 120, 1, 2),
(2, 'P202607030002', '水泵A型', '压力不足', '输出压力达不到额定值', 0, '{"steps": [{"step": 1, "desc": "检查进水管路是否漏气"}, {"step": 2, "desc": "清理过滤网"}]}', 30, 3, 2);

-- ----------------------------
-- 4. 检修记录表 (repair_record)
-- ----------------------------
INSERT INTO `repair_record` (`id`, `plan_id`, `executor_id`, `start_time`, `end_time`, `step_details`, `actual_time`, `remark`, `status`) VALUES
(1, 2, 3, '2026-07-03 09:00:00', '2026-07-03 09:25:00', '{"1": "进水管路正常", "2": "清理出少量杂物"}', 25, '处理完毕，压力恢复正常', 1);

-- ----------------------------
-- 5. 检修案例表 (repair_case)
-- ----------------------------
INSERT INTO `repair_case` (`id`, `title`, `device_model`, `fault_type`, `fault_desc`, `cause_analysis`, `solution`, `experience`, `status`, `create_by`) VALUES
(1, '摩托车发动机轴承烧结故障案例', '摩托车通用', '发动机异响', '轴承处温度过高伴随金属摩擦声', '润滑油长期未更换导致干磨烧结', '更换匹配的轴承，并清理油道、更换新机油', '严格遵守保养周期，定期检查油位', 2, 3),
(2, '水泵叶轮卡死处理', '水泵A型', '设备停机', '通电后电机嗡嗡响但不转', '异物随水流进入泵体卡住叶轮', '拆开泵盖取出异物', '进水口需加装更细的防护网', 1, 3);

-- ----------------------------
-- 6. 聊天会话与消息表 (chat_session & chat_message)
-- ----------------------------
INSERT INTO `chat_session` (`id`, `session_no`, `user_id`, `title`, `message_count`) VALUES
(1, 'S202607030001', 3, '询问机油更换', 2);

INSERT INTO `chat_message` (`session_id`, `role`, `content`, `token_count`) VALUES
(1, 0, '摩托车发动机的机油该怎么换？', 10),
(1, 1, '根据检修手册，请按以下步骤操作：1. 预热发动机。 2. 拧开底部放油螺栓。 3. 彻底排空废油。 4. 加入规定量的新机油。', 45);

-- ----------------------------
-- 7. 检索历史表 (search_history)
-- ----------------------------
INSERT INTO `search_history` (`id`, `user_id`, `search_type`, `search_content`, `result_count`) VALUES
(1, 3, 0, '发动机异响', 1),
(2, 3, 0, '机油更换', 0);

-- ----------------------------
-- 8. AI 修正记录 (ai_correction)
-- ----------------------------
INSERT INTO `ai_correction` (`id`, `source_type`, `source_id`, `original_content`, `corrected_content`, `correction_reason`, `create_by`) VALUES
(1, 1, 1, '机油随便加满即可。', '请严格按照油尺的上下限刻度加入规定量的机油，切勿加满。', '原AI回答存在严重误导，机油过多会导致曲轴箱压力过大', 2);

-- 开启外键检查
SET FOREIGN_KEY_CHECKS = 1;
