# AI 预审功能 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在案例审核流程中增加 AI 预审环节，管理员需逐条回应 AI 标记的问题后才能提交最终审核。

**Architecture:** 后端新增 `case_ai_review` 表 + `AiReviewService` 异步执行 AI 审核（质量评估 + RAG 一致性检查）；前端新增 `AiReviewPanel.vue` 组件展示问题列表并支持逐条回应。

**Tech Stack:** Spring Boot 3.3 + MyBatis-Plus + Spring AI (DeepSeek) + Vue 3 + Element Plus

---

### Task 1: 数据库变更 — repair_case 加字段 + 建新表

**Files:**
- Modify: `repair-backend/src/main/resources/repair_db.sql`
- Execute on dev DB

- [ ] **Step 1: 编写 SQL 变更脚本**

```sql
-- repair_case 新增 ai_review_status 字段
ALTER TABLE repair_case
  ADD COLUMN ai_review_status TINYINT DEFAULT 0
  COMMENT 'AI审核状态: 0未审核/1审核中/2审核完成/3审核失败';

-- 新建 case_ai_review 表
CREATE TABLE IF NOT EXISTS case_ai_review (
  id               BIGINT PRIMARY KEY AUTO_INCREMENT,
  case_id          BIGINT NOT NULL COMMENT '关联案例ID',
  review_type      VARCHAR(20) NOT NULL COMMENT '审核类型: quality/consistency',
  field_name       VARCHAR(50) COMMENT '问题字段',
  issue_desc       TEXT NOT NULL COMMENT 'AI发现的问题描述',
  suggestion       TEXT COMMENT 'AI建议的修改方向',
  reference_source VARCHAR(255) COMMENT '知识库参考来源',
  admin_response   VARCHAR(500) COMMENT '管理员回应内容',
  response_status  TINYINT DEFAULT 0 COMMENT '回应状态: 0待回应/1已采纳/2已驳回',
  create_time      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_case_id (case_id),
  KEY idx_review_type (review_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='案例AI审核明细';
```

- [ ] **Step 2: 在 repair_db.sql 文件末尾追加以上建表语句**

- [ ] **Step 3: 执行 SQL**

```bash
mysql -u root -p repair_db < repair-backend/src/main/resources/ai_review_schema.sql
```

---

### Task 2: 后端 — CaseAiReview 实体 + Mapper

**Files:**
- Create: `repair-backend/src/main/java/com/repair/modules/repaircase/entity/CaseAiReview.java`
- Create: `repair-backend/src/main/java/com/repair/modules/repaircase/mapper/CaseAiReviewMapper.java`

- [ ] **Step 1: 创建 CaseAiReview 实体**

```java
package com.repair.modules.repaircase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("case_ai_review")
public class CaseAiReview {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long caseId;

    private String reviewType;

    private String fieldName;

    private String issueDesc;

    private String suggestion;

    private String referenceSource;

    private String adminResponse;

    private Integer responseStatus;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
```

- [ ] **Step 2: 创建 Mapper**

```java
package com.repair.modules.repaircase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.modules.repaircase.entity.CaseAiReview;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CaseAiReviewMapper extends BaseMapper<CaseAiReview> {
}
```

---

### Task 3: 后端 — DTO/VO 类

**Files:**
- Create: `repair-backend/src/main/java/com/repair/modules/repaircase/dto/AiReviewItemVO.java`
- Create: `repair-backend/src/main/java/com/repair/modules/repaircase/dto/AiReviewRespondRequest.java`
- Create: `repair-backend/src/main/java/com/repair/modules/repaircase/dto/CaseAiReviewVO.java`
- Modify: `repair-backend/src/main/java/com/repair/modules/repaircase/dto/CaseVO.java`
- Modify: `repair-backend/src/main/java/com/repair/modules/repaircase/dto/CaseSubmitVO.java`

- [ ] **Step 1: 创建 AiReviewItemVO**

```java
package com.repair.modules.repaircase.dto;

import lombok.Data;

@Data
public class AiReviewItemVO {
    private Long id;
    private String reviewType;
    private String fieldName;
    private String issueDesc;
    private String suggestion;
    private String referenceSource;
    private String adminResponse;
    private Integer responseStatus;
}
```

- [ ] **Step 2: 创建 AiReviewRespondRequest**

