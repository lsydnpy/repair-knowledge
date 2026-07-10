package com.repair.modules.repaircase.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.BusinessException;
import com.repair.common.PageResult;
import com.repair.modules.repaircase.dto.CaseRequest;
import com.repair.modules.repaircase.dto.CaseVO;
import com.repair.modules.repaircase.entity.RepairCase;
import com.repair.modules.repaircase.mapper.RepairCaseMapper;
import com.repair.modules.knowledge.entity.KnowledgeDocument;
import com.repair.modules.knowledge.mapper.KnowledgeDocumentMapper;
import com.repair.modules.user.entity.SysUser;
import com.repair.modules.user.mapper.SysUserMapper;
import com.repair.modules.repaircase.service.AiReviewService;
import com.repair.security.SecurityUtils;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronization;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 检修案例服务
 */
@Service
@RequiredArgsConstructor
public class RepairCaseService {

    private final RepairCaseMapper repairCaseMapper;
    private final KnowledgeDocumentMapper knowledgeDocumentMapper;
    private final SysUserMapper sysUserMapper;
    private final AiReviewService aiReviewService;

    @Transactional
    @CacheEvict(value = "dashboard", key = "'stats'")
    public CaseVO submitCase(CaseRequest request) {
        RepairCase rc = new RepairCase();
        rc.setTitle(request.getTitle());
        rc.setDeviceModel(request.getDeviceModel());
        rc.setFaultType(request.getFaultType());
        rc.setFaultDesc(request.getFaultDesc());
        rc.setCauseAnalysis(request.getCauseAnalysis());
        rc.setSolution(request.getSolution());
        rc.setExperience(request.getExperience());
        rc.setImages(toJson(request.getImages()));
        rc.setCreateBy(SecurityUtils.getCurrentUserId());
        rc.setStatus(1); // 待审核
        rc.setAiReviewStatus(0); // 初始未审核
        int rows = repairCaseMapper.insert(rc);
        if (rows == 0) throw new BusinessException("案例提交失败");

        // 事务提交后异步触发 AI 审核
        final Long newId = rc.getId();
        TransactionSynchronizationManager.registerSynchronization(
            new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    aiReviewService.startAiReview(newId);
                }
            }
        );

        return toVO(rc);
    }

    @Transactional
    @CacheEvict(value = "dashboard", key = "'stats'")
    public CaseVO updateCase(Long id, CaseRequest request) {
        RepairCase existing = repairCaseMapper.selectById(id);
        if (existing == null) throw new BusinessException(404, "案例不存在");
        if (existing.getStatus() != 0) throw new BusinessException("非草稿状态不可编辑");

        // 白名单映射：只更新允许编辑的字段
        existing.setTitle(request.getTitle());
        existing.setDeviceModel(request.getDeviceModel());
        existing.setFaultType(request.getFaultType());
        existing.setFaultDesc(request.getFaultDesc());
        existing.setCauseAnalysis(request.getCauseAnalysis());
        existing.setSolution(request.getSolution());
        existing.setExperience(request.getExperience());
        existing.setImages(toJson(request.getImages()));

        int rows = repairCaseMapper.updateById(existing);
        if (rows == 0) throw new BusinessException("编辑失败");
        return toVO(repairCaseMapper.selectById(id));
    }

    public PageResult<CaseVO> listCases(long page, long size, Integer status,
                                              String deviceModel, String faultType, Long createBy) {
        LambdaQueryWrapper<RepairCase> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(RepairCase::getStatus, status);
        if (deviceModel != null) wrapper.eq(RepairCase::getDeviceModel, deviceModel);
        if (faultType != null) wrapper.eq(RepairCase::getFaultType, faultType);
        if (createBy != null) wrapper.eq(RepairCase::getCreateBy, createBy);
        wrapper.orderByDesc(RepairCase::getCreateTime);

        Page<RepairCase> pg = repairCaseMapper.selectPage(new Page<>(page, size), wrapper);
        // 批量查用户名
        Set<Long> userIds = pg.getRecords().stream().map(RepairCase::getCreateBy).collect(Collectors.toSet());
        Map<Long, String> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> users = sysUserMapper.selectBatchIds(userIds);
            for (SysUser u : users) userMap.put(u.getId(), u.getRealName());
        }
        List<CaseVO> vos = pg.getRecords().stream().map(r -> toVO(r, userMap)).collect(Collectors.toList());
        return PageResult.of(vos, pg.getTotal(), page, size);
    }

    public CaseVO getDetail(Long id) {
        RepairCase rc = repairCaseMapper.selectById(id);
        if (rc == null) throw new BusinessException(404, "案例不存在");
        return toVO(rc);
    }

    @Transactional
    @CacheEvict(value = "dashboard", key = "'stats'")
    public void reviewCase(Long id, String action, String reviewComment) {
        RepairCase rc = repairCaseMapper.selectById(id);
        if (rc == null) throw new BusinessException(404, "案例不存在");
        if (rc.getStatus() != 1) throw new BusinessException("案例状态不是待审核");

        // AI 审核前置校验
        if (rc.getAiReviewStatus() != null && rc.getAiReviewStatus() == 1) {
            throw new BusinessException("AI审核尚未完成，请稍后再试");
        }
        if (rc.getAiReviewStatus() != null && rc.getAiReviewStatus() == 2) {
            if (aiReviewService.hasUnrespondedItems(id)) {
                throw new BusinessException("请先逐条回应所有AI审核问题");
            }
        }

        rc.setReviewerId(SecurityUtils.getCurrentUserId());
        rc.setReviewComment(reviewComment);
        rc.setReviewTime(LocalDateTime.now());

        if ("approve".equals(action)) {
            rc.setStatus(2); // 已通过
            repairCaseMapper.updateById(rc);

            // 审核通过 → 自动入库 + 向量化标记
            KnowledgeDocument doc = new KnowledgeDocument();
            doc.setTitle(rc.getTitle());
            doc.setContent(buildKnowledgeContent(rc));
            doc.setDocType(1); // 案例
            doc.setDeviceModel(rc.getDeviceModel());
            doc.setFaultType(rc.getFaultType());
            doc.setStatus(1);
            doc.setCreateBy(rc.getCreateBy());
            doc.setVectorId("PENDING"); // 待向量化
            knowledgeDocumentMapper.insert(doc);

        } else if ("reject".equals(action)) {
            rc.setStatus(3); // 已驳回
            repairCaseMapper.updateById(rc);
        } else {
            throw new BusinessException(400, "审核动作非法");
        }
    }

    @Transactional
    @CacheEvict(value = "dashboard", key = "'stats'")
    public void deleteCase(Long id) {
        RepairCase rc = repairCaseMapper.selectById(id);
        if (rc == null) throw new BusinessException(404, "案例不存在");
        if (rc.getStatus() != 0) throw new BusinessException("非草稿状态不可删除");
        int rows = repairCaseMapper.deleteById(id);
        if (rows == 0) throw new BusinessException("删除失败");
    }

    private String buildKnowledgeContent(RepairCase rc) {
        return "故障现象：\n" + rc.getFaultDesc()
                + "\n\n原因分析：\n" + rc.getCauseAnalysis()
                + "\n\n处理措施：\n" + rc.getSolution()
                + (rc.getExperience() != null ? "\n\n经验总结：\n" + rc.getExperience() : "");
    }

    private CaseVO toVO(RepairCase rc) {
        return toVO(rc, null);
    }

    private CaseVO toVO(RepairCase rc, Map<Long, String> userMap) {
        CaseVO vo = new CaseVO();
        vo.setId(rc.getId());
        vo.setTitle(rc.getTitle());
        vo.setDeviceModel(rc.getDeviceModel());
        vo.setFaultType(rc.getFaultType());
        vo.setFaultDesc(rc.getFaultDesc());
        vo.setCauseAnalysis(rc.getCauseAnalysis());
        vo.setSolution(rc.getSolution());
        vo.setExperience(rc.getExperience());
        vo.setImages(fromJson(rc.getImages()));
        vo.setStatus(rc.getStatus());
        vo.setStatusName(getCaseStatusName(rc.getStatus()));
        vo.setReviewerId(rc.getReviewerId());
        vo.setReviewComment(rc.getReviewComment());
        vo.setReviewTime(rc.getReviewTime() != null ? rc.getReviewTime().toString() : null);
        vo.setCreateBy(rc.getCreateBy());
        if (rc.getCreateBy() != null) {
            if (userMap != null && userMap.containsKey(rc.getCreateBy())) {
                vo.setCreateByName(userMap.get(rc.getCreateBy()));
            } else {
                SysUser user = sysUserMapper.selectById(rc.getCreateBy());
                vo.setCreateByName(user != null ? user.getRealName() : null);
            }
        }
        vo.setCreateTime(rc.getCreateTime() != null ? rc.getCreateTime().toString() : null);
        vo.setUpdateTime(rc.getUpdateTime() != null ? rc.getUpdateTime().toString() : null);
        vo.setAiReviewStatus(rc.getAiReviewStatus());
        vo.setAiReviewStatusName(rc.getAiReviewStatus() != null
            ? getCaseAiReviewStatusName(rc.getAiReviewStatus()) : null);
        return vo;
    }

    private String getCaseAiReviewStatusName(Integer status) {
        if (status == null) return "未审核";
        return switch (status) {
            case 0 -> "未审核";
            case 1 -> "AI审核中";
            case 2 -> "AI审核完成";
            case 3 -> "AI审核失败";
            default -> "未知";
        };
    }

    private String getCaseStatusName(Integer status) {
        if (status == null) return null;
        return status == 0 ? "草稿" : status == 1 ? "待审核" : status == 2 ? "已通过" : "已驳回";
    }

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private String toJson(List<String> list) {
        if (list == null || list.isEmpty()) return "[]";
        try {
            return OBJECT_MAPPER.writeValueAsString(list);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> fromJson(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
