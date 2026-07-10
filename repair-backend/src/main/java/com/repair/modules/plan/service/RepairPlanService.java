package com.repair.modules.plan.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.ai.PromptTemplates;
import com.repair.ai.RagService;
import com.repair.common.BusinessException;
import com.repair.common.PageResult;
import com.repair.common.RoleEnum;
import com.repair.modules.plan.dto.PlanStatisticsVO;
import com.repair.modules.plan.dto.RepairPlanDetailVO;
import com.repair.modules.plan.dto.RepairPlanVO;
import com.repair.modules.plan.dto.RepairRecordVO;
import com.repair.modules.plan.entity.RepairPlan;
import com.repair.modules.plan.entity.RepairRecord;
import com.repair.modules.plan.mapper.RepairPlanMapper;
import com.repair.modules.plan.mapper.RepairRecordMapper;
import com.repair.modules.user.entity.SysUser;
import com.repair.modules.user.mapper.SysUserMapper;
import com.repair.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.client.ChatClient;

import java.util.*;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/**
 * 检修方案服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RepairPlanService {

    private final RepairPlanMapper repairPlanMapper;
    private final RepairRecordMapper repairRecordMapper;
    private final SysUserMapper sysUserMapper;
    private final RagService ragService;
    @Qualifier("aiTaskExecutor")
    private final Executor aiTaskExecutor;
    private final ChatClient.Builder chatClientBuilder;

    /** SSE 流式生成方案 */
    public SseEmitter generatePlan(String deviceModel, String faultDesc, Integer repairLevel) {
        SseEmitter emitter = new SseEmitter(180_000L);

        aiTaskExecutor.execute(() -> {
            try {
                emitter.send(SseEmitter.event().name("progress")
                        .data("{\"type\":\"progress\",\"stage\":\"检索相关知识...\"}"));

                String context = ragService.retrieveContext(faultDesc, 5);

                emitter.send(SseEmitter.event().name("progress")
                        .data("{\"type\":\"progress\",\"stage\":\"知识检索完成，找到相关案例\"}"));

                emitter.send(SseEmitter.event().name("progress")
                        .data("{\"type\":\"progress\",\"stage\":\"正在生成检修方案...\"}"));

                // 使用 AI 生成方案，失败时回退到 mock
                String planJson = generatePlanWithAi(deviceModel, faultDesc, repairLevel, context);

                // 保存方案
                RepairPlan plan = new RepairPlan();
                plan.setPlanNo("P" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));
                plan.setDeviceModel(deviceModel);
                plan.setFaultDesc(faultDesc);
                plan.setRepairLevel(repairLevel);
                plan.setPlanContent(planJson);
                plan.setTotalTime(45);
                plan.setStatus(1);
                plan.setCreateBy(SecurityUtils.getCurrentUserId());
                repairPlanMapper.insert(plan);

                emitter.send(SseEmitter.event().name("end")
                        .data("{\"type\":\"end\",\"plan\":" + planJson
                                + ",\"planId\":" + plan.getId()
                                + ",\"planNo\":\"" + plan.getPlanNo() + "\"}"));
                emitter.complete();

            } catch (Exception e) {
                log.error("方案生成异常", e);
                try {
                    emitter.send(SseEmitter.event().name("error")
                            .data("{\"type\":\"error\",\"message\":\"方案生成失败\"}"));
                } catch (IOException ignored) {}
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    /** 方案列表 */
    public PageResult<RepairPlanVO> listPlans(long page, long size, Integer status,
                                             String deviceModel, Integer repairLevel) {
        LambdaQueryWrapper<RepairPlan> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(RepairPlan::getStatus, status);
        if (deviceModel != null) wrapper.eq(RepairPlan::getDeviceModel, deviceModel);
        if (repairLevel != null) wrapper.eq(RepairPlan::getRepairLevel, repairLevel);
        wrapper.orderByDesc(RepairPlan::getCreateTime);

        Page<RepairPlan> pg = repairPlanMapper.selectPage(new Page<>(page, size), wrapper);
        // 批量查用户名
        Set<Long> userIds = pg.getRecords().stream().map(RepairPlan::getCreateBy).collect(Collectors.toSet());
        Map<Long, String> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> users = sysUserMapper.selectBatchIds(userIds);
            for (SysUser u : users) userMap.put(u.getId(), u.getRealName());
        }
        List<RepairPlanVO> vos = pg.getRecords().stream().map(p -> {
            RepairPlanVO vo = new RepairPlanVO();
            vo.setId(p.getId());
            vo.setPlanNo(p.getPlanNo());
            vo.setDeviceModel(p.getDeviceModel());
            vo.setFaultType(p.getFaultType());
            vo.setRepairLevel(p.getRepairLevel());
            vo.setRepairLevelName(getLevelName(p.getRepairLevel()));
            vo.setTotalEstimatedTime(p.getTotalTime());
            vo.setStatus(p.getStatus());
            vo.setStatusName(getStatusName(p.getStatus()));
            vo.setCreateBy(p.getCreateBy());
            vo.setCreateByName(userMap.get(p.getCreateBy()));
            vo.setCreateTime(p.getCreateTime() != null ? p.getCreateTime().toString() : null);
            return vo;
        }).collect(Collectors.toList());
        return PageResult.of(vos, pg.getTotal(), page, size);
    }

    /** 方案详情 */
    public RepairPlanDetailVO getPlanDetail(Long id) {
        RepairPlan plan = repairPlanMapper.selectById(id);
        if (plan == null) throw new BusinessException(404, "方案不存在");

        RepairPlanDetailVO vo = new RepairPlanDetailVO();
        vo.setId(plan.getId());
        vo.setPlanNo(plan.getPlanNo());
        vo.setDeviceModel(plan.getDeviceModel());
        vo.setFaultType(plan.getFaultType());
        vo.setFaultDesc(plan.getFaultDesc());
        vo.setRepairLevel(plan.getRepairLevel());
        vo.setRepairLevelName(getLevelName(plan.getRepairLevel()));
        vo.setTotalEstimatedTime(plan.getTotalTime());
        vo.setPlanContent(plan.getPlanContent());
        vo.setStatus(plan.getStatus());
        vo.setStatusName(getStatusName(plan.getStatus()));
        vo.setCreateBy(plan.getCreateBy());
        if (plan.getCreateBy() != null) {
            SysUser user = sysUserMapper.selectById(plan.getCreateBy());
            vo.setCreateByName(user != null ? user.getRealName() : null);
        }
        vo.setCreateTime(plan.getCreateTime() != null ? plan.getCreateTime().toString() : null);
        return vo;
    }

    /**
     * 更新步骤状态
     * @param planId 方案ID
     * @param stepNo 步骤序号（当前暂未持久化到表，但保留参数以供后续扩展）
     * @param status 状态文本：executing/in_progress/completed/done/paused/interrupted
     * @param remark 备注
     */
    @Transactional
    public void updateStepStatus(Long planId, Integer stepNo, String status, String remark) {
        RepairPlan plan = repairPlanMapper.selectById(planId);
        if (plan == null) throw new BusinessException(404, "方案不存在");

        // 使用传入参数映射状态
        Integer newStatus = switch (status != null ? status.toLowerCase() : "") {
            case "executing", "in_progress" -> 2;
            case "completed", "done" -> 3;
            case "paused", "interrupted" -> 4;
            default -> throw new BusinessException(400, "未知状态: " + status);
        };
        plan.setStatus(newStatus);

        // 如果有备注，记录日志
        if (StringUtils.hasText(remark)) {
            log.info("更新方案 {} 步骤 {} 状态为 {}，备注: {}", planId, stepNo, status, remark);
        }

        int rows = repairPlanMapper.updateById(plan);
        if (rows == 0) throw new BusinessException("更新状态失败");
    }

    /** 完成方案 */
    @Transactional
    @CacheEvict(value = "dashboard", key = "'stats'")
    public void completePlan(Long planId, Integer actualTime, String remark) {
        RepairPlan plan = repairPlanMapper.selectById(planId);
        if (plan == null) throw new BusinessException(404, "方案不存在");

        plan.setStatus(3); // 已完成
        repairPlanMapper.updateById(plan);

        // 创建检修记录
        RepairRecord record = new RepairRecord();
        record.setPlanId(planId);
        record.setExecutorId(SecurityUtils.getCurrentUserId());
        record.setStartTime(LocalDateTime.now().minusMinutes(actualTime != null ? actualTime : 30));
        record.setEndTime(LocalDateTime.now());
        record.setActualTime(actualTime);
        record.setRemark(remark);
        record.setStatus(1);
        repairRecordMapper.insert(record);
    }

    /** 检修记录列表 */
    public PageResult<RepairRecordVO> listRecords(long page, long size, Long executorId,
                                                 String deviceModel, String startDate, String endDate) {
        LambdaQueryWrapper<RepairRecord> wrapper = new LambdaQueryWrapper<>();
        if (executorId != null) wrapper.eq(RepairRecord::getExecutorId, executorId);
        wrapper.orderByDesc(RepairRecord::getCreateTime);

        Page<RepairRecord> pg = repairRecordMapper.selectPage(new Page<>(page, size), wrapper);
        // 批量查方案和用户
        Set<Long> planIds = pg.getRecords().stream().map(RepairRecord::getPlanId).collect(Collectors.toSet());
        Set<Long> executorIds = pg.getRecords().stream().map(RepairRecord::getExecutorId).collect(Collectors.toSet());

        Map<Long, RepairPlan> planMap = new HashMap<>();
        if (!planIds.isEmpty()) {
            List<RepairPlan> plans = repairPlanMapper.selectBatchIds(planIds);
            for (RepairPlan p : plans) planMap.put(p.getId(), p);
        }
        Map<Long, String> userMap = new HashMap<>();
        if (!executorIds.isEmpty()) {
            List<SysUser> users = sysUserMapper.selectBatchIds(executorIds);
            for (SysUser u : users) userMap.put(u.getId(), u.getRealName());
        }

        List<RepairRecordVO> vos = pg.getRecords().stream().map(r -> {
            RepairRecordVO vo = new RepairRecordVO();
            vo.setId(r.getId());
            vo.setPlanId(r.getPlanId());
            RepairPlan plan = planMap.get(r.getPlanId());
            if (plan != null) {
                vo.setPlanNo(plan.getPlanNo());
                vo.setDeviceModel(plan.getDeviceModel());
                vo.setFaultType(plan.getFaultType());
                vo.setEstimatedTime(plan.getTotalTime());
            }
            vo.setExecutorId(r.getExecutorId());
            vo.setExecutorName(userMap.get(r.getExecutorId()));
            vo.setStartTime(r.getStartTime() != null ? r.getStartTime().toString() : null);
            vo.setEndTime(r.getEndTime() != null ? r.getEndTime().toString() : null);
            vo.setActualTime(r.getActualTime());
            vo.setStatus(r.getStatus());
            vo.setStatusName(getRecordStatusName(r.getStatus()));
            vo.setRemark(r.getRemark());
            vo.setCreateTime(r.getCreateTime() != null ? r.getCreateTime().toString() : null);
            return vo;
        }).collect(Collectors.toList());
        return PageResult.of(vos, pg.getTotal(), page, size);
    }

    /** 检修统计 */
    public PlanStatisticsVO getStatistics(String startDate, String endDate) {
        LambdaQueryWrapper<RepairPlan> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RepairPlan::getStatus, 3); // 只统计已完成的
        Page<RepairPlan> totalPage = repairPlanMapper.selectPage(new Page<>(1, 1),
                new LambdaQueryWrapper<RepairPlan>());
        Long totalPlans = totalPage.getTotal();

        Page<RepairPlan> completedPage = repairPlanMapper.selectPage(new Page<>(1, 1),
                new LambdaQueryWrapper<RepairPlan>().eq(RepairPlan::getStatus, 3));
        Long completedPlans = completedPage.getTotal();

        Page<RepairPlan> inProgressPage = repairPlanMapper.selectPage(new Page<>(1, 1),
                new LambdaQueryWrapper<RepairPlan>().eq(RepairPlan::getStatus, 2));
        Long inProgressPlans = inProgressPage.getTotal();

        PlanStatisticsVO vo = new PlanStatisticsVO();
        vo.setTotalPlans(totalPlans);
        vo.setCompletedPlans(completedPlans);
        vo.setInProgressPlans(inProgressPlans);
        vo.setCompletionRate(totalPlans > 0 ? (completedPlans.doubleValue() / totalPlans) * 100 : 0.0);
        vo.setAvgActualTime(0.0);
        vo.setTopFaultTypes(new ArrayList<>());
        return vo;
    }

    private String getLevelName(Integer level) {
        if (level == null) return null;
        return level == 2 ? "紧急" : level == 1 ? "大修" : "日常";
    }

    private String getStatusName(Integer status) {
        if (status == null) return null;
        return status == 0 ? "生成中" : status == 1 ? "待执行" : status == 2 ? "执行中" : "已完成";
    }

    private String getRecordStatusName(Integer status) {
        if (status == null) return null;
        return status == 0 ? "进行中" : status == 1 ? "已完成" : "已中断";
    }

    // ==================== 流程 CRUD ====================

    /** 解析检修等级（兼容前端字符串值） */
    public int parseRepairLevel(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).intValue();
        return switch (val.toString()) {
            case "emergency" -> 2;
            case "overhaul" -> 1;
            default -> 0;
        };
    }

    private int parseIntSafe(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).intValue();
        try { return Integer.parseInt(val.toString()); } catch (NumberFormatException e) { return 0; }
    }

    private String getString(Map<String, Object> body, String... keys) {
        for (String key : keys) {
            Object val = body.get(key);
            if (val != null) return val.toString();
        }
        return null;
    }

    /** 创建流程（手动） */
    @Transactional
    @CacheEvict(value = "dashboard", key = "'stats'")
    public RepairPlan createProcess(Map<String, Object> body) {
        RepairPlan plan = new RepairPlan();
        plan.setPlanNo("P" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));
        plan.setDeviceModel((String) body.getOrDefault("deviceModel", body.get("deviceType")));
        plan.setFaultType((String) body.getOrDefault("deviceType", ""));
        plan.setFaultDesc((String) body.getOrDefault("faultDesc", ""));
        plan.setRepairLevel(parseRepairLevel(body.get("repairLevel")));
        plan.setPlanContent(getString(body, "planContent", "description"));
        // JSON 列必须是非空合法 JSON
        if (plan.getPlanContent() == null || plan.getPlanContent().isBlank() || !plan.getPlanContent().trim().startsWith("{")) {
            plan.setPlanContent("{}");
        }
        plan.setTotalTime(parseIntSafe(body.get("totalTime") != null ? body.get("totalTime") : body.get("estimatedTime")));
        plan.setStatus(1); // 待执行
        plan.setCreateBy(SecurityUtils.getCurrentUserId());
        repairPlanMapper.insert(plan);
        return plan;
    }

    /** 更新流程 */
    @Transactional
    @CacheEvict(value = "dashboard", key = "'stats'")
    public void updateProcess(Long id, Map<String, Object> body) {
        RepairPlan plan = repairPlanMapper.selectById(id);
        if (plan == null) throw new BusinessException(404, "流程不存在");
        if (body.containsKey("deviceModel")) plan.setDeviceModel((String) body.get("deviceModel"));
        if (body.containsKey("deviceType")) plan.setFaultType((String) body.get("deviceType"));
        if (body.containsKey("faultDesc")) plan.setFaultDesc((String) body.get("faultDesc"));
        if (body.containsKey("repairLevel")) plan.setRepairLevel(parseRepairLevel(body.get("repairLevel")));
        if (body.containsKey("planContent")) plan.setPlanContent(body.get("planContent").toString());
        if (body.containsKey("totalTime")) plan.setTotalTime(parseIntSafe(body.get("totalTime")));
        if (body.containsKey("status")) plan.setStatus(parseIntSafe(body.get("status")));
        repairPlanMapper.updateById(plan);
    }

    /** 删除流程 */
    @Transactional
    @CacheEvict(value = "dashboard", key = "'stats'")
    public void deleteProcess(Long id) {
        RepairPlan plan = repairPlanMapper.selectById(id);
        if (plan == null) throw new BusinessException(404, "流程不存在");
        repairPlanMapper.deleteById(id);
    }

    // ==================== 检修记录 ====================

    /** 创建检修记录 */
    @Transactional
    public Map<String, Object> createRecord(Map<String, Object> body) {
        Long planId = body.get("processId") != null ? ((Number) body.get("processId")).longValue() : null;
        RepairRecord record = new RepairRecord();
        record.setPlanId(planId);
        record.setExecutorId(SecurityUtils.getCurrentUserId());
        record.setStartTime(LocalDateTime.now());
        record.setStepDetails(body.get("steps") != null ? body.get("steps").toString() : null);
        record.setStatus(0); // 进行中
        repairRecordMapper.insert(record);

        Map<String, Object> result = new HashMap<>();
        result.put("recordId", record.getId());
        result.put("status", 0);
        result.put("currentStep", 0);
        result.put("totalSteps", body.getOrDefault("totalSteps", 0));
        result.put("startTime", record.getStartTime().toString());
        return result;
    }

    /** 确认步骤 */
    @Transactional
    public Map<String, Object> confirmStep(Long recordId, Map<String, Object> body) {
        RepairRecord record = repairRecordMapper.selectById(recordId);
        if (record == null) throw new BusinessException(404, "记录不存在");

        int stepOrder = body.get("stepOrder") != null ? ((Number) body.get("stepOrder")).intValue() : 0;
        int totalSteps = body.get("totalSteps") != null ? ((Number) body.get("totalSteps")).intValue() : 0;
        boolean isLast = body.get("isLast") != null && (Boolean) body.get("isLast");

        if (isLast) {
            record.setStatus(1); // 已完成
            record.setEndTime(LocalDateTime.now());
        }
        record.setStepDetails(body.get("stepDetails") != null ? body.get("stepDetails").toString() : record.getStepDetails());
        repairRecordMapper.updateById(record);

        Map<String, Object> result = new HashMap<>();
        result.put("recordId", recordId);
        result.put("currentStep", stepOrder);
        result.put("isCompleted", isLast);
        result.put("progress", isLast ? "100%" : (totalSteps > 0 ? Math.round((double) stepOrder / totalSteps * 100) + "%" : "0%"));
        return result;
    }

    /** 中止记录 */
    @Transactional
    public void abortRecord(Long recordId, Map<String, Object> body) {
        RepairRecord record = repairRecordMapper.selectById(recordId);
        if (record == null) throw new BusinessException(404, "记录不存在");
        record.setStatus(2); // 已中止
        record.setEndTime(LocalDateTime.now());
        if (body != null && body.containsKey("remark")) {
            record.setRemark((String) body.get("remark"));
        }
        repairRecordMapper.updateById(record);
    }

    /** 我的检修记录 */
    public PageResult<Map<String, Object>> getMyRecords(long page, long size, Integer status) {
        Long userId = SecurityUtils.getCurrentUserId();
        LambdaQueryWrapper<RepairRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RepairRecord::getExecutorId, userId);
        if (status != null) wrapper.eq(RepairRecord::getStatus, status);
        wrapper.orderByDesc(RepairRecord::getCreateTime);

        Page<RepairRecord> pg = repairRecordMapper.selectPage(new Page<>(page, size), wrapper);

        Set<Long> planIds = pg.getRecords().stream().map(RepairRecord::getPlanId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, RepairPlan> planMap = new HashMap<>();
        if (!planIds.isEmpty()) {
            List<RepairPlan> plans = repairPlanMapper.selectBatchIds(planIds);
            for (RepairPlan p : plans) planMap.put(p.getId(), p);
        }

        List<Map<String, Object>> vos = pg.getRecords().stream().map(r -> {
            Map<String, Object> vo = new HashMap<>();
            vo.put("id", r.getId());
            vo.put("processId", r.getPlanId());
            RepairPlan plan = planMap.get(r.getPlanId());
            if (plan != null) {
                vo.put("processName", plan.getPlanNo());
                vo.put("deviceModel", plan.getDeviceModel());
            }
            vo.put("currentStep", 0);
            vo.put("totalSteps", 0);
            vo.put("status", r.getStatus());
            vo.put("startTime", r.getStartTime() != null ? r.getStartTime().toString() : null);
            vo.put("endTime", r.getEndTime() != null ? r.getEndTime().toString() : null);
            vo.put("remark", r.getRemark());
            return vo;
        }).collect(Collectors.toList());

        return PageResult.of(vos, pg.getTotal(), page, size);
    }

    /** 记录详情 */
    public Map<String, Object> getRecordDetail(Long id) {
        RepairRecord record = repairRecordMapper.selectById(id);
        if (record == null) throw new BusinessException(404, "记录不存在");

        RepairPlan plan = record.getPlanId() != null ? repairPlanMapper.selectById(record.getPlanId()) : null;

        Map<String, Object> vo = new HashMap<>();
        vo.put("id", record.getId());
        vo.put("processName", plan != null ? plan.getPlanNo() : "");
        vo.put("deviceModel", plan != null ? plan.getDeviceModel() : "");
        vo.put("currentStep", 0);
        vo.put("totalSteps", 0);
        vo.put("status", record.getStatus());
        vo.put("statusDesc", getRecordStatusName(record.getStatus()));
        vo.put("startTime", record.getStartTime() != null ? record.getStartTime().toString() : null);
        vo.put("endTime", record.getEndTime() != null ? record.getEndTime().toString() : null);
        vo.put("confirmedSteps", new ArrayList<>());
        vo.put("remark", record.getRemark());
        return vo;
    }

    private String buildMockPlan(String deviceModel, String faultDesc, Integer repairLevel) {
        String levelName = repairLevel == 2 ? "紧急" : repairLevel == 1 ? "大修" : "日常";
        return """
        {
          "deviceModel": "%s",
          "faultType": "待确认",
          "faultDesc": "%s",
          "repairLevel": %d,
          "repairLevelName": "%s",
          "totalEstimatedTime": 45,
          "steps": [
            {
              "stepNo": 1,
              "title": "安全准备",
              "content": "切断设备电源，悬挂警示牌，使用验电器确认无电压",
              "tools": ["警示牌", "绝缘手套", "验电器"],
              "estimatedTime": 5,
              "safetyWarning": "必须确认断电后方可操作",
              "isKeyStep": true,
              "complianceRules": [{"ruleId": 1, "ruleName": "断电前置规则", "description": "断电操作必须位于所有拆卸步骤之前"}]
            },
            {
              "stepNo": 2,
              "title": "外观检查",
              "content": "检查设备外观，确认故障部位无明显变形或外部损坏",
              "tools": ["手电筒", "检测镜"],
              "estimatedTime": 5,
              "safetyWarning": null,
              "isKeyStep": false
            },
            {
              "stepNo": 3,
              "title": "拆卸与检修",
              "content": "按照设备手册拆卸故障组件，进行检修或更换",
              "tools": ["套筒扳手", "内六角扳手", "零件盒"],
              "estimatedTime": 20,
              "safetyWarning": "注意高温部件，防止烫伤",
              "isKeyStep": true
            },
            {
              "stepNo": 4,
              "title": "回装与调试",
              "content": "按拆卸逆序回装组件，确认紧固到位，通电试运行",
              "tools": ["扭力扳手"],
              "estimatedTime": 10,
              "safetyWarning": "通电前确认所有人员远离设备",
              "isKeyStep": true
            },
            {
              "stepNo": 5,
              "title": "清理与记录",
              "content": "清理现场工具和杂物，填写检修记录",
              "tools": ["检修记录表"],
              "estimatedTime": 5,
              "safetyWarning": null,
              "isKeyStep": false
            }
          ],
          "safetyCheck": {"passed": true, "warnings": []}
        }
        """.formatted(deviceModel, faultDesc, repairLevel, levelName);
    }

    /** AI 生成方案 */
    private String generatePlanWithAi(String deviceModel, String faultDesc,
                                       Integer repairLevel, String knowledgeContext) {
        String levelName = repairLevel == 2 ? "紧急检修" : repairLevel == 1 ? "大修" : "日常检修";

        String prompt = String.format("""
            你是一个设备检修专家。根据以下信息生成检修方案，以JSON格式输出，不要包含markdown标记。

            设备型号：%s
            故障描述：%s
            检修等级：%s

            参考知识库内容：
            %s

            请按以下JSON格式输出：
            {
              "totalEstimatedTime": 预计总分钟数,
              "steps": [
                {
                  "stepNo": 1,
                  "title": "步骤标题",
                  "content": "详细操作说明",
                  "tools": ["工具1", "工具2"],
                  "estimatedTime": 预计分钟数,
                  "safetyWarning": "安全警告（没有则为空字符串）",
                  "isKeyStep": true
                }
              ]
            }
            """, deviceModel, faultDesc, levelName,
            knowledgeContext != null ? knowledgeContext : "无相关知识");

        try {
            ChatClient chatClient = chatClientBuilder.build();
            String result = chatClient.prompt().user(prompt).call().content();
            result = result.replaceAll("```json\\s*|```\\s*", "").trim();
            return result;
        } catch (Exception e) {
            log.error("AI生成方案失败，回退到mock", e);
            return buildMockPlan(deviceModel, faultDesc, repairLevel);
        }
    }

    /** 导出 PDF */
    public byte[] exportPdf(Long planId) {
        RepairPlan plan = repairPlanMapper.selectById(planId);
        if (plan == null) throw new BusinessException(404, "方案不存在");

        Map<String, Object> planContent;
        try {
            planContent = new ObjectMapper().readValue(plan.getPlanContent(),
                new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new BusinessException(500, "方案内容解析失败");
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> steps = (List<Map<String, Object>>) planContent.getOrDefault("steps", new ArrayList<>());

        try (java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream()) {
            com.itextpdf.kernel.pdf.PdfWriter writer = new com.itextpdf.kernel.pdf.PdfWriter(baos);
            com.itextpdf.kernel.pdf.PdfDocument pdf = new com.itextpdf.kernel.pdf.PdfDocument(writer);
            com.itextpdf.layout.Document document = new com.itextpdf.layout.Document(pdf,
                com.itextpdf.kernel.geom.PageSize.A4);

            document.add(new com.itextpdf.layout.element.Paragraph("检修方案")
                .setFontSize(22).setBold().setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER));
            document.add(new com.itextpdf.layout.element.Paragraph("方案编号: " + plan.getPlanNo())
                .setFontSize(11).setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER));
            document.add(new com.itextpdf.layout.element.Paragraph(" ").setMarginBottom(10));

            // Info table
            com.itextpdf.layout.element.Table infoTable = new com.itextpdf.layout.element.Table(new float[]{1, 2, 1, 2});
            infoTable.addCell(createCell("设备型号", true));
            infoTable.addCell(createCell(plan.getDeviceModel(), false));
            infoTable.addCell(createCell("检修等级", true));
            String levelName = plan.getRepairLevel() == 2 ? "紧急检修" : plan.getRepairLevel() == 1 ? "大修" : "日常检修";
            infoTable.addCell(createCell(levelName, false));
            infoTable.addCell(createCell("预计耗时", true));
            int totalTime = planContent.get("totalEstimatedTime") instanceof Number
                ? ((Number) planContent.get("totalEstimatedTime")).intValue() : 0;
            infoTable.addCell(createCell(totalTime + " 分钟", false));
            infoTable.addCell(createCell("生成日期", true));
            infoTable.addCell(createCell(java.time.LocalDate.now().toString(), false));
            document.add(infoTable);
            document.add(new com.itextpdf.layout.element.Paragraph(" "));

            // Steps
            for (Map<String, Object> step : steps) {
                int stepNo = ((Number) step.getOrDefault("stepNo", 0)).intValue();
                String title = (String) step.getOrDefault("title", "");
                String content = (String) step.getOrDefault("content", "");
                int estTime = ((Number) step.getOrDefault("estimatedTime", 0)).intValue();
                boolean isKey = Boolean.TRUE.equals(step.get("isKeyStep"));
                @SuppressWarnings("unchecked")
                List<String> tools = (List<String>) step.getOrDefault("tools", new ArrayList<>());
                String safetyWarning = (String) step.getOrDefault("safetyWarning", "");

                com.itextpdf.layout.element.Paragraph stepTitle = new com.itextpdf.layout.element.Paragraph(
                    "步骤 " + stepNo + ": " + title + " (" + estTime + "分钟)")
                    .setFontSize(13).setBold();
                if (isKey) stepTitle.setFontColor(com.itextpdf.kernel.colors.ColorConstants.RED);
                document.add(stepTitle);

                document.add(new com.itextpdf.layout.element.Paragraph(content)
                    .setFontSize(11).setMarginLeft(12));

                if (!tools.isEmpty()) {
                    document.add(new com.itextpdf.layout.element.Paragraph("工具: " + String.join(", ", tools))
                        .setFontSize(10).setFontColor(com.itextpdf.kernel.colors.ColorConstants.GRAY).setMarginLeft(12));
                }

                if (org.springframework.util.StringUtils.hasText(safetyWarning)) {
                    document.add(new com.itextpdf.layout.element.Paragraph("⚠ " + safetyWarning)
                        .setFontSize(10).setFontColor(com.itextpdf.kernel.colors.ColorConstants.RED).setMarginLeft(12));
                }
                document.add(new com.itextpdf.layout.element.Paragraph(" "));
            }

            // Signature area
            document.add(new com.itextpdf.layout.element.Paragraph("━".repeat(30))
                .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER));
            document.add(new com.itextpdf.layout.element.Paragraph("安全确认清单")
                .setFontSize(14).setBold().setMarginTop(10));
            document.add(new com.itextpdf.layout.element.Paragraph("☐ 已断电  ☐ 已挂牌  ☐ 工具齐备  ☐ 安全措施已落实")
                .setFontSize(11).setMarginTop(6));
            document.add(new com.itextpdf.layout.element.Paragraph(" ").setMarginTop(20));
            document.add(new com.itextpdf.layout.element.Paragraph(
                "检修员签名: ______________    日期: ______________")
                .setFontSize(11).setMarginTop(10));

            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("PDF导出失败 planId={}", planId, e);
            throw new BusinessException(500, "PDF导出失败");
        }
    }

    private com.itextpdf.layout.element.Cell createCell(String text, boolean isHeader) {
        com.itextpdf.layout.element.Cell cell = new com.itextpdf.layout.element.Cell()
            .setPadding(5).setFontSize(10);
        if (isHeader) {
            cell.setBackgroundColor(com.itextpdf.kernel.colors.ColorConstants.LIGHT_GRAY).setBold();
        }
        cell.add(new com.itextpdf.layout.element.Paragraph(text != null ? text : ""));
        return cell;
    }
}
