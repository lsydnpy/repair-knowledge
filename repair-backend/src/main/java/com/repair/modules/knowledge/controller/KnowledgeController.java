package com.repair.modules.knowledge.controller;

import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.modules.knowledge.dto.CreateKnowledgeRequest;
import com.repair.modules.knowledge.dto.SearchHistoryVO;
import com.repair.modules.knowledge.dto.SearchRequest;
import com.repair.modules.knowledge.dto.SearchResultItem;
import com.repair.modules.knowledge.dto.UpdateKnowledgeRequest;
import com.repair.modules.knowledge.service.KnowledgeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 知识检索 Controller
 */
@RestController
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    /** 文本语义检索 */
    @PostMapping("/api/search/text")
    public Result<List<SearchResultItem>> semanticSearch(@RequestBody SearchRequest request) {
        return Result.success(knowledgeService.semanticSearch(request));
    }

    /** 关键词检索 */
    @GetMapping("/api/search/keyword")
    public Result<PageResult<SearchResultItem>> keywordSearch(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String deviceModel,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(knowledgeService.keywordSearch(keyword, deviceModel, page, size));
    }

    /** 按设备型号检索 */
    @GetMapping("/api/search/device/{model}")
    public Result<PageResult<SearchResultItem>> searchByDevice(
            @PathVariable String model,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(knowledgeService.searchByDevice(model, page, size));
    }

    /** 检索历史 */
    @GetMapping("/api/search/history")
    public Result<PageResult<SearchHistoryVO>> searchHistory(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(knowledgeService.getSearchHistory(page, size));
    }

    /** 知识库列表 */
    @GetMapping("/api/knowledge/list")
    public Result<PageResult<SearchResultItem>> listKnowledge(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String deviceModel,
            @RequestParam(required = false) String faultType,
            @RequestParam(required = false) Integer docType,
            @RequestParam(required = false) Integer status) {
        return Result.success(knowledgeService.listKnowledge(page, size, deviceModel, faultType, docType, status));
    }

    /** 热门关键词 */
    @GetMapping("/api/knowledge/hot-keywords")
    public Result<List<Map<String, Object>>> hotKeywords() {
        return Result.success(knowledgeService.getHotKeywords());
    }

    /** 设备类型列表 */
    @GetMapping("/api/device/types")
    public Result<List<Map<String, String>>> deviceTypes() {
        return Result.success(knowledgeService.getDeviceTypes());
    }

    /** 知识详情 */
    @GetMapping("/api/knowledge/{id}")
    public Result<SearchResultItem> knowledgeDetail(@PathVariable Long id) {
        return Result.success(knowledgeService.getKnowledgeDetail(id));
    }

    /** 新增知识 */
    @PostMapping("/api/knowledge")
    public Result<SearchResultItem> createKnowledge(@Valid @RequestBody CreateKnowledgeRequest req) {
        return Result.success(knowledgeService.createKnowledge(
                req.getTitle(), req.getContent(), req.getDocType(),
                req.getDeviceModel(), req.getFaultType()));
    }

    /** 更新知识 */
    @PutMapping("/api/knowledge/{id}")
    public Result<SearchResultItem> updateKnowledge(@PathVariable Long id, @Valid @RequestBody UpdateKnowledgeRequest req) {
        return Result.success(knowledgeService.updateKnowledge(id,
                req.getTitle(), req.getContent(), req.getDocType(),
                req.getDeviceModel(), req.getFaultType()));
    }

    /** 删除知识 */
    @DeleteMapping("/api/knowledge/{id}")
    public Result<Void> deleteKnowledge(@PathVariable Long id) {
        knowledgeService.deleteKnowledge(id);
        return Result.success();
    }

    /** 导入本地 PDF */
    @PostMapping("/api/knowledge/import-local-pdf")
    public Result<String> importLocalPdf(@RequestBody Map<String, String> body) {
        String path = body.get("path");
        // 路径白名单校验
        if (path == null || path.contains("..") || !path.endsWith(".pdf")) {
            return Result.error(400, "路径不合法");
        }
        String deviceModel = body.get("deviceModel");
        knowledgeService.importLocalPdf(path, deviceModel);
        return Result.success("导入成功");
    }

    /** 案例AI分析 */
    @PostMapping("/api/knowledge/case-analyze")
    public Result<String> caseAnalyze(@RequestBody Map<String, String> body) {
        String faultDescription = body.getOrDefault("faultDescription", "");
        String deviceModel = body.getOrDefault("deviceModel", "");
        String faultCategory = body.getOrDefault("faultCategory", "");
        String result = knowledgeService.caseAnalyze(faultDescription, deviceModel, faultCategory);
        return Result.success(result);
    }
}
