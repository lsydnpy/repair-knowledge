# 智能检修增强功能 — 设计文档

## 概述

在现有维修知识管理系统基础上，新增 4 个 AI 驱动的智能功能，覆盖"诊断→评分→方案→推荐"完整链路：

| # | 功能 | 类别 | 依赖 |
|---|------|------|------|
| 1 | 拍照识故障 | 多模态诊断 | GLM-4V 视觉模型 |
| 3 | 设备健康评分仪表盘 | 数据驱动预防 | 新建 device 表 |
| 4 | 检修方案一键生成(增强) | AI+模板 | 已有骨架，接真实 AI + PDF |
| 6 | 智能推荐 | 历史匹配 | 已有 repair_case/plan 表 |

**技术栈补充：** Spring Boot 3.3 + MyBatis-Plus + GLM-4V(多模态) + DeepSeek(文本) + ECharts + iText(PDF)

---

## 数据库变更

### 1. diagnosis_record 表 — 拍照诊断记录

```sql
CREATE TABLE diagnosis_record (
  id                BIGINT PRIMARY KEY AUTO_INCREMENT,
  device_model      VARCHAR(100) COMMENT '设备型号(选填)',
  image_urls        TEXT NOT NULL COMMENT '图片URL列表(JSON数组)',
  fault_type        VARCHAR(100) COMMENT 'AI识别的故障类型',
  confidence        DECIMAL(5,2) COMMENT 'AI置信度',
  diagnosis_result  TEXT COMMENT 'AI诊断详细结果(JSON，包含故障部位、可能原因等)',
  repair_suggestions TEXT COMMENT '检修建议(JSON，包含步骤、工具、备件)',
  status            TINYINT DEFAULT 0 COMMENT '0诊断中/1完成/2失败',
  create_by         BIGINT NOT NULL,
  create_time       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_create_by (create_by),
  KEY idx_fault_type (fault_type),
  KEY idx_device_model (device_model)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拍照诊断记录';
```

### 2. device 表 — 设备资产与健康评分

```sql
CREATE TABLE device (
  id                BIGINT PRIMARY KEY AUTO_INCREMENT,
  device_name       VARCHAR(100) NOT NULL COMMENT '设备名称',
  device_model      VARCHAR(100) NOT NULL COMMENT '设备型号',
  device_type       VARCHAR(50) COMMENT '设备类别(压缩机/泵/电机等)',
  manufacturer      VARCHAR(100) COMMENT '制造商',
  install_date      DATE COMMENT '安装日期',
  warranty_years    INT DEFAULT 1 COMMENT '保修年限',
  health_score      DECIMAL(5,2) DEFAULT 100.00 COMMENT '健康评分0-100',
  risk_level        TINYINT DEFAULT 0 COMMENT '风险等级:0正常/1关注/2预警/3危险',
  last_repair_date  DATE COMMENT '最近维修日期',
  total_repairs     INT DEFAULT 0 COMMENT '累计维修次数',
  status            TINYINT DEFAULT 1 COMMENT '状态:0停用/1运行中',
  create_time       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_model (device_model),
  KEY idx_health (health_score),
  KEY idx_risk (risk_level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备资产表';
```

---

## 功能 1：拍照识故障

### 概述

检修员用手机拍一张设备故障照片，AI 自动识别故障类型并给出检修建议。接入 GLM-4V 多模态模型，前端提供相机调用和图片上传入口。

### 数据流

```
[用户拍照/选图] → [前端预览+压缩] → POST /api/diagnosis/upload
    → [后端保存图片] → [调用 GLM-4V 多模态分析]
    → [解析结果存入 diagnosis_record] → [返回诊断结果]
    → [前端展示故障类型+置信度+检修建议]
         ↓
    [用户点击"生成检修方案"] → 带入故障描述到方案生成页
```

