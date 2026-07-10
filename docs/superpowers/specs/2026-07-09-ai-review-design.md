# AI 预审功能 — 设计文档

## 概述

维修案例提交后，AI 先进行自动审核（质量评估 + 知识库一致性检查），标记具体问题点；管理员必须逐条回应后方可进行最终审核。

## 背景

当前 `repair_case` 的审核流程只有人工环节（班组长/管理员），缺乏自动化质量把控。系统已有知识库（`knowledge_document`）和 Spring AI（DeepSeek）集成，具备 RAG 能力。

## 数据库变更

### repair_case 新增字段

```sql
ALTER TABLE repair_case
  ADD COLUMN ai_review_status TINYINT DEFAULT 0
  COMMENT 'AI审核状态: 0未审核/1审核中/2审核完成/3审核失败';
```

### 新建 case_ai_review 表

```sql
CREATE TABLE case_ai_review (
  id               BIGINT PRIMARY KEY AUTO_INCREMENT,
  case_id          BIGINT NOT NULL COMMENT '关联案例ID',
  review_type      VARCHAR(20) NOT NULL COMMENT '审核类型: quality(质量评估)/consistency(一致性检查)',
  field_name       VARCHAR(50) COMMENT '问题字段: title/fault_desc/cause_analysis/solution/experience',
  issue_desc       TEXT NOT NULL COMMENT 'AI发现的问题描述',
  suggestion       TEXT COMMENT 'AI建议的修改方向',
  reference_source VARCHAR(255) COMMENT '知识库参考来源(一致性检查时引用原文位置)',
  admin_response   VARCHAR(500) COMMENT '管理员回应内容',
  response_status  TINYINT DEFAULT 0 COMMENT '回应状态: 0待回应/1已采纳/2已驳回',
  create_time      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_case_id (case_id),
  KEY idx_review_type (review_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='案例AI审核明细';
```

**设计说明：**
- `review_type` 区分两类审核，方便后期统计 AI 准确率
- `field_name` 标记具体哪个字段有问题，前端可高亮定位
- `reference_source` 仅一致性检查时使用，记录知识库原文出处
- `response_status` 控制逐条回应状态，全部回应后才允许提交最终审核

## 后端设计

### 新增文件

| 文件 | 说明 |
|------|------|
| `entity/CaseAiReview.java` | 实体类 |
| `mapper/CaseAiReviewMapper.java` | MyBatis-Plus Mapper |
| `service/AiReviewService.java` | AI 审核核心逻辑 |
| `dto/AiReviewItemVO.java` | 审核问题项 VO |
| `dto/AiReviewRespondRequest.java` | 逐条回应请求体 |
| `dto/CaseAiReviewVO.java` | 审核报告整体 VO |

### 新增/修改 API

**GET `/api/case/{id}/ai-review`** — 获取 AI 审核报告
- 返回 `CaseAiReviewVO { aiReviewStatus, items: AiReviewItemVO[] }`
- `AiReviewItemVO { id, reviewType, fieldName, issueDesc, suggestion, referenceSource, adminResponse, responseStatus }`

**PUT `/api/case/{id}/ai-review/respond`** — 逐条回应
```json
{
  "itemId": 1,
  "responseStatus": 1,
  "adminResponse": "已补充发动机型号参数"
}
```
- 校验：只有班组长/管理员可操作
- 校验：案例状态必须为"待审核"

**PUT `/api/case/{id}/review`（修改）** — 提交最终审核
- 增加前置校验：`ai_review_status != 2` 时拒绝（AI 未完成审核）
- 增加前置校验：存在 `response_status=0` 的项时拒绝（问题未全部回应）

### AI 审核逻辑（AiReviewService）

#### 触发时机
案例提交 `POST /api/case` 后，异步触发（`@Async` + `@EventListener` 或 `ThreadPoolTaskExecutor`）

#### 第一步：质量评估

```java
// 伪代码
String qualityPrompt = """
你是一个维修案例质量审核专家。检查以下案例各字段的完整性和规范性：

案例标题: %s
故障描述: %s
原因分析: %s
解决方案: %s
经验总结: %s

请逐字段检查，输出格式如下（JSON数组）：
[
  {
    "fieldName": "fault_desc",
    "issueDesc": "问题描述",
    "suggestion": "修改建议"
  }
]
如果没有问题则返回空数组。
""";
```

