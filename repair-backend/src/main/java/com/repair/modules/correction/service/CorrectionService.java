package com.repair.modules.correction.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.common.PageResult;
import com.repair.modules.correction.dto.CorrectionRequest;
import com.repair.modules.correction.dto.CorrectionVO;
import com.repair.modules.correction.entity.AiCorrection;
import com.repair.modules.correction.mapper.AiCorrectionMapper;
import com.repair.modules.user.entity.SysUser;
import com.repair.modules.user.mapper.SysUserMapper;
import com.repair.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * AI 修正 + 反馈服务（合并）
 */
@Service
@RequiredArgsConstructor
public class CorrectionService {

    private final AiCorrectionMapper aiCorrectionMapper;
    private final com.repair.modules.feedback.mapper.FeedbackMapper feedbackMapper;
    private final SysUserMapper sysUserMapper;

    // ============ AI 修正 ============

    public CorrectionVO submitCorrection(CorrectionRequest request) {
        AiCorrection correction = new AiCorrection();
        correction.setSourceType(request.getSourceType());
        correction.setSourceId(request.getSourceId());
        correction.setOriginalContent(request.getOriginalContent());
        correction.setCorrectedContent(request.getCorrectedContent());
        correction.setCorrectionReason(request.getCorrectionReason());
        correction.setCreateBy(SecurityUtils.getCurrentUserId());
        aiCorrectionMapper.insert(correction);
        return toCorrectionVO(correction);
    }

    public PageResult<CorrectionVO> listCorrections(long page, long size, Integer sourceType, Long createBy) {
        LambdaQueryWrapper<AiCorrection> wrapper = new LambdaQueryWrapper<>();
        if (sourceType != null) wrapper.eq(AiCorrection::getSourceType, sourceType);
        if (createBy != null) wrapper.eq(AiCorrection::getCreateBy, createBy);
        wrapper.orderByDesc(AiCorrection::getCreateTime);

        Page<AiCorrection> pg = aiCorrectionMapper.selectPage(new Page<>(page, size), wrapper);
        Set<Long> userIds = pg.getRecords().stream().map(AiCorrection::getCreateBy).collect(Collectors.toSet());
        Map<Long, String> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> users = sysUserMapper.selectBatchIds(userIds);
            for (SysUser u : users) userMap.put(u.getId(), u.getRealName());
        }
        List<CorrectionVO> vos = pg.getRecords().stream().map(c -> toCorrectionVO(c, userMap)).collect(Collectors.toList());
        return PageResult.of(vos, pg.getTotal(), page, size);
    }

    // ============ 反馈评价 ============

    public com.repair.modules.feedback.entity.Feedback submitFeedback(
            com.repair.modules.feedback.dto.FeedbackRequest request) {
        com.repair.modules.feedback.entity.Feedback feedback = new com.repair.modules.feedback.entity.Feedback();
        feedback.setSourceType(request.getSourceType());
        feedback.setSourceId(request.getSourceId());
        feedback.setRating(request.getRating());
        feedback.setComment(request.getComment());
        feedback.setCreateBy(SecurityUtils.getCurrentUserId());
        feedbackMapper.insert(feedback);
        return feedback;
    }

    public PageResult<com.repair.modules.feedback.entity.Feedback> listFeedback(
            long page, long size, Integer sourceType, Integer rating) {
        LambdaQueryWrapper<com.repair.modules.feedback.entity.Feedback> wrapper = new LambdaQueryWrapper<>();
        if (sourceType != null) wrapper.eq(com.repair.modules.feedback.entity.Feedback::getSourceType, sourceType);
        if (rating != null) wrapper.eq(com.repair.modules.feedback.entity.Feedback::getRating, rating);
        wrapper.orderByDesc(com.repair.modules.feedback.entity.Feedback::getCreateTime);

        Page<com.repair.modules.feedback.entity.Feedback> pg = feedbackMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(pg.getRecords(), pg.getTotal(), page, size);
    }

    // ===== 映射方法 =====

    private CorrectionVO toCorrectionVO(AiCorrection c) {
        return toCorrectionVO(c, null);
    }

    private CorrectionVO toCorrectionVO(AiCorrection c, Map<Long, String> userMap) {
        CorrectionVO vo = new CorrectionVO();
        vo.setId(c.getId());
        vo.setSourceType(c.getSourceType());
        vo.setSourceTypeName(getSourceTypeName(c.getSourceType()));
        vo.setSourceId(c.getSourceId());
        vo.setOriginalContent(c.getOriginalContent());
        vo.setCorrectedContent(c.getCorrectedContent());
        vo.setCorrectionReason(c.getCorrectionReason());
        vo.setCreateBy(c.getCreateBy());
        if (c.getCreateBy() != null) {
            if (userMap != null && userMap.containsKey(c.getCreateBy())) {
                vo.setCreateByName(userMap.get(c.getCreateBy()));
            } else {
                SysUser user = sysUserMapper.selectById(c.getCreateBy());
                vo.setCreateByName(user != null ? user.getRealName() : null);
            }
        }
        vo.setCreateTime(c.getCreateTime() != null ? c.getCreateTime().toString() : null);
        return vo;
    }

    private String getSourceTypeName(Integer type) {
        if (type == null) return null;
        return type == 0 ? "检索结果" : type == 1 ? "AI对话" : "作业方案";
    }
}