```java
package com.repair.modules.repaircase.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AiReviewRespondRequest {
    @NotNull(message = "审核项ID不能为空")
    private Long itemId;

    @NotNull(message = "回应状态不能为空")
    private Integer responseStatus; // 1已采纳/2已驳回

    private String adminResponse;   // 管理员回应内容
}
```

- [ ] **Step 3: 创建 CaseAiReviewVO**

```java
package com.repair.modules.repaircase.dto;

import lombok.Data;
import java.util.List;

@Data
public class CaseAiReviewVO {
    private Integer aiReviewStatus;
    private String aiReviewStatusName;
    private List<AiReviewItemVO> items;
}
```

- [ ] **Step 4: 修改 CaseVO — 新增 aiReviewStatus 和 aiReviewStatusName**

在 `CaseVO.java` 中新增字段：

```java
// 新增字段
private Integer aiReviewStatus;
private String aiReviewStatusName;
```

- [ ] **Step 5: 修改 CaseSubmitVO — 新增 aiReviewStatus**

```java
// 新增字段
private Integer aiReviewStatus;
```

---

### Task 4: 后端 — RepairCase 实体加 aiReviewStatus 字段

**Files:**
- Modify: `repair-backend/src/main/java/com/repair/modules/repaircase/entity/RepairCase.java`

- [ ] **Step 1: 新增 aiReviewStatus 字段**

在 `reviewTime` 字段后面添加：

```java
/** AI审核状态: 0未审核/1审核中/2审核完成/3审核失败 */
private Integer aiReviewStatus;
```

---

### Task 5: 后端 — AiReviewService 核心 AI 审核逻辑

**Files:**
- Create: `repair-backend/src/main/java/com/repair/modules/repaircase/service/AiReviewService.java`

- [ ] **Step 1: 创建 AiReviewService**

```java
package com.repair.modules.repaircase.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.ai.PromptTemplates;
import com.repair.ai.RagService;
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
import com.repair.security.SecurityUtils;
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

    // AI 审核状态常量
    public static final int STATUS_NONE = 0;
    public static final int STATUS_IN_PROGRESS = 1;
    public static final int STATUS_COMPLETED = 2;
    public static final int STATUS_FAILED = 3;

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

        // 标记 AI 审核中
        rc.setAiReviewStatus(STATUS_IN_PROGRESS);
        repairCaseMapper.updateById(rc);

        try {
            List<CaseAiReview> issues = new ArrayList<>();

            // 第一步：质量评估
            try {
                List<CaseAiReview> qualityIssues = doQualityCheck(rc);
                issues.addAll(qualityIssues);
            } catch (Exception e) {
                log.error("AI质量评估失败 caseId={}", caseId, e);
            }

            // 第二步：知识库一致性检查
            try {
                List<CaseAiReview> consistencyIssues = doConsistencyCheck(rc);
                issues.addAll(consistencyIssues);
            } catch (Exception e) {
                log.error("AI一致性检查失败 caseId={}", caseId, e);
            }

            // 写入审核结果
            if (!issues.isEmpty()) {
                for (CaseAiReview item : issues) {
                    item.setCaseId(caseId);
                    caseAiReviewMapper.insert(item);
                }
            }

            // 更新状态
            rc.setAiReviewStatus(STATUS_COMPLETED);
            repairCaseMapper.updateById(rc);
            log.info("AI审核完成 caseId={}, 发现{}个问题", caseId, issues.size());

        } catch (Exception e) {
            log.error("AI审核异常 caseId={}", caseId, e);
            rc.setAiReviewStatus(STATUS_FAILED);
            repairCaseMapper.updateById(rc);
        }
    }

    /**
     * 质量评估：检查各字段完整性和规范性
     */
    private List<CaseAiReview> doQualityCheck(RepairCase rc) {
        List<CaseAiReview> issues = new ArrayList<>();

        // 标题检查
        if (rc.getTitle() == null || rc.getTitle().length() < 5) {
            CaseAiReview item = new CaseAiReview();
            item.setReviewType("quality");
            item.setFieldName("title");
            item.setIssueDesc("案例标题过短或为空，应包含设备型号和故障名称");
            item.setSuggestion("例如：'XX型压缩机轴承异响维修案例'");
            issues.add(item);
        }

        // 故障描述检查
        if (rc.getFaultDesc() == null || rc.getFaultDesc().length() < 20) {
            CaseAiReview item = new CaseAiReview();
            item.setReviewType("quality");
            item.setFieldName("fault_desc");
            item.setIssueDesc("故障现象描述过于简略，缺少工况、参数等细节");
            item.setSuggestion("建议按'运行时间 + 异常表现 + 检测参数'的结构补充描述");
            issues.add(item);
        }

        // 原因分析检查
        if (rc.getCauseAnalysis() == null || rc.getCauseAnalysis().length() < 20) {
            CaseAiReview item = new CaseAiReview();
            item.setReviewType("quality");
            item.setFieldName("cause_analysis");
            item.setIssueDesc("原因分析不完整，缺少技术逻辑推理");
            item.setSuggestion("建议从故障机理角度分析根本原因，可参考知识库中的相关案例");
            issues.add(item);
        }

        // 解决方案检查
        if (rc.getSolution() == null || rc.getSolution().length() < 30) {
            CaseAiReview item = new CaseAiReview();
            item.setReviewType("quality");
            item.setFieldName("solution");
            item.setIssueDesc("处理措施过于简略，缺少可操作的步骤");
            item.setSuggestion("建议按编号列出具体操作步骤，包括工具、参数和注意事项");
            issues.add(item);
        }

        // 经验总结检查
        if (rc.getExperience() == null || rc.getExperience().length() < 10) {
            CaseAiReview item = new CaseAiReview();
            item.setReviewType("quality");
            item.setFieldName("experience");
            item.setIssueDesc("经验总结为空或过于简略");
            item.setSuggestion("建议补充维修过程中的关键教训或避坑要点");
            issues.add(item);
        }

        return issues;
    }

    /**
     * 知识库一致性检查：使用 AI 对比案例与知识库内容
     */
    private List<CaseAiReview> doConsistencyCheck(RepairCase rc) {
        // 按设备型号 + 故障类型检索知识库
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

        // 交给 AI 做判断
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
            rc.getDeviceModel(), rc.getFaultType(),
            rc.getFaultDesc(), rc.getCauseAnalysis(),
            rc.getSolution(), rc.getExperience() != null ? rc.getExperience() : "",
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
            // 解析失败不阻塞整体审核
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
     * 验证是否所有 AI 审核项都已回应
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
```

