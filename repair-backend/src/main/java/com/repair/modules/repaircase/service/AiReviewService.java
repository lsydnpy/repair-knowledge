package com.repair.modules.repaircase.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.common.BusinessException;
import com.repair.modules.repaircase.dto.AiReviewItemVO;
import com.repair.modules.repaircase.dto.AiReviewRespondRequest;
import com.repair.modules.repaircase.dto.CaseAiReviewVO;
import com.repair.modules.repaircase.entity.CaseAiReview;
import com.repair.modules.repaircase.entity.RepairCase;
import com.repair.modules.repaircase.mapper.CaseAiReviewMapper;
import com.repair.modules.repaircase.mapper.RepairCaseMapper;
import com.repair.modules.knowledge.entity.KnowledgeDocument;
import com.repair.modules.knowledge.mapper.KnowledgeDocumentMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiReviewService {

    private final RepairCaseMapper repairCaseMapper;
    private final CaseAiReviewMapper caseAiReviewMapper;
    private final KnowledgeDocumentMapper knowledgeDocumentMapper;
    private final ChatClient.Builder chatClientBuilder;
    private final ObjectMapper objectMapper;

    /**
     * 异步执行 AI 审核
     */
    @Async
    public void startAiReview(Long caseId) {
        RepairCase rc = repairCaseMapper.selectById(caseId);
        if (rc == null) {
            log.warn("AI审核失败：案例 {} 不存在", caseId);
            return;
        }

        rc.setAiReviewStatus(1);
        repairCaseMapper.updateById(rc);

        try {
            List<CaseAiReview> issues = new ArrayList<>();

            // 第一步：质量评估（本地规则检查）
            try {
                List<CaseAiReview> qualityIssues = doQualityCheck(rc);
                issues.addAll(qualityIssues);
            } catch (Exception e) {
                log.error("AI质量评估失败 caseId={}", caseId, e);
            }

            // 第二步：知识库一致性检查（调用 AI）
            try {
                List<CaseAiReview> consistencyIssues = doConsistencyCheck(rc);
                issues.addAll(consistencyIssues);
            } catch (Exception e) {
                log.error("AI一致性检查失败 caseId={}", caseId, e);
            }

            for (CaseAiReview item : issues) {
                item.setCaseId(caseId);
                caseAiReviewMapper.insert(item);
            }

            rc.setAiReviewStatus(2);
            repairCaseMapper.updateById(rc);
            log.info("AI审核完成 caseId={}, 发现{}个问题", caseId, issues.size());

        } catch (Exception e) {
            log.error("AI审核异常 caseId={}", caseId, e);
            rc.setAiReviewStatus(3);
            repairCaseMapper.updateById(rc);
        }
    }

    /**
     * 质量评估：检查各字段完整性和规范性
     */
    private List<CaseAiReview> doQualityCheck(RepairCase rc) {
        List<CaseAiReview> issues = new ArrayList<>();

        if (rc.getTitle() == null || rc.getTitle().length() < 5) {
            issues.add(createQualityItem("title", "案例标题过短或为空", "例如：'XX型压缩机轴承异响维修案例'"));
        }
        if (rc.getFaultDesc() == null || rc.getFaultDesc().length() < 20) {
            issues.add(createQualityItem("fault_desc", "故障现象描述过于简略，缺少工况、参数等细节", "建议按'运行时间 + 异常表现 + 检测参数'的结构补充描述"));
        }
        if (rc.getCauseAnalysis() == null || rc.getCauseAnalysis().length() < 20) {
            issues.add(createQualityItem("cause_analysis", "原因分析不完整，缺少技术逻辑推理", "建议从故障机理角度分析根本原因"));
        }
        if (rc.getSolution() == null || rc.getSolution().length() < 30) {
            issues.add(createQualityItem("solution", "处理措施过于简略，缺少可操作的步骤", "建议按编号列出具体操作步骤，包括工具、参数和注意事项"));
        }
        if (rc.getExperience() == null || rc.getExperience().length() < 10) {
            issues.add(createQualityItem("experience", "经验总结为空或过于简略", "建议补充维修过程中的关键教训或避坑要点"));
        }

        return issues;
    }

    private CaseAiReview createQualityItem(String fieldName, String issueDesc, String suggestion) {
        CaseAiReview item = new CaseAiReview();
        item.setReviewType("quality");
        item.setFieldName(fieldName);
        item.setIssueDesc(issueDesc);
        item.setSuggestion(suggestion);
        return item;
    }

    /**
     * 知识库一致性检查：调用 AI 对比案例与知识库
     */
    private List<CaseAiReview> doConsistencyCheck(RepairCase rc) {
        List<KnowledgeDocument> docs = knowledgeDocumentMapper.selectList(
            new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getStatus, 1)
                .and(w -> {
                    if (rc.getDeviceModel() != null) {
                        w.eq(KnowledgeDocument::getDeviceModel, rc.getDeviceModel());
                    }
                    if (rc.getFaultType() != null) {
                        w.or().eq(KnowledgeDocument::getFaultType, rc.getFaultType());
                    }
                })
                .last("LIMIT 5")
        );

        if (docs.isEmpty()) {
            log.info("知识库无相关文档，跳过一致性检查 caseId={}", rc.getId());
            return new ArrayList<>();
        }

        String knowledgeContext = docs.stream()
            .map(doc -> "【" + doc.getTitle() + "】\n" + doc.getContent())
            .collect(Collectors.joining("\n\n---\n\n"));

        String prompt = String.format("""
            你是一个维修技术专家。对比以下【案例内容】与【知识库标准方案】，找出不一致或错误的地方。

            只关注技术内容是否准确、步骤是否规范、参数是否合理。
            如果某个字段完全一致或知识库中没有对应信息，不要标记。

            【案例内容】
            设备型号：%s
            故障类型：%s
            故障描述：%s
            原因分析：%s
            处理措施：%s
            经验总结：%s

            【知识库标准方案】
            %s

            请按JSON数组格式输出（不要其它内容），如果没问题则返回空数组：
            [
              {
                "fieldName": "solution",
                "issueDesc": "问题描述",
                "suggestion": "修改建议",
                "referenceSource": "参考文档标题"
              }
            ]
            """,
            rc.getDeviceModel() != null ? rc.getDeviceModel() : "",
            rc.getFaultType() != null ? rc.getFaultType() : "",
            rc.getFaultDesc() != null ? rc.getFaultDesc() : "",
            rc.getCauseAnalysis() != null ? rc.getCauseAnalysis() : "",
            rc.getSolution() != null ? rc.getSolution() : "",
            rc.getExperience() != null ? rc.getExperience() : "",
            knowledgeContext
        );

        List<CaseAiReview> issues = new ArrayList<>();
        try {
            ChatClient chatClient = chatClientBuilder.build();
            String result = chatClient.prompt().user(prompt).call().content();

            List<Map<String, String>> aiItems = objectMapper.readValue(
                result, new TypeReference<List<Map<String, String>>>() {}
            );

            for (Map<String, String> item : aiItems) {
                CaseAiReview review = new CaseAiReview();
                review.setReviewType("consistency");
                review.setFieldName(item.get("fieldName"));
                review.setIssueDesc(item.get("issueDesc"));
                review.setSuggestion(item.get("suggestion"));
                review.setReferenceSource(item.get("referenceSource"));
                issues.add(review);
            }
        } catch (Exception e) {
            log.warn("AI一致性检查解析失败 caseId={}", rc.getId(), e);
        }

        return issues;
    }

    /**
     * 获取 AI 审核报告
     */
    public CaseAiReviewVO getAiReview(Long caseId) {
        RepairCase rc = repairCaseMapper.selectById(caseId);
        if (rc == null) throw new BusinessException(404, "案例不存在");

        List<CaseAiReview> items = caseAiReviewMapper.selectList(
            new LambdaQueryWrapper<CaseAiReview>()
                .eq(CaseAiReview::getCaseId, caseId)
                .orderByAsc(CaseAiReview::getCreateTime)
        );

        CaseAiReviewVO vo = new CaseAiReviewVO();
        vo.setAiReviewStatus(rc.getAiReviewStatus());
        vo.setAiReviewStatusName(getAiReviewStatusName(rc.getAiReviewStatus()));

        List<AiReviewItemVO> itemVOs = items.stream().map(item -> {
            AiReviewItemVO i = new AiReviewItemVO();
            i.setId(item.getId());
            i.setReviewType(item.getReviewType());
            i.setFieldName(item.getFieldName());
            i.setIssueDesc(item.getIssueDesc());
            i.setSuggestion(item.getSuggestion());
            i.setReferenceSource(item.getReferenceSource());
            i.setAdminResponse(item.getAdminResponse());
            i.setResponseStatus(item.getResponseStatus());
            return i;
        }).collect(Collectors.toList());

        vo.setItems(itemVOs);
        return vo;
    }

    /**
     * 管理员逐条回应
     */
    @Transactional
    public void respond(Long caseId, AiReviewRespondRequest request) {
        CaseAiReview item = caseAiReviewMapper.selectById(request.getItemId());
        if (item == null) throw new BusinessException(404, "审核项不存在");
        if (!item.getCaseId().equals(caseId)) throw new BusinessException("审核项不属于该案例");

        item.setAdminResponse(request.getAdminResponse());
        item.setResponseStatus(request.getResponseStatus());
        caseAiReviewMapper.updateById(item);
    }

    /**
     * 检查是否还有未回应的审核项
     */
    public boolean hasUnrespondedItems(Long caseId) {
        Long count = caseAiReviewMapper.selectCount(
            new LambdaQueryWrapper<CaseAiReview>()
                .eq(CaseAiReview::getCaseId, caseId)
                .eq(CaseAiReview::getResponseStatus, 0)
        );
        return count > 0;
    }

    private String getAiReviewStatusName(Integer status) {
        if (status == null) return "未审核";
        return switch (status) {
            case 0 -> "未审核";
            case 1 -> "AI审核中";
            case 2 -> "AI审核完成";
            case 3 -> "AI审核失败";
            default -> "未知";
        };
    }
}
