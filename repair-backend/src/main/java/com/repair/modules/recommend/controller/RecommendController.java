package com.repair.modules.recommend.controller;

import com.repair.common.Result;
import com.repair.modules.recommend.dto.RecommendVO;
import com.repair.modules.recommend.service.RecommendService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class RecommendController {

    private final RecommendService recommendService;

    @GetMapping("/api/recommend/cases")
    public Result<List<RecommendVO>> recommendCases(
            @RequestParam(required = false) String deviceModel,
            @RequestParam(required = false) String faultType,
            @RequestParam(required = false) Long excludeId) {
        return Result.success(recommendService.recommendCases(deviceModel, faultType, excludeId));
    }

    @GetMapping("/api/recommend/plans")
    public Result<List<RecommendVO>> recommendPlans(
            @RequestParam(required = false) String deviceModel) {
        return Result.success(recommendService.recommendPlans(deviceModel));
    }

    @GetMapping("/api/recommend/knowledge")
    public Result<List<RecommendVO>> recommendKnowledge(
            @RequestParam(required = false) String deviceModel,
            @RequestParam(required = false) String faultType) {
        return Result.success(recommendService.recommendKnowledge(deviceModel, faultType));
    }
}