### API

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/diagnosis/upload` | 上传图片进行诊断（multipart: images[] + deviceModel） |
| GET | `/api/diagnosis/{id}` | 获取诊断详情 |
| GET | `/api/diagnosis/history` | 诊断历史列表（分页） |

### GLM-4V 集成

通过智谱 OpenAI 兼容接口调用。请求格式：

```
POST https://open.bigmodel.cn/api/paas/v4/chat/completions
{
  "model": "glm-4v",
  "messages": [
    {
      "role": "user",
      "content": [
        {"type": "text", "text": "你是一个设备故障诊断专家。分析这张图片中的设备故障情况，按JSON格式输出：{\"faultType\":\"故障类型\",\"confidence\":0.95,\"possibleCauses\":[\"原因1\",\"原因2\"],\"repairSuggestions\":[{\"step\":\"操作步骤\",\"tools\":[\"工具1\"]}]}"},
        {"type": "image_url", "image_url": {"url": "data:image/jpeg;base64,{base64}"}}
      ]
    }
  ]
}
```

**注意：** 现有 `model_config` 表可存储 GLM-4V 的 endpoint 和 API key。由于智谱接口兼容 OpenAI 协议，可直接复用 Spring AI 的 OpenAI Chat Client。

### 前端组件

**`PhotoDiagnosis.vue`** — 拍照/上传入口
- 调用 `navigator.mediaDevices.getUserMedia` 拍照
- 支持相册选取（`<input type="file" accept="image/*">`）
- 多图支持
- 图片压缩（canvas resize 至 1024px 以内）
- 上传进度显示

**`DiagnosisResult.vue`** — 诊断结果展示
- 故障类型标签（带置信度进度条）
- 故障部位标注说明
- 可能原因列表
- 检修建议步骤（带工具和备件标签）
- "生成检修方案"按钮 — 跳转到方案生成页，自动填充故障描述

### 边界情况

| 场景 | 处理 |
|------|------|
| 图片模糊/不相关 | AI 返回低置信度，提示用户重新拍摄 |
| GLM-4V 调用超时 | 状态设为失败，返回友好提示 |
| 用户取消上传 | 不上传，不产生脏数据 |
| 图片过大 | 前端压缩至 1MB 以内后上传 |

---

## 功能 3：设备健康评分仪表盘

### 概述

根据检修记录、故障频率、设备年龄自动计算每台设备的健康分数，用 ECharts 做可视化展示，红黄绿三色预警。

### 健康评分算法

**评分维度（总分 100）：**

| 维度 | 权重 | 计算方式 |
|------|------|---------|
| 设备年龄 | 25% | 安装至今月数，<12月不扣分，每多12月扣5分，上限扣25分 |
| 维修频率 | 30% | 近2年维修次数，0次不扣分，每次扣8分，上限扣30分 |
| 最近维修 | 20% | 近30天内有维修记录扣10分，90天内扣5分，其余不扣 |
| 故障严重度 | 25% | 紧急维修每次扣10分，大修扣5分，日常不扣，上限扣25分 |

**总分 = 100 - 各维度扣分之和**

**风险等级映射：**
- 🟢 健康（80-100）：正常巡检，风险等级 0
- 🟡 关注（60-79）：加强监控频次，风险等级 1
- 🟠 异常（40-59）：安排检修计划，风险等级 2
- 🔴 危险（<40）：立即停机检修，风险等级 3

**刷新策略：** 每天凌晨 2:00 定时计算（`@Scheduled`），新建设备默认 100 分。维修记录变更时通过 `@CacheEvict` 触发下次定时刷新。

### API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/device/list` | 设备列表（含健康分、风险等级），支持排序筛选 |
| GET | `/api/device/{id}` | 设备详情（含评分明细-各维度扣分） |
| POST | `/api/device` | 新增设备 |
| PUT | `/api/device/{id}` | 编辑设备 |
| DELETE | `/api/device/{id}` | 删除设备 |
| POST | `/api/device/refresh-score` | 手动触发评分重算 |
| GET | `/api/dashboard/overview` | 仪表盘概览统计（总数/平均分/预警数等） |
| GET | `/api/dashboard/trend` | 健康趋势（周/月维度） |