---

### Task 6: 后端 — 修改 RepairCaseService

**Files:**
- Modify: `repair-backend/src/main/java/com/repair/modules/repaircase/service/RepairCaseService.java`

- [ ] **Step 1: 注入 AiReviewService**

在类字段区域新增：

```java
private final AiReviewService aiReviewService;
```

- [ ] **Step 2: 修改 submitCase — 提交后触发 AI 审核**

在 `submitCase` 方法的 `return toVO(rc)` 之前，在 `@Transactional` 方法内无法直接调用 `@Async` 方法（事务提交后才触发异步），因此需要提取逻辑：

```java
public CaseVO submitCase(CaseRequest request) {
    // ... 原有代码 ...
    rc.setAiReviewStatus(0); // 初始未审核
    // ... 原有插入代码 ...
    
    // 事务提交后异步触发 AI 审核
    CaseVO vo = toVO(rc);
    final Long newId = rc.getId();
    // 使用 TransactionSynchronization 在提交后执行
    org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
        new org.springframework.transaction.support.TransactionSynchronization() {
            @Override
            public void afterCommit() {
                aiReviewService.startAiReview(newId);
            }
        }
    );
    
    return vo;
}
```

- [ ] **Step 3: 修改 reviewCase — 增加前置校验**

在 `reviewCase` 方法开头，校验 AI 审核状态：

```java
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

    // ... 原有审核逻辑 ...
}
```

- [ ] **Step 4: 修改 toVO 方法 — 填充 aiReviewStatus**

在 `toVO` 方法中增加：

```java
vo.setAiReviewStatus(rc.getAiReviewStatus());
vo.setAiReviewStatusName(rc.getAiReviewStatus() != null
    ? getCaseAiReviewStatusName(rc.getAiReviewStatus()) : null);
```

新增辅助方法：

```java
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
```

---

### Task 7: 后端 — 修改 RepairCaseController 新增端点

**Files:**
- Modify: `repair-backend/src/main/java/com/repair/modules/repaircase/controller/RepairCaseController.java`

