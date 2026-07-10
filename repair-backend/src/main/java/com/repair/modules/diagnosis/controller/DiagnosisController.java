package com.repair.modules.diagnosis.controller;

import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.modules.diagnosis.dto.DiagnosisVO;
import com.repair.modules.diagnosis.service.DiagnosisService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class DiagnosisController {

    private final DiagnosisService diagnosisService;

    @PostMapping("/api/diagnosis/upload")
    public Result<DiagnosisVO> upload(
            @RequestParam("images") MultipartFile[] images,
            @RequestParam(required = false) String deviceModel,
            @RequestParam(required = false) String apiKey) {
        return Result.success(diagnosisService.diagnose(images, deviceModel, apiKey));
    }

    @GetMapping("/api/diagnosis/{id}")
    public Result<DiagnosisVO> detail(@PathVariable Long id) {
        return Result.success(diagnosisService.getDiagnosis(id));
    }

    @GetMapping("/api/diagnosis/history")
    public Result<PageResult<DiagnosisVO>> history(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(diagnosisService.listHistory(page, size));
    }
}
