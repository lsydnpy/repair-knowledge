package com.repair.modules.correction.controller;

import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.modules.correction.dto.CorrectionRequest;
import com.repair.modules.correction.dto.CorrectionVO;
import com.repair.modules.correction.service.CorrectionService;
import com.repair.modules.feedback.dto.FeedbackRequest;
import com.repair.modules.feedback.entity.Feedback;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * AI 修正 + 反馈 Controller
 */
@RestController
@RequiredArgsConstructor
public class CorrectionController {

    private final CorrectionService correctionService;

    // ============ AI 修正 ============

    @PostMapping("/api/correction")
    @PreAuthorize("hasAnyRole('班组长','管理员')")
    public Result<CorrectionVO> submitCorrection(@Valid @RequestBody CorrectionRequest request) {
        return Result.success("修正提交成功", correctionService.submitCorrection(request));
    }

    @GetMapping("/api/correction/list")
    public Result<PageResult<CorrectionVO>> listCorrections(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Integer sourceType,
            @RequestParam(required = false) Long createBy) {
        return Result.success(correctionService.listCorrections(page, size, sourceType, createBy));
    }

    // ============ 反馈评价 ============

    @PostMapping("/api/feedback")
    public Result<Feedback> submitFeedback(@Valid @RequestBody FeedbackRequest request) {
        return Result.success("反馈提交成功", correctionService.submitFeedback(request));
    }

    @GetMapping("/api/feedback/list")
    @PreAuthorize("hasAnyRole('班组长','管理员')")
    public Result<PageResult<Feedback>> listFeedback(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Integer sourceType,
            @RequestParam(required = false) Integer rating) {
        return Result.success(correctionService.listFeedback(page, size, sourceType, rating));
    }
}