- [ ] **Step 1: 注入 AiReviewService**

```java
private final AiReviewService aiReviewService;
```

- [ ] **Step 2: 新增 GET /api/case/{id}/ai-review**

```java
@GetMapping("/api/case/{id}/ai-review")
public Result<CaseAiReviewVO> getAiReview(@PathVariable Long id) {
    return Result.success(aiReviewService.getAiReview(id));
}
```

- [ ] **Step 3: 新增 PUT /api/case/{id}/ai-review/respond**

```java
@PutMapping("/api/case/{id}/ai-review/respond")
@PreAuthorize("hasAnyRole('班组长','管理员')")
public Result<Void> respondAiReview(@PathVariable Long id,
                                     @Valid @RequestBody AiReviewRespondRequest request) {
    aiReviewService.respond(id, request);
    return Result.success();
}
```

- [ ] **Step 4: 添加新 import 语句**

```java
import com.repair.modules.repaircase.dto.AiReviewRespondRequest;
import com.repair.modules.repaircase.dto.CaseAiReviewVO;
import jakarta.validation.Valid;
```

---

### Task 8: 后端 — 启用 @Async

**Files:**
- Modify or verify: `repair-backend/src/main/java/com/repair/config/` — 检查是否有异步配置

- [ ] **Step 1: 创建或修改异步配置**

在 `repair-backend/src/main/java/com/repair/config/` 下创建 `AsyncConfig.java`：

```java
package com.repair.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@EnableAsync
public class AsyncConfig {
}
```

- [ ] **Step 2: 在 RepairApplication 上确认 @EnableAsync 可用**

如果没有 `@EnableAsync`，则添加。如果已有 `AsyncConfig` 则跳过。

---

### Task 9: 前端 — 在 API 层新增审核接口

**Files:**
- Modify: `repair-knowledge-web/src/api/knowledgebase.js`

- [ ] **Step 1: 新增 AI 审核相关 API 函数**

```javascript
// AI 审核
export function getAiReview(caseId) {
  return request({ url: `/case/${caseId}/ai-review`, method: 'get' })
}

export function respondAiReview(caseId, data) {
  return request({ url: `/case/${caseId}/ai-review/respond`, method: 'put', data })
}
```

---

### Task 10: 前端 — 创建 AiReviewPanel.vue 组件

**Files:**
- Create: `repair-knowledge-web/src/components/review/AiReviewPanel.vue`

- [ ] **Step 1: 创建组件**

