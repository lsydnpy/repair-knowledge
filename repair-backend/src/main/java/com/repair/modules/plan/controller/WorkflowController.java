package com.repair.modules.plan.controller;

import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.modules.plan.dto.RepairPlanDetailVO;
import com.repair.modules.plan.dto.RepairPlanVO;
import com.repair.modules.plan.entity.RepairPlan;
import com.repair.modules.plan.service.RepairPlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 工作流 Controller — 前端 /api/workflow/* 路径适配
 * 将 workflow 路径映射到 plan 模块的 RepairPlanService
 */
@RestController
@RequestMapping("/api/workflow")
@RequiredArgsConstructor
public class WorkflowController {

    private final RepairPlanService repairPlanService;

    // ==================== 流程管理 ====================

    /** 流程列表 */
    @GetMapping("/process/list")
    public Result<PageResult<RepairPlanVO>> listProcesses(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String deviceModel,
            @RequestParam(required = false) String deviceType,
            @RequestParam(required = false) String repairLevel,
            @RequestParam(required = false) Integer status) {
        return Result.success(repairPlanService.listPlans(page, size, status, deviceModel, repairPlanService.parseRepairLevel(repairLevel)));
    }

    /** 按条件查询流程 */
    @GetMapping("/process")
    public Result<RepairPlanDetailVO> getProcess(
            @RequestParam(required = false) String deviceType,
            @RequestParam(required = false) String repairLevel) {
        // 取第一个匹配的方案
        PageResult<RepairPlanVO> result = repairPlanService.listPlans(1, 10, 1, null, repairPlanService.parseRepairLevel(repairLevel));
        if (result.getRecords().isEmpty()) return Result.success(null);
        return Result.success(repairPlanService.getPlanDetail(result.getRecords().get(0).getId()));
    }

    /** 流程详情 */
    @GetMapping("/process/{id}")
    public Result<RepairPlanDetailVO> processDetail(@PathVariable Long id) {
        return Result.success(repairPlanService.getPlanDetail(id));
    }

    /** 创建流程 */
    @PostMapping("/process")
    public Result<Map<String, Object>> createProcess(@RequestBody Map<String, Object> body) {
        RepairPlan plan = repairPlanService.createProcess(body);
        Map<String, Object> result = Map.of("id", plan.getId(), "planNo", plan.getPlanNo());
        return Result.success(result);
    }

    /** 更新流程 */
    @PutMapping("/process/{id}")
    public Result<Void> updateProcess(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        repairPlanService.updateProcess(id, body);
        return Result.success();
    }

    /** 删除流程 */
    @DeleteMapping("/process/{id}")
    public Result<Void> deleteProcess(@PathVariable Long id) {
        repairPlanService.deleteProcess(id);
        return Result.success();
    }

    // ==================== 检修记录 ====================

    /** 创建检修记录 */
    @PostMapping("/record")
    public Result<Map<String, Object>> createRecord(@RequestBody Map<String, Object> body) {
        return Result.success(repairPlanService.createRecord(body));
    }

    /** 确认步骤 */
    @PostMapping("/record/{id}/confirm")
    public Result<Map<String, Object>> confirmStep(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return Result.success(repairPlanService.confirmStep(id, body));
    }

    /** 中止记录 */
    @PostMapping("/record/{id}/abort")
    public Result<Void> abortRecord(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        repairPlanService.abortRecord(id, body);
        return Result.success();
    }

    /** 我的检修记录 */
    @GetMapping("/record/my")
    public Result<PageResult<Map<String, Object>>> getMyRecords(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Integer status) {
        return Result.success(repairPlanService.getMyRecords(page, size, status));
    }

    /** 记录详情 */
    @GetMapping("/record/{id}")
    public Result<Map<String, Object>> recordDetail(@PathVariable Long id) {
        return Result.success(repairPlanService.getRecordDetail(id));
    }
}