#### 第二步：知识库一致性检查（RAG）

```java
// 伪代码
// 1. 按 device_model + fault_type 检索 knowledge_document
List<KnowledgeDocument> docs = knowledgeDocumentMapper.searchByDevice(
    caseRequest.getDeviceModel(), caseRequest.getFaultType());

// 2. 构建 prompt，让 AI 对比案例与知识库
String consistencyPrompt = """
你是一个维修技术专家。对比以下案例与知识库标准维修方案，标记不一致之处。

案例维修方案: %s
知识库标准方案: %s

输出格式同上。只在确实不一致时标记，不要过度敏感。
""";
```

**Spring AI 调用**（复用现有配置）：
```java
ChatClient chatClient = ChatClient.builder(openAiChatModel).build();
String result = chatClient.prompt().user(prompt).call().content();
// 解析 JSON 数组
```

#### 结果写入
- AI 审核发现问题 → 逐条写入 `case_ai_review`，设置 `ai_review_status=2`
- AI 未发现问题 → `ai_review_status=2`，`case_ai_review` 表无数据

#### 异常处理
- AI 调用失败 → 记录日志，`ai_review_status=3`
- 不阻塞案例提交，管理员可正常进行人工审核

## 前端设计

### 新增组件

**`components/review/AiReviewPanel.vue`**

```
Props:
  caseId: Number
  visible: Boolean

Emits:
  review-complete — 所有问题回应完毕

功能:
  1. 加载时调用 GET /api/case/{id}/ai-review
  2. ai_review_status=1 → 显示"AI 审核中"骨架屏
  3. ai_review_status=2 → 展示问题列表
  4. 每行: 类型标签 + 字段名 + 问题描述 + 回应区
  5. 回应区: textarea + 已采纳/已驳回按钮
  6. 全部回应后 emit review-complete
```

### 修改页面

**`AuditDetail.vue`（或 `AuditManage.vue`）**
- 案例信息区下方插入 `<AiReviewPanel>` 组件
- 接收到 `review-complete` 事件后，启用最终审核按钮
- 案例列表增加 `ai_review_status` 列，显示"AI审核中" / "AI已审核" 标签

### 交互状态

| ai_review_status | 页面表现 |
|-----------------|---------|
| 0 未审核 | 不显示 AI 审核区，人工审核正常操作 |
| 1 审核中 | 显示骨架屏 + "AI正在审核中..." |
| 2 审核完成 | 显示问题列表；0个问题则显示"AI审核通过，无问题" |
| 3 审核失败 | 显示"AI审核服务异常" + 可手动继续人工审核 |

## 数据流

```
[用户提交案例]
    │
    ▼
POST /api/case
    ├─ case.status = 1 (待审核)
    ├─ case.ai_review_status = 1 (审核中)
    └─ 异步: AiReviewService.review(caseId)
              │
              ├─ 质量评估 ──→ AI prompt → 解析结果
              ├─ 一致性检查 ──→ 检索知识库 → AI prompt → 解析结果
              │
              └─ 写入 case_ai_review → ai_review_status = 2

[管理员打开审核页]
    │
    ▼
GET /api/case/{id}/ai-review → 渲染问题列表
    │
    ▼
逐条回应 → PUT /api/case/{id}/ai-review/respond
    │
    ▼
全部回应完毕 → PUT /api/case/{id}/review → 审核完成
```

## 边界情况

| 场景 | 处理方式 |
|------|---------|
| AI 审核失败（超时/报错） | `ai_review_status=3`，不阻塞人工审核 |
| 案例已有人工审核通过 | AI 不再触发审核 |
| AI 审核中用户再次提交 | 视为新版本，取消旧审核任务重新触发 |
| 知识库无相关文档 | 一致性检查跳过，仅做质量评估 |
| AI 返回格式异常 | 解析失败时标记审核失败，留日志排查 |

## 未纳入范围

- 知识库文档发布审核的 AI 预审（当前仅针对维修案例）
- 多轮 AI 审核对话（当前只做一次预审）
- AI 自动修正案例内容（当前只标记问题，不自动修改）