### 前端设计

**`HealthDashboard.vue`** — 仪表盘主页面

布局：
1. **顶部概览卡片行：**
   - 设备总数 / 运行中数量
   - 平均健康评分（大数字 + 趋势箭头）
   - 🔴 预警设备数（点击跳转筛选列表）
   - 近7天维修次数

2. **图表区（ECharts）：**
   - **仪表盘图** — 当前平均健康分，指针式显示
   - **健康分布饼图** — 红黄绿三色占比
   - **设备健康排行榜** — 横向条形图，展示最低分 TOP 10

3. **设备列表（el-table）：**
   - 列：设备名称/型号/类型/健康分/风险等级(色块)/最近维修日期/操作
   - 支持按风险等级、设备类型筛选
   - 点击行 → 跳转设备详情

**`DeviceDetail.vue`** — 设备详情页
- 基本信息（型号、制造商、安装日期）
- **雷达图** — 各维度评分（年龄/维修频率/最近维修/故障严重度）
- 维修历史时间线
- 编辑按钮

### 初始化数据

比赛演示时需预置 6-8 台设备，覆盖红黄绿三色：
- 2 台新设备 → 绿色（95-100 分）
- 3 台正常设备 → 黄色（65-78 分）  
- 2 台老旧设备 → 红色（35-55 分）
- 1-2 台紧急预警 → 红色（<30 分）

---

## 功能 4：检修方案一键生成（增强）

### 概述

已有前端 `PlanGenerate.vue` 和后端 `RepairPlanService.generatePlan()`（SSE 流式），当前为 mock 数据。改造为真实 AI 生成 + PDF 导出。

### 改动清单

**后端：**
1. `RepairPlanService.generatePlan()` — 替换 `buildMockPlan()` 为 DeepSeek/GLM 文本模型调用
2. AI prompt 整合设备型号 + 故障描述 + `RagService.retrieveContext()` 获取的知识库上下文
3. 解析 AI 返回的结构化 JSON（步骤、工具、安全措施）
4. 新增 PDF 导出接口

**前端：**
1. `PlanGenerate.vue` — 改造进度条为真实 SSE 事件驱动
2. 方案展示区新增"导出 PDF"按钮
3. `PlanDetail.vue` — 增加导出功能

### AI 方案生成 Prompt

```
你是一个设备检修专家。根据以下信息生成检修方案，以JSON格式输出：

设备型号：{deviceModel}
故障描述：{faultDesc}
检修等级：{repairLevel}

参考知识库内容：
{knowledgeContext}

请按以下JSON格式输出，不要其它内容：
{
  "totalEstimatedTime": 总预计分钟数,
  "steps": [
    {
      "stepNo": 1,
      "title": "步骤标题",
      "content": "详细操作说明",
      "tools": ["工具1", "工具2"],
      "estimatedTime": 预计分钟数,
      "safetyWarning": "安全警告（如有）",
      "isKeyStep": true/false
    }
  ]
}
```

### PDF 导出

**方案：** 后端 iText 生成，`GET /api/plan/{id}/export` 返回 `application/pdf`

**PDF 内容：**
- 页眉：方案编号、设备型号、检修等级、生成日期
- 步骤区：编号、标题、操作说明、工具列表、安全警告（红色标注）
- 安全确认清单：断电确认、挂牌确认、工具齐备勾选框
- 检修员签名栏
- 页脚：页码、系统名称

**iText 依赖（Maven）：**
```xml
<dependency>
    <groupId>com.itextpdf</groupId>
    <artifactId>itext7-core</artifactId>
    <version>8.0.4</version>
    <type>pom</type>
</dependency>
```

### 新增 API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/plan/{id}/export` | 导出检修方案 PDF（文件流） |

---

## 功能 6：智能推荐

### 概述

基于设备型号和故障类型，自动推荐相似案例、方案和知识文档。"已有 3 台同型号设备出现类似故障"——数据驱动的推荐，体现系统积累效应。