```vue
<template>
  <div class="ai-review-panel">
    <!-- AI审核中 -->
    <el-alert v-if="status === 1" type="info" :closable="false" show-icon>
      <template #title>
        <div class="loading-title">
          <el-icon class="is-loading"><Refresh /></el-icon>
          <span>AI 正在审核中，请稍候...</span>
        </div>
      </template>
    </el-alert>

    <!-- AI审核失败 -->
    <el-alert v-else-if="status === 3" type="warning" :closable="false" show-icon>
      <template #title>
        <span>AI 审核服务暂时不可用，您可以直接进行人工审核</span>
      </template>
    </el-alert>

    <!-- AI审核完成 -->
    <div v-else-if="status === 2" class="review-report">
      <div class="report-header">
        <el-icon color="#00d4ff"><Monitor /></el-icon>
        <span class="report-title">AI 审核报告</span>
        <el-tag v-if="items.length === 0" type="success" size="small">未发现问题</el-tag>
        <el-tag v-else type="warning" size="small">发现 {{ items.length }} 个问题</el-tag>
      </div>

      <div v-if="items.length === 0" class="no-issues">
        <el-empty :image-size="80" description="AI 审核通过，未发现问题" />
      </div>

      <div v-else class="issues-list">
        <div v-for="item in items" :key="item.id" class="issue-item">
          <div class="issue-header">
            <el-tag :type="item.reviewType === 'quality' ? 'primary' : 'warning'" size="small" class="issue-tag">
              {{ item.reviewType === 'quality' ? '质量评估' : '一致性检查' }}
            </el-tag>
            <span class="field-name">{{ fieldLabel(item.fieldName) }}</span>
            <el-tag v-if="item.responseStatus === 1" type="success" size="small">已采纳</el-tag>
            <el-tag v-else-if="item.responseStatus === 2" type="info" size="small">已驳回</el-tag>
            <el-tag v-else type="danger" size="small">待回应</el-tag>
          </div>

          <div class="issue-body">
            <div class="issue-desc">{{ item.issueDesc }}</div>
            <div v-if="item.suggestion" class="issue-suggestion">
              <el-icon><ChatLineSquare /></el-icon> AI建议：{{ item.suggestion }}
            </div>
            <div v-if="item.referenceSource" class="issue-source">
              <el-icon><Document /></el-icon> 参考：{{ item.referenceSource }}
            </div>
          </div>

          <div v-if="item.responseStatus === 0" class="response-area">
            <el-input
              v-model="responses[item.id]"
              placeholder="请输入你的回应..."
              size="small"
              class="response-input"
            />
            <el-button size="small" type="success" :loading="loadingIds.has(item.id)" @click="handleRespond(item.id, 1)">
              已采纳
            </el-button>
            <el-button size="small" type="info" :loading="loadingIds.has(item.id)" @click="handleRespond(item.id, 2)">
              已驳回
            </el-button>
          </div>
        </div>

        <div v-if="allResponded" class="review-ready">
          <el-alert type="success" :closable="false" show-icon>
            <template #title>所有 AI 问题已回应，可以提交最终审核</template>
          </el-alert>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Monitor, ChatLineSquare, Document } from '@element-plus/icons-vue'
import { getAiReview, respondAiReview } from '@/api/knowledgebase'

const props = defineProps({
  caseId: { type: Number, required: true }
})

const emit = defineEmits(['review-complete'])

const status = ref(0)
const items = ref([])
const responses = ref({})
const loadingIds = ref(new Set())

const allResponded = computed(() => {
  return items.value.length > 0 && items.value.every(i => i.responseStatus !== 0)
})

function fieldLabel(field) {
  const map = {
    title: '案例标题',
    fault_desc: '故障描述',
    cause_analysis: '原因分析',
    solution: '处理措施',
    experience: '经验总结'
  }
  return map[field] || field
}

async function loadData() {
  try {
    const res = await getAiReview(props.caseId)
    status.value = res.data.aiReviewStatus
    items.value = res.data.items || []
    // 初始化回应内容
    items.value.forEach(item => {
      if (item.adminResponse) {
        responses.value[item.id] = item.adminResponse
      }
    })
  } catch {
    // 静默处理
  }
}

async function handleRespond(itemId, responseStatus) {
  const responseText = (responses.value[itemId] || '').trim()
  if (!responseText) {
    ElMessage.warning('请输入回应内容')
    return
  }

  loadingIds.value = new Set([...loadingIds.value, itemId])
  try {
    await respondAiReview(props.caseId, {
      itemId,
      responseStatus,
      adminResponse: responseText
    })
    ElMessage.success(responseStatus === 1 ? '已采纳' : '已驳回')
    // 更新本地状态
    const item = items.value.find(i => i.id === itemId)
    if (item) {
      item.responseStatus = responseStatus
      item.adminResponse = responseText
    }
    // 检查是否全部回应
    if (allResponded.value) {
      emit('review-complete')
    }
  } catch {
    ElMessage.error('操作失败')
  } finally {
    loadingIds.value = new Set([...loadingIds.value].filter(id => id !== itemId))
  }
}

watch(() => props.caseId, () => {
  if (props.caseId) loadData()
}, { immediate: true })
</script>

<style scoped>
.ai-review-panel {
  margin-bottom: 20px;
}
.loading-title {
  display: flex;
  align-items: center;
  gap: 8px;
}
.review-report {
  background: rgba(0,212,255,0.03);
  border: 1px solid rgba(0,212,255,0.1);
  border-radius: 8px;
  padding: 16px;
}
.report-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(0,212,255,0.08);
}
.report-title {
  font-size: 15px;
  font-weight: 600;
  color: #e2e8f0;
  flex: 1;
}
.no-issues {
  padding: 16px 0;
}
.issues-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.issue-item {
  background: rgba(0,0,0,0.15);
  border: 1px solid rgba(0,212,255,0.06);
  border-radius: 6px;
  padding: 12px;
}
.issue-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.issue-tag {
  font-size: 11px;
}
.field-name {
  font-size: 13px;
  color: #94a3b8;
  flex: 1;
}
.issue-body {
  margin-bottom: 8px;
}
.issue-desc {
  font-size: 14px;
  color: #cbd5e1;
  line-height: 1.6;
  margin-bottom: 4px;
}
.issue-suggestion, .issue-source {
  font-size: 12px;
  color: #64748b;
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 4px;
}
.response-area {
  display: flex;
  gap: 8px;
  align-items: center;
  padding-top: 8px;
  border-top: 1px solid rgba(0,212,255,0.06);
}
.response-input {
  flex: 1;
}
.review-ready {
  margin-top: 12px;
}
</style>
```

