package com.repair.modules.plan.controller;

import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.modules.plan.dto.PlanStatisticsVO;
import com.repair.modules.plan.dto.RepairPlanDetailVO;
import com.repair.modules.plan.dto.RepairPlanVO;
import com.repair.modules.plan.dto.RepairRecordVO;
import com.repair.modules.plan.service.RepairPlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

/**
 * 作业指引 Controller
 */
@RestController
@RequiredArgsConstructor
public class RepairPlanController {

    private final RepairPlanService repairPlanService;

    /** SSE 生成方案 */
    @PostMapping(value = "/api/plan/generate", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter generatePlan(@RequestBody Map<String, Object> body) {
        return repairPlanService.generatePlan(
                body.get("deviceModel").toString(),
                body.get("faultDesc").toString(),
                Integer.valueOf(body.get("repairLevel").toString()));
    }

    @GetMapping("/api/plan/list")
    public Result<PageResult<RepairPlanVO>> listPlans(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String deviceModel,
            @RequestParam(required = false) Integer repairLevel) {
        return Result.success(repairPlanService.listPlans(page, size, status, deviceModel, repairLevel));
    }

    @GetMapping("/api/plan/{id}")
    public Result<RepairPlanDetailVO> planDetail(@PathVariable Long id) {
        return Result.success(repairPlanService.getPlanDetail(id));
    }

    @PutMapping("/api/plan/{id}/step")
    public Result<Void> updateStep(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        repairPlanService.updateStepStatus(id,
                Integer.valueOf(body.get("stepNo").toString()),
                body.get("status").toString(),
                body.getOrDefault("remark", "").toString());
        return Result.success();
    }

    @PutMapping("/api/plan/{id}/complete")
    public Result<String> completePlan(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        repairPlanService.completePlan(id,
                body.get("actualTime") != null ? Integer.valueOf(body.get("actualTime").toString()) : null,
                body.getOrDefault("remark", "").toString());
        return Result.success("方案已完成");
    }

    @GetMapping("/api/plan/record")
    public Result<PageResult<RepairRecordVO>> listRecords(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long executorId,
            @RequestParam(required = false) String deviceModel,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.success(repairPlanService.listRecords(page, size, executorId, deviceModel, startDate, endDate));
    }

    @GetMapping("/api/plan/statistics")
    public Result<PlanStatisticsVO> statistics(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.success(repairPlanService.getStatistics(startDate, endDate));
    }

    @GetMapping("/api/plan/{id}/export")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long id) {
        byte[] pdfBytes = repairPlanService.exportPdf(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
            .filename("repair_plan_" + id + ".pdf", StandardCharsets.UTF_8).build());
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }
}
