package com.repair.modules.recommend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.modules.knowledge.entity.KnowledgeDocument;
import com.repair.modules.knowledge.mapper.KnowledgeDocumentMapper;
import com.repair.modules.plan.entity.RepairPlan;
import com.repair.modules.plan.mapper.RepairPlanMapper;
import com.repair.modules.recommend.dto.RecommendVO;
import com.repair.modules.repaircase.entity.RepairCase;
import com.repair.modules.repaircase.mapper.RepairCaseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendService {

    private final RepairCaseMapper repairCaseMapper;
    private final KnowledgeDocumentMapper knowledgeDocumentMapper;
    private final RepairPlanMapper repairPlanMapper;

    public List<RecommendVO> recommendCases(String deviceModel, String faultType, Long excludeId) {
        LambdaQueryWrapper<RepairCase> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RepairCase::getStatus, 2);
        if (excludeId != null) wrapper.ne(RepairCase::getId, excludeId);

        List<RepairCase> cases = repairCaseMapper.selectList(wrapper);

        List<RepairCase> scored = cases.stream()
            .map(c -> {
                int score = 0;
                if (deviceModel != null && deviceModel.equals(c.getDeviceModel())) score += 10;
                if (faultType != null && faultType.equals(c.getFaultType())) score += 5;
                if (c.getFaultType() != null && faultType != null
                    && c.getFaultType().contains(faultType)) score += 2;
                return new AbstractMap.SimpleEntry<>(c, score);
            })
            .filter(e -> e.getValue() > 0)
            .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
            .limit(5)
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());

        return scored.stream().map(c -> {
            RecommendVO vo = new RecommendVO();
            vo.setId(c.getId());
            vo.setType("case");
            vo.setTitle(c.getTitle());
            vo.setDeviceModel(c.getDeviceModel());
            vo.setFaultType(c.getFaultType());
            vo.setSummary(c.getSolution() != null
                ? c.getSolution().substring(0, Math.min(100, c.getSolution().length())) : "");
            vo.setCreateTime(c.getCreateTime() != null ? c.getCreateTime().toString() : null);
            return vo;
        }).collect(Collectors.toList());
    }

    public List<RecommendVO> recommendPlans(String deviceModel) {
        LambdaQueryWrapper<RepairPlan> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RepairPlan::getDeviceModel, deviceModel)
            .orderByDesc(RepairPlan::getCreateTime)
            .last("LIMIT 5");

        return repairPlanMapper.selectList(wrapper).stream().map(p -> {
            RecommendVO vo = new RecommendVO();
            vo.setId(p.getId());
            vo.setType("plan");
            vo.setTitle(p.getPlanNo());
            vo.setDeviceModel(p.getDeviceModel());
            vo.setFaultType(p.getFaultType());
            vo.setSummary(p.getFaultDesc());
            vo.setCreateTime(p.getCreateTime() != null ? p.getCreateTime().toString() : null);
            return vo;
        }).collect(Collectors.toList());
    }

    public List<RecommendVO> recommendKnowledge(String deviceModel, String faultType) {
        LambdaQueryWrapper<KnowledgeDocument> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KnowledgeDocument::getStatus, 1);
        if (deviceModel != null) wrapper.eq(KnowledgeDocument::getDeviceModel, deviceModel);
        wrapper.orderByDesc(KnowledgeDocument::getCreateTime).last("LIMIT 5");

        List<KnowledgeDocument> docs = knowledgeDocumentMapper.selectList(wrapper);
        if (docs.isEmpty() && faultType != null) {
            wrapper = new LambdaQueryWrapper<>();
            wrapper.like(KnowledgeDocument::getContent, faultType).last("LIMIT 5");
            docs = knowledgeDocumentMapper.selectList(wrapper);
        }

        return docs.stream().map(d -> {
            RecommendVO vo = new RecommendVO();
            vo.setId(d.getId());
            vo.setType("knowledge");
            vo.setTitle(d.getTitle());
            vo.setDeviceModel(d.getDeviceModel());
            vo.setFaultType(d.getFaultType());
            vo.setSummary(d.getContent() != null
                ? d.getContent().substring(0, Math.min(120, d.getContent().length())) : "");
            vo.setCreateTime(d.getCreateTime() != null ? d.getCreateTime().toString() : null);
            return vo;
        }).collect(Collectors.toList());
    }
}