---

### Task 11: 前端 — 修改 AuditDetail.vue 集成 AI 审核

**Files:**
- Modify: `repair-knowledge-web/src/views/admin/AuditDetail.vue`

- [ ] **Step 1: 导入并插入 AiReviewPanel**

在 `<script setup>` 中添加：

```javascript
import AiReviewPanel from '@/components/review/AiReviewPanel.vue'
import { getAiReview, respondAiReview } from '@/api/knowledgebase'
import { getCaseDetail } from '@/api/knowledgebase'
```

在 `<template>` 中，案例信息区域下方插入：

```vue
<el-col :span="24">
  <AiReviewPanel :case-id="caseId" @review-complete="onAiReviewComplete" />
</el-col>
```

- [ ] **Step 2: 替换模拟数据为真实 API 调用**

修改 `script setup` 为真实接口调用：

```javascript
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CircleCheck, Close } from '@element-plus/icons-vue'
import AiReviewPanel from '@/components/review/AiReviewPanel.vue'
import { getCaseDetail } from '@/api/knowledgebase'
import { submitAudit } from '@/api/knowledgebase'

const route = useRoute()
const router = useRouter()
const caseId = Number(route.params.id)
const caseDetail = ref(null)
const reviewComment = ref('')
const submitting = ref(false)
const aiReviewCompleted = ref(false)

function onAiReviewComplete() {
  aiReviewCompleted.value = true
}

onMounted(async () => {
  try {
    const res = await getCaseDetail(caseId)
    caseDetail.value = res.data
  } catch {
    ElMessage.error('加载案例详情失败')
  }
})

async function doApprove() {
  submitting.value = true
  try {
    await submitAudit({ caseId, action: 1, remark: reviewComment.value })
    ElMessage.success('审核通过，案例已入库')
    router.push('/admin/audit')
  } catch {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

async function doReject() {
  submitting.value = true
  try {
    await submitAudit({ caseId, action: 2, remark: reviewComment.value })
    ElMessage.success('已驳回')
    router.push('/admin/audit')
  } catch {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}
```

修改模板中"审核通过"按钮的 `:disabled`：

```vue
<el-button type="success" ... :disabled="!reviewComment.trim() || !aiReviewCompleted">
```

---

### Task 12: 前端 — 修改 AuditManage.vue 增加 AI 审核状态列

**Files:**
- Modify: `repair-knowledge-web/src/views/admin/AuditManage.vue`

- [ ] **Step 1: 在表格中增加 AI 审核状态列**

在类型列后面增加：

```vue
<el-table-column label="AI审核" width="100">
  <template #default="{ row }">
    <el-tag v-if="row.aiReviewStatus === 1" type="info" size="small">审核中</el-tag>
    <el-tag v-else-if="row.aiReviewStatus === 2" type="success" size="small">已完成</el-tag>
    <el-tag v-else-if="row.aiReviewStatus === 3" type="danger" size="small">失败</el-tag>
    <span v-else style="color:#909399;font-size:12px">未审核</span>
  </template>
</el-table-column>
```

---

### Task 13: 集成验证

- [ ] **Step 1: 启动后端**

```bash
cd repair-backend && mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

- [ ] **Step 2: 启动前端**

```bash
cd repair-knowledge-web && npm run dev
```

- [ ] **Step 3: 测试流程**

1. 登录 admin 账号
2. 以检修员身份提交一个案例
3. 观察案例详情页出现"AI 正在审核中"
4. 等待几秒后刷新，看到 AI 审核报告（有问题项）
5. 逐条回应（输入内容 + 点已采纳/已驳回）
6. 全部回应后，确认审核通过按钮可点击
7. 点击审核通过，案例状态变为已通过
