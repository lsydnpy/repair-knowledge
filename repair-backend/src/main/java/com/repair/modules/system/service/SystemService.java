package com.repair.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.BusinessException;
import com.repair.common.PageResult;
import com.repair.modules.knowledge.mapper.KnowledgeDocumentMapper;
import com.repair.modules.plan.mapper.RepairPlanMapper;
import com.repair.modules.plan.mapper.RepairRecordMapper;
import com.repair.modules.repaircase.mapper.RepairCaseMapper;
import com.repair.modules.knowledge.mapper.SearchHistoryMapper;
import com.repair.modules.user.mapper.SysUserMapper;
import com.repair.modules.system.entity.SysConfig;
import com.repair.modules.system.mapper.SysConfigMapper;
import com.repair.modules.user.entity.SysLog;
import com.repair.modules.user.mapper.SysLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 系统配置服务
 */
@Service
@RequiredArgsConstructor
public class SystemService {

    private final SysConfigMapper sysConfigMapper;
    private final SysLogMapper sysLogMapper;
    private final SysUserMapper sysUserMapper;
    private final KnowledgeDocumentMapper knowledgeDocumentMapper;
    private final RepairCaseMapper repairCaseMapper;
    private final RepairPlanMapper repairPlanMapper;
    private final RepairRecordMapper repairRecordMapper;
    private final SearchHistoryMapper searchHistoryMapper;

    // ===== Dashboard =====

    @Cacheable(value = "dashboard", key = "'stats'")
    public Map<String, Object> getDashboard() {
        Map<String, Object> result = new LinkedHashMap<>();

        // 用户总数
        result.put("userCount", sysUserMapper.selectCount(null));

        // 知识文档数（已发布）
        result.put("knowledgeCount", knowledgeDocumentMapper.selectCount(
                new LambdaQueryWrapper<com.repair.modules.knowledge.entity.KnowledgeDocument>()
                        .eq(com.repair.modules.knowledge.entity.KnowledgeDocument::getStatus, 1)));

        // 案例数
        result.put("caseCount", repairCaseMapper.selectCount(null));

        // 方案数
        result.put("processCount", repairPlanMapper.selectCount(null));

        // 设备类型数（知识库中不同的 deviceModel）
        result.put("deviceCount", knowledgeDocumentMapper.selectList(
                new LambdaQueryWrapper<com.repair.modules.knowledge.entity.KnowledgeDocument>()
                        .select(com.repair.modules.knowledge.entity.KnowledgeDocument::getDeviceModel)
                        .isNotNull(com.repair.modules.knowledge.entity.KnowledgeDocument::getDeviceModel))
                .stream().map(com.repair.modules.knowledge.entity.KnowledgeDocument::getDeviceModel)
                .distinct().count());

        // 今日检索次数
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        result.put("todaySearchCount", searchHistoryMapper.selectCount(
                new LambdaQueryWrapper<com.repair.modules.knowledge.entity.SearchHistory>()
                        .ge(com.repair.modules.knowledge.entity.SearchHistory::getCreateTime, today)));

        // 今日检修数
        result.put("todayRepairCount", repairRecordMapper.selectCount(
                new LambdaQueryWrapper<com.repair.modules.plan.entity.RepairRecord>()
                        .ge(com.repair.modules.plan.entity.RepairRecord::getStartTime, today)));

        // 待审核案例数
        result.put("pendingAuditCount", repairCaseMapper.selectCount(
                new LambdaQueryWrapper<com.repair.modules.repaircase.entity.RepairCase>()
                        .eq(com.repair.modules.repaircase.entity.RepairCase::getStatus, 1)));

        // 最近7天检索趋势
        List<Map<String, Object>> weeklyTrend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            String date = LocalDate.now().minusDays(i).format(DateTimeFormatter.ofPattern("MM-dd"));
            String fullDate = LocalDate.now().minusDays(i).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            long count = searchHistoryMapper.selectCount(
                    new LambdaQueryWrapper<com.repair.modules.knowledge.entity.SearchHistory>()
                            .ge(com.repair.modules.knowledge.entity.SearchHistory::getCreateTime, fullDate)
                            .lt(com.repair.modules.knowledge.entity.SearchHistory::getCreateTime,
                                    LocalDate.now().minusDays(i).plusDays(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))));
            Map<String, Object> day = new LinkedHashMap<>();
            day.put("date", date);
            day.put("count", count);
            weeklyTrend.add(day);
        }
        result.put("weeklySearchTrend", weeklyTrend);

        return result;
    }

    // ===== 系统配置 =====

    public Map<String, Object> getConfigs() {
        List<SysConfig> list = sysConfigMapper.selectList(null);
        Map<String, Object> result = new HashMap<>();
        for (SysConfig config : list) {
            result.put(config.getConfigKey(), config.getConfigValue());
        }
        return result;
    }

    @Transactional
    public void updateConfigs(Map<String, Object> configs) {
        for (Map.Entry<String, Object> entry : configs.entrySet()) {
            SysConfig existing = sysConfigMapper.selectOne(
                    new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, entry.getKey()));
            if (existing != null) {
                existing.setConfigValue(String.valueOf(entry.getValue()));
                sysConfigMapper.updateById(existing);
            }
        }
    }

    public PageResult<SysLog> listLogs(long page, long size, Long userId, String actionType, String startDate, String endDate) {
        LambdaQueryWrapper<SysLog> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) wrapper.eq(SysLog::getUserId, userId);
        if (actionType != null) wrapper.eq(SysLog::getActionType, actionType);
        wrapper.orderByDesc(SysLog::getCreateTime);

        Page<SysLog> pg = sysLogMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(pg.getRecords(), pg.getTotal(), page, size);
    }

}
