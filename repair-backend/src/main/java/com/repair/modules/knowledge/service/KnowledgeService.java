package com.repair.modules.knowledge.service;

import com.repair.common.PageResult;
import com.repair.modules.knowledge.dto.SearchHistoryVO;
import com.repair.modules.knowledge.dto.SearchRequest;
import com.repair.modules.knowledge.dto.SearchResultItem;

import java.util.List;
import java.util.Map;

/**
 * 知识检索服务
 */
public interface KnowledgeService {

    /** 文本语义检索 */
    List<SearchResultItem> semanticSearch(SearchRequest request);

    /** 关键词检索 */
    PageResult<SearchResultItem> keywordSearch(String keyword, String deviceModel, long page, long size);

    /** 按设备型号检索 */
    PageResult<SearchResultItem> searchByDevice(String model, long page, long size);

    /** 知识库列表 */
    PageResult<SearchResultItem> listKnowledge(long page, long size, String deviceModel,
                                                String faultType, Integer docType, Integer status);

    /** 知识详情 */
    SearchResultItem getKnowledgeDetail(Long id);

    /** 检索历史 */
    PageResult<SearchHistoryVO> getSearchHistory(long page, long size);

    /** 热门关键词 */
    List<Map<String, Object>> getHotKeywords();

    /** 设备类型列表 — 返回 [{value, label}] 格式供前端下拉框 */
    List<Map<String, String>> getDeviceTypes();

    /** 新增知识文档 */
    SearchResultItem createKnowledge(String title, String content, Integer docType,
                                      String deviceModel, String faultType);

    /** 更新知识文档 */
    SearchResultItem updateKnowledge(Long id, String title, String content, Integer docType,
                                      String deviceModel, String faultType);

    /** 删除知识 */
    void deleteKnowledge(Long id);

    /** 导入本地 PDF */
    void importLocalPdf(String filePath, String deviceModel);

    /** 案例AI分析 */
    String caseAnalyze(String faultDescription, String deviceModel, String faultCategory);
}
