package com.repair.modules.repaircase.controller;

import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.modules.repaircase.dto.AiReviewRespondRequest;
import com.repair.modules.repaircase.dto.CaseAiReviewVO;
import com.repair.modules.repaircase.dto.CaseRequest;
import com.repair.modules.repaircase.dto.CaseSubmitVO;
import com.repair.modules.repaircase.dto.CaseVO;
import com.repair.modules.repaircase.service.AiReviewService;
import com.repair.modules.repaircase.service.RepairCaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 案例管理 Controller
 */
@RestController
@RequiredArgsConstructor
public class RepairCaseController {

    private final RepairCaseService repairCaseService;
    private final AiReviewService aiReviewService;

    @PostMapping("/api/case")
    public Result<CaseSubmitVO> submitCase(@Valid @RequestBody CaseRequest request) {
        CaseVO result = repairCaseService.submitCase(request);
        CaseSubmitVO vo = new CaseSubmitVO();
        vo.setId(result.getId());
        vo.setStatus(result.getStatus());
        vo.setStatusName(result.getStatusName());
        return Result.success("案例提交成功，等待审核", vo);
    }

    @PutMapping("/api/case/{id}")
    public Result<CaseVO> updateCase(@PathVariable Long id, @Valid @RequestBody CaseRequest request) {
        return Result.success(repairCaseService.updateCase(id, request));
    }

    @GetMapping("/api/case/list")
    public Result<PageResult<CaseVO>> listCases(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String deviceModel,
            @RequestParam(required = false) String faultType,
            @RequestParam(required = false) Long createBy) {
        return Result.success(repairCaseService.listCases(page, size, status, deviceModel, faultType, createBy));
    }

    @GetMapping("/api/case/{id}")
    public Result<CaseVO> caseDetail(@PathVariable Long id) {
        return Result.success(repairCaseService.getDetail(id));
    }

    @PutMapping("/api/case/{id}/review")
    @PreAuthorize("hasAnyRole('班组长','管理员')")
    public Result<String> reviewCase(@PathVariable Long id, @RequestBody Map<String, String> body) {
        repairCaseService.reviewCase(id, body.get("action"), body.get("reviewComment"));
        return Result.success("审核完成");
    }

    @GetMapping("/api/case/{id}/ai-review")
    public Result<CaseAiReviewVO> getAiReview(@PathVariable Long id) {
        return Result.success(aiReviewService.getAiReview(id));
    }

    @PutMapping("/api/case/{id}/ai-review/respond")
    @PreAuthorize("hasAnyRole('班组长','管理员')")
    public Result<Void> respondAiReview(@PathVariable Long id,
                                        @Valid @RequestBody AiReviewRespondRequest request) {
        aiReviewService.respond(id, request);
        return Result.success();
    }

    @DeleteMapping("/api/case/{id}")
    public Result<Void> deleteCase(@PathVariable Long id) {
        repairCaseService.deleteCase(id);
        return Result.success();
    }
}