### 推荐策略

**匹配规则（按优先级）：**

1. 同 `device_model` + 同 `fault_type` → 最相关，排最前
2. 同 `device_model` → 次相关
3. 同 `fault_type` → 基本相关
4. 故障描述含相同关键词 → 辅助匹配

**推荐源：**
- `repair_case` — 已审核通过的案例
- `knowledge_document` — 知识库文档
- `repair_plan` — 历史检修方案

**返回限制：** 每个源最多返回 5 条，按时间倒序排列。

### API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/recommend/cases` | 推荐相似案例（参数: deviceModel, faultType, excludeId） |
| GET | `/api/recommend/plans` | 推荐相似方案（参数: deviceModel） |
| GET | `/api/recommend/knowledge` | 推荐相关知识（参数: deviceModel, faultType） |

### 前端插入点

1. **案例详情页** — 案例内容下方添加"🔗 相似案例推荐"区块
2. **方案生成结果页** — 方案下方"📚 相关案例参考"区块，推荐语："已有 N 台同型号设备出现类似故障"
3. **知识搜索页** — 搜索结果中增加"推荐方案"混排

### 演示数据

比赛演示时预置 3-5 组同型号设备的案例数据，确保推荐时出现"已有 X 台同型号设备出现类似故障"的效果。

---

## 架构总览

```
┌──────────────────────────────────────────────────────┐
│                   前端 (Vue 3)                         │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐ │
│  │ Photo    │ │ Health   │ │ PlanGen  │ │ Case     │ │
│  │Diagnosis │ │Dashboard │ │(+)export │ │Detail    │ │
│  │.vue      │ │.vue      │ │.vue      │ │.vue      │ │
│  └────┬─────┘ └────┬─────┘ └────┬─────┘ └────┬─────┘ │
└───────┼────────────┼────────────┼────────────┼───────┘
        │            │            │            │
┌───────┼────────────┼────────────┼────────────┼───────┐
│       ▼            ▼            ▼            ▼        │
│                后端 (Spring Boot 3.3)                  │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐ │
│  │Diagnosis │ │  Device  │ │RepairPlan│ │Recommend │ │
│  │ Service  │ │  Service │ │ Service  │ │ Service  │ │
│  └────┬─────┘ └────┬─────┘ └────┬─────┘ └────┬─────┘ │
│       │            │            │            │        │
│  ┌────┴────────────┴────────────┴────────────┴───┐    │
│  │           AI 服务层                             │    │
│  │  ┌──────────┐  ┌──────────┐  ┌──────────────┐ │    │
│  │  │ GLM-4V   │  │DeepSeek  │  │ RagService   │ │    │
│  │  │(多模态)  │  │(文本)    │  │(知识检索)    │ │    │
│  │  └──────────┘  └──────────┘  └──────────────┘ │    │
│  └────────────────────────────────────────────────┘    │
│                                                        │
│  数据库: diagnosis_record / device / repair_plan /     │
│          repair_case / knowledge_document              │
└────────────────────────────────────────────────────────┘
```

## 边界情况

| 场景 | 处理方式 |
|------|---------|
| GLM-4V 服务不可用 | 诊断标记为失败，提示"AI 诊断服务暂时不可用" |
| 图片非设备照片 | AI 返回低置信度或拒绝回答，引导用户重拍 |
| 设备无维修记录 | 健康分为默认 100 分，不扣分 |
| 知识库无相关内容 | 方案生成时仅依赖 AI 通用知识，不报错 |
| 推荐结果为空 | 显示"暂无相似案例"，不展示空白区块 |
| 方案生成 SSE 中断 | 前端显示重试按钮，已生成的步骤不丢失 |

## 未纳入范围

- 批量导入设备（当前只支持手动添加）
- 健康评分历史趋势图（首次只做当前快照）
- 多语言 PDF 导出（仅中文）
- 图片中故障部位的精确像素级标注（AI 给出文字描述区域）
