# 智能检修增强功能 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 4 个 AI 驱动的智能检修功能 — 拍照识故障、健康评分仪表盘、方案生成(AI+PDF)、智能推荐

**Architecture:** 4 个功能独立模块，各新增表/服务，不改造现有核心逻辑。双模型策略：GLM-4V(多模态)用于拍照诊断，DeepSeek(文本)用于方案生成和推荐。现有 infrastructure（Spring AI OpenAI-compatible ChatClient + model_config 表）可直接复用。

**Tech Stack:** Spring Boot 3.3 + MyBatis-Plus + GLM-4V(OpenAI兼容协议) + DeepSeek + Vue 3 + Element Plus + ECharts + iText 8.0.4

---

## File Structure

### 功能 1: 拍照识故障 (`modules/diagnosis/`)

| 操作 | 文件 | 说明 |
|------|------|------|
| Create | `entity/DiagnosisRecord.java` | 诊断记录实体 |
| Create | `mapper/DiagnosisRecordMapper.java` | MyBatis-Plus Mapper |
| Create | `service/Glm4vService.java` | GLM-4V 多模态 API 调用（RestTemplate） |
| Create | `service/DiagnosisService.java` | 诊断业务逻辑 |
| Create | `controller/DiagnosisController.java` | 诊断 API |
| Create | `dto/DiagnosisVO.java` | 诊断结果 VO |
| Create | `repair-knowledge-web/src/views/diagnosis/PhotoDiagnosis.vue` | 拍照诊断页面 |
| Create | `repair-knowledge-web/src/views/diagnosis/DiagnosisHistory.vue` | 诊断历史页面 |
| Create | `repair-knowledge-web/src/api/diagnosis.js` | 诊断 API |
| Modify | `repair-knowledge-web/src/router/index.js` | 添加诊断路由 |

### 功能 3: 健康评分仪表盘 (`modules/device/`)

| 操作 | 文件 | 说明 |
|------|------|------|
| Create | `entity/Device.java` | 设备实体（含健康字段） |
| Create | `mapper/DeviceMapper.java` | MyBatis-Plus Mapper |
| Create | `service/DeviceManageService.java` | 设备 CRUD |
| Create | `service/HealthScoreService.java` | 健康评分引擎（定时+手动） |
| Create | `controller/DeviceManageController.java` | 设备管理 API |
| Create | `controller/DashboardController.java` | 仪表盘统计 API |
| Create | `dto/DeviceVO.java` | 设备 VO |
| Create | `dto/DashboardOverviewVO.java` | 仪表盘概览 VO |
| Create | `repair-knowledge-web/src/views/dashboard/HealthDashboard.vue` | 仪表盘主页面 |
| Create | `repair-knowledge-web/src/views/dashboard/DeviceDetail.vue` | 设备详情页 |
| Create | `repair-knowledge-web/src/api/dashboard.js` | 仪表盘 API |
| Modify | `repair-knowledge-web/src/router/index.js` | 添加仪表盘路由 |

### 功能 4: 方案生成增强

| 操作 | 文件 | 说明 |
|------|------|------|
| Modify | `plan/service/RepairPlanService.java` | 替换 `buildMockPlan()` 为 DeepSeek AI + 新增 PDF 导出 |
| Modify | `plan/controller/RepairPlanController.java` | 新增 PDF 导出端点 |
| Modify | `pom.xml` | 添加 iText 依赖 |
| Modify | `repair-knowledge-web/src/views/workflow/PlanGenerate.vue` | 接真实 SSE + 导出按钮 |
| Modify | `repair-knowledge-web/src/views/workflow/PlanDetail.vue` | 导出按钮 |
| Modify | `repair-knowledge-web/src/api/knowledgebase.js` | PDF 导出 API |

### 功能 6: 智能推荐 (`modules/recommend/`)

| 操作 | 文件 | 说明 |
|------|------|------|
| Create | `service/RecommendService.java` | 推荐业务逻辑 |
| Create | `controller/RecommendController.java` | 推荐 API |
| Create | `dto/RecommendVO.java` | 推荐项 VO |
| Modify | 案例详情页 | 插入推荐区块 |
| Modify | 方案结果页 | 插入推荐区块 |
| Modify | 知识搜索页 | 插入推荐区块 |

---

### Task 0: 数据库变更

**Files:**
- Execute on dev DB

- [ ] **Step 1: 新建 diagnosis_record 表**

```sql
CREATE TABLE diagnosis_record (
  id                BIGINT PRIMARY KEY AUTO_INCREMENT,
  device_model      VARCHAR(100) COMMENT '设备型号(选填)',
  image_urls        TEXT NOT NULL COMMENT '图片URL列表(JSON数组)',
  fault_type        VARCHAR(100) COMMENT 'AI识别的故障类型',
  confidence        DECIMAL(5,2) COMMENT 'AI置信度',
  diagnosis_result  TEXT COMMENT 'AI诊断详细结果(JSON)',
  repair_suggestions TEXT COMMENT '检修建议(JSON)',
  status            TINYINT DEFAULT 0 COMMENT '0诊断中/1完成/2失败',
  create_by         BIGINT NOT NULL,
  create_time       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_create_by (create_by),
  KEY idx_fault_type (fault_type),
  KEY idx_device_model (device_model)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拍照诊断记录';
```

- [ ] **Step 2: 新建 device 表**

```sql
CREATE TABLE device (
  id                BIGINT PRIMARY KEY AUTO_INCREMENT,
  device_name       VARCHAR(100) NOT NULL COMMENT '设备名称',
  device_model      VARCHAR(100) NOT NULL COMMENT '设备型号',
  device_type       VARCHAR(50) COMMENT '设备类别',
  manufacturer      VARCHAR(100) COMMENT '制造商',
  install_date      DATE COMMENT '安装日期',
  warranty_years    INT DEFAULT 1 COMMENT '保修年限',
  health_score      DECIMAL(5,2) DEFAULT 100.00 COMMENT '健康评分',
  risk_level        TINYINT DEFAULT 0 COMMENT '风险等级:0正常/1关注/2预警/3危险',
  last_repair_date  DATE COMMENT '最近维修日期',
  total_repairs     INT DEFAULT 0 COMMENT '累计维修次数',
  status            TINYINT DEFAULT 1 COMMENT '0停用/1运行中',
  create_time       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_model (device_model),
  KEY idx_health (health_score),
  KEY idx_risk (risk_level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备资产表';
```

- [ ] **Step 3: 插入演示设备数据**

```sql
INSERT INTO device (device_name, device_model, device_type, manufacturer, install_date, warranty_years, health_score, risk_level, last_repair_date, total_repairs, status) VALUES
('螺杆式空压机', 'LG-75A', '压缩机', '某知名空压机厂', '2020-03-15', 5, 45.50, 2, '2026-07-01', 8, 1),
('卧式离心泵', 'ISW-200-315', '泵', '某水泵厂', '2023-08-20', 3, 88.00, 0, NULL, 1, 1),
('三相异步电机', 'Y2-280M-4', '电机', '某电机厂', '2021-01-10', 3, 62.30, 1, '2026-05-12', 4, 1),
('10kV油浸式变压器', 'S11-M-1000/10', '变压器', '某变压器厂', '2019-06-01', 8, 35.00, 3, '2026-06-28', 12, 1),
('DCS控制系统', 'DCS-3000', '控制系统', '某自动化公司', '2024-02-01', 5, 95.00, 0, NULL, 0, 1),
('螺杆式空压机', 'LG-110A', '压缩机', '某知名空压机厂', '2022-11-20', 5, 72.80, 1, '2026-04-15', 3, 1),
('离心引风机', 'Y4-73', '风机', '江苏风机', '2023-06-10', 3, 78.50, 1, '2026-06-10', 2, 1),
('高压开关柜', 'KYN28-12', '配电', '正泰电器', '2018-09-15', 8, 25.00, 3, '2026-07-05', 15, 1);
```

---

### Task 1: 后端 — Diagnosis 实体 + Mapper + DTO

**Files:**
- Create: `repair-backend/src/main/java/com/repair/modules/diagnosis/entity/DiagnosisRecord.java`
- Create: `repair-backend/src/main/java/com/repair/modules/diagnosis/mapper/DiagnosisRecordMapper.java`
- Create: `repair-backend/src/main/java/com/repair/modules/diagnosis/dto/DiagnosisVO.java`

- [ ] **Step 1: 创建 DiagnosisRecord 实体**

```java
package com.repair.modules.diagnosis.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("diagnosis_record")
public class DiagnosisRecord {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceModel;
    private String imageUrls;
    private String faultType;
    private BigDecimal confidence;
    private String diagnosisResult;
    private String repairSuggestions;
    private Integer status;
    private Long createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
```

- [ ] **Step 2: 创建 Mapper**

```java
package com.repair.modules.diagnosis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.modules.diagnosis.entity.DiagnosisRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DiagnosisRecordMapper extends BaseMapper<DiagnosisRecord> {
}
```

- [ ] **Step 3: 创建 DiagnosisVO**

```java
package com.repair.modules.diagnosis.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class DiagnosisVO {
    private Long id;
    private String deviceModel;
    private List<String> imageUrls;
    private String faultType;
    private BigDecimal confidence;
    /** AI诊断详细结果 */
    private DiagnosisResultDetail diagnosisResult;
    /** 检修建议列表 */
    private List<RepairSuggestion> repairSuggestions;
    private Integer status;
    private String createTime;

    @Data
    public static class DiagnosisResultDetail {
        private String faultDescription;
        private List<String> possibleCauses;
        private String faultLocation;
    }

    @Data
    public static class RepairSuggestion {
        private String step;
        private List<String> tools;
        private List<String> spareParts;
    }
}
```

---

### Task 2: 后端 — GLM-4V 多模态服务

**Files:**
- Create: `repair-backend/src/main/java/com/repair/modules/diagnosis/service/Glm4vService.java`

- [ ] **Step 1: 创建 Glm4vService**

```java
package com.repair.modules.diagnosis.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.repair.modules.system.entity.ModelConfig;
import com.repair.modules.system.mapper.ModelConfigMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class Glm4vService {

    private final RestTemplate restTemplate;
    private final ModelConfigMapper modelConfigMapper;
    private final ObjectMapper objectMapper;

    /**
     * 从 model_config 获取 GLM-4V 配置，若没有则使用默认配置
     */
    private ModelConfig getGlm4vConfig() {
        ModelConfig config = modelConfigMapper.selectOne(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ModelConfig>()
                .eq(ModelConfig::getModelId, "glm-4v")
                .eq(ModelConfig::getEnabledFlag, 1)
                .last("LIMIT 1")
        );
        if (config == null) {
            config = new ModelConfig();
            config.setApiEndpoint("https://open.bigmodel.cn/api/paas/v4");
            config.setApiKey("");
            config.setModelIdentifier("glm-4v");
        }
        return config;
    }

    /**
     * 调用 GLM-4V 进行图片诊断
     * @param base64Images 图片列表（Base64 编码，不含 data:image 前缀）
     * @param deviceModel 设备型号（选填）
     * @return AI 返回的诊断 JSON 文本
     */
    public String diagnose(List<String> base64Images, String deviceModel) {
        ModelConfig config = getGlm4vConfig();

        // 构建 messages
        List<Map<String, Object>> contentList = new ArrayList<>();

        // 系统级文本提示
        String prompt = "你是一个专业的设备故障诊断专家。分析图片中的设备故障情况，按以下JSON格式输出，不要包含其他内容：\n" +
            "{\n" +
            "  \"faultType\": \"故障类型名称\",\n" +
            "  \"confidence\": 0.95,\n" +
            "  \"faultDescription\": \"故障现象描述\",\n" +
            "  \"faultLocation\": \"故障部位\",\n" +
            "  \"possibleCauses\": [\"原因1\", \"原因2\"],\n" +
            "  \"repairSuggestions\": [\n" +
            "    {\"step\": \"操作步骤描述\", \"tools\": [\"工具1\"], \"spareParts\": [\"备件1\"]}\n" +
            "  ]\n" +
            "}";
        if (StringUtils.hasText(deviceModel)) {
            prompt = "设备型号：" + deviceModel + "。" + prompt;
        }

        contentList.add(Map.of("type", "text", "text", prompt));

        for (String base64 : base64Images) {
            String dataUrl = "data:image/jpeg;base64," + base64;
            contentList.add(Map.of("type", "image_url", "image_url", Map.of("url", dataUrl)));
        }

        Map<String, Object> userMessage = new HashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", contentList);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", config.getModelIdentifier());
        requestBody.put("messages", List.of(userMessage));
        requestBody.put("temperature", 0.1);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(config.getApiKey());

        try {
            String endpoint = config.getApiEndpoint().replaceAll("/+$", "") + "/chat/completions";
            ResponseEntity<String> response = restTemplate.exchange(
                endpoint, HttpMethod.POST,
                new HttpEntity<>(requestBody, headers),
                String.class
            );
            if (response.getStatusCode() == HttpStatusCode.valueOf(200) && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                String content = root.path("choices").get(0).path("message").path("content").asText();
                // 清理可能的 ```json ``` 包裹
                content = content.replaceAll("```json\\s*|```\\s*", "").trim();
                return content;
            }
            log.error("GLM-4V 返回非200: {}", response.getStatusCode());
            return null;
        } catch (Exception e) {
            log.error("GLM-4V 调用失败", e);
            return null;
        }
    }
}
```

- [ ] **Step 2: 确保 RestTemplate Bean 可用**

在 `RepairApplication.java` 或已有配置类中添加（如不存在）：

```java
@Bean
public RestTemplate restTemplate() {
    return new RestTemplate();
}
```

---

### Task 3: 后端 — DiagnosisService + Controller

**Files:**
- Create: `repair-backend/src/main/java/com/repair/modules/diagnosis/service/DiagnosisService.java`
- Create: `repair-backend/src/main/java/com/repair/modules/diagnosis/controller/DiagnosisController.java`

- [ ] **Step 1: 创建 DiagnosisService**

```java
package com.repair.modules.diagnosis.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.repair.common.BusinessException;
import com.repair.common.PageResult;
import com.repair.modules.diagnosis.dto.DiagnosisVO;
import com.repair.modules.diagnosis.entity.DiagnosisRecord;
import com.repair.modules.diagnosis.mapper.DiagnosisRecordMapper;
import com.repair.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DiagnosisService {

    private final DiagnosisRecordMapper diagnosisRecordMapper;
    private final Glm4vService glm4vService;
    private final com.repair.modules.file.service.FileService fileService;
    private final ObjectMapper objectMapper;

    /**
     * 上传图片并进行 AI 诊断
     */
    public DiagnosisVO diagnose(MultipartFile[] images, String deviceModel) {
        if (images == null || images.length == 0) {
            throw new BusinessException(400, "请至少上传一张图片");
        }

        // 1. 保存图片并获取 URL
        List<String> imageUrls = new ArrayList<>();
        List<String> base64List = new ArrayList<>();
        try {
            for (MultipartFile file : images) {
                // 压缩并保存（bizType=2 表示诊断图片）
                com.repair.modules.file.dto.SysFileVO fileVo = fileService.upload(file, 2);
                String url = fileVo.getUrl();
                imageUrls.add(url);

                // 转 Base64 用于 AI 分析
                byte[] bytes = file.getBytes();
                String base64 = Base64.getEncoder().encodeToString(bytes);
                base64List.add(base64);
            }
        } catch (Exception e) {
            throw new BusinessException(500, "图片上传失败");
        }

        // 2. 创建诊断记录（状态：诊断中）
        DiagnosisRecord record = new DiagnosisRecord();
        record.setDeviceModel(deviceModel);
        record.setImageUrls(objectMapper.valueToTree(imageUrls).toString());
        record.setStatus(0);
        record.setCreateBy(SecurityUtils.getCurrentUserId());
        diagnosisRecordMapper.insert(record);
        Long diagnosisId = record.getId();

        // 3. 调用 GLM-4V 诊断
        try {
            String aiResult = glm4vService.diagnose(base64List, deviceModel);
            if (aiResult == null) {
                record.setStatus(2);
                diagnosisRecordMapper.updateById(record);
                return toVO(record);
            }

            // 4. 解析 AI 返回的 JSON
            Map<String, Object> aiJson = objectMapper.readValue(aiResult,
                new TypeReference<Map<String, Object>>() {});

            String faultType = (String) aiJson.getOrDefault("faultType", "");
            Double confidence = aiJson.get("confidence") instanceof Number
                ? ((Number) aiJson.get("confidence")).doubleValue() : 0.0;

            // 提取检修建议（移除去掉的字段）
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> suggestionsRaw = (List<Map<String, Object>>) aiJson.getOrDefault("repairSuggestions", new ArrayList<>());

            // 5. 更新记录
            record.setFaultType(faultType);
            record.setConfidence(BigDecimal.valueOf(confidence));
            Map<String, Object> resultMap = new HashMap<>();
            resultMap.put("faultDescription", aiJson.getOrDefault("faultDescription", ""));
            resultMap.put("faultLocation", aiJson.getOrDefault("faultLocation", ""));
            resultMap.put("possibleCauses", aiJson.getOrDefault("possibleCauses", new ArrayList<>()));
            record.setDiagnosisResult(objectMapper.writeValueAsString(resultMap));
            record.setRepairSuggestions(objectMapper.writeValueAsString(suggestionsRaw));
            record.setStatus(1);
            diagnosisRecordMapper.updateById(record);

        } catch (Exception e) {
            log.error("AI诊断失败 diagnosisId={}", diagnosisId, e);
            record.setStatus(2);
            diagnosisRecordMapper.updateById(record);
        }

        return toVO(record);
    }

    /**
     * 获取诊断详情
     */
    public DiagnosisVO getDiagnosis(Long id) {
        DiagnosisRecord record = diagnosisRecordMapper.selectById(id);
        if (record == null) throw new BusinessException(404, "诊断记录不存在");
        return toVO(record);
    }

    /**
     * 诊断历史
     */
    public PageResult<DiagnosisVO> listHistory(long page, long size) {
        Long userId = SecurityUtils.getCurrentUserId();
        LambdaQueryWrapper<DiagnosisRecord> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) wrapper.eq(DiagnosisRecord::getCreateBy, userId);
        wrapper.orderByDesc(DiagnosisRecord::getCreateTime);

        Page<DiagnosisRecord> pg = diagnosisRecordMapper.selectPage(new Page<>(page, size), wrapper);
        List<DiagnosisVO> vos = pg.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return PageResult.of(vos, pg.getTotal(), page, size);
    }

    @SuppressWarnings("unchecked")
    private DiagnosisVO toVO(DiagnosisRecord record) {
        DiagnosisVO vo = new DiagnosisVO();
        vo.setId(record.getId());
        vo.setDeviceModel(record.getDeviceModel());
        vo.setFaultType(record.getFaultType());
        vo.setConfidence(record.getConfidence());
        vo.setStatus(record.getStatus());
        vo.setCreateTime(record.getCreateTime() != null ? record.getCreateTime().toString() : null);

        try {
            if (record.getImageUrls() != null) {
                vo.setImageUrls(objectMapper.readValue(record.getImageUrls(),
                    new TypeReference<List<String>>() {}));
            }
            if (record.getDiagnosisResult() != null) {
                Map<String, Object> resultMap = objectMapper.readValue(record.getDiagnosisResult(),
                    new TypeReference<Map<String, Object>>() {});
                DiagnosisVO.DiagnosisResultDetail detail = new DiagnosisVO.DiagnosisResultDetail();
                detail.setFaultDescription((String) resultMap.getOrDefault("faultDescription", ""));
                detail.setFaultLocation((String) resultMap.getOrDefault("faultLocation", ""));
                detail.setPossibleCauses((List<String>) resultMap.getOrDefault("possibleCauses", new ArrayList<>()));
                vo.setDiagnosisResult(detail);
            }
            if (record.getRepairSuggestions() != null) {
                List<Map<String, Object>> suggestionsRaw = objectMapper.readValue(record.getRepairSuggestions(),
                    new TypeReference<List<Map<String, Object>>>() {});
                List<DiagnosisVO.RepairSuggestion> suggestions = suggestionsRaw.stream().map(m -> {
                    DiagnosisVO.RepairSuggestion s = new DiagnosisVO.RepairSuggestion();
                    s.setStep((String) m.getOrDefault("step", ""));
                    s.setTools((List<String>) m.getOrDefault("tools", new ArrayList<>()));
                    s.setSpareParts((List<String>) m.getOrDefault("spareParts", new ArrayList<>()));
                    return s;
                }).collect(Collectors.toList());
                vo.setRepairSuggestions(suggestions);
            }
        } catch (Exception e) {
            log.warn("解析诊断结果JSON失败 id={}", record.getId(), e);
        }
        return vo;
    }
}
```

- [ ] **Step 2: 创建 DiagnosisController**

```java
package com.repair.modules.diagnosis.controller;

import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.modules.diagnosis.dto.DiagnosisVO;
import com.repair.modules.diagnosis.service.DiagnosisService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class DiagnosisController {

    private final DiagnosisService diagnosisService;

    @PostMapping("/api/diagnosis/upload")
    public Result<DiagnosisVO> upload(
            @RequestParam("images") MultipartFile[] images,
            @RequestParam(required = false) String deviceModel) {
        return Result.success(diagnosisService.diagnose(images, deviceModel));
    }

    @GetMapping("/api/diagnosis/{id}")
    public Result<DiagnosisVO> detail(@PathVariable Long id) {
        return Result.success(diagnosisService.getDiagnosis(id));
    }

    @GetMapping("/api/diagnosis/history")
    public Result<PageResult<DiagnosisVO>> history(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(diagnosisService.listHistory(page, size));
    }
}
```

---

### Task 4: 前端 — 拍照诊断页面

**Files:**
- Create: `repair-knowledge-web/src/views/diagnosis/PhotoDiagnosis.vue`
- Create: `repair-knowledge-web/src/views/diagnosis/DiagnosisHistory.vue`
- Create: `repair-knowledge-web/src/api/diagnosis.js`
- Modify: `repair-knowledge-web/src/router/index.js`

- [ ] **Step 1: 创建 API 封装 `src/api/diagnosis.js`**

```javascript
import request from '@/utils/request'

export function uploadDiagnosis(images, deviceModel) {
  const formData = new FormData()
  for (const img of images) {
    formData.append('images', img)
  }
  if (deviceModel) formData.append('deviceModel', deviceModel)
  return request({ url: '/diagnosis/upload', method: 'post', data: formData, headers: { 'Content-Type': 'multipart/form-data' }, timeout: 120000 })
}

export function getDiagnosisDetail(id) {
  return request({ url: `/diagnosis/${id}`, method: 'get' })
}

export function getDiagnosisHistory(page = 1, size = 10) {
  return request({ url: '/diagnosis/history', method: 'get', params: { page, size } })
}
```

- [ ] **Step 2: 创建 PhotoDiagnosis.vue** — 拍照/上传 + 诊断结果展示

```vue
<template>
  <div class="photo-diagnosis">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>📸 拍照识故障</span>
          <el-button size="small" @click="$router.push('/diagnosis/history')">诊断历史</el-button>
        </div>
      </template>

      <!-- 上传区 -->
      <div v-if="!diagnosisResult" class="upload-section">
        <el-upload
          ref="uploadRef"
          v-model:file-list="fileList"
          :auto-upload="false"
          list-type="picture-card"
          :multiple="true"
          accept="image/*"
          :on-preview="handlePreview">
          <el-icon><Plus /></el-icon>
        </el-upload>

        <el-form-item label="设备型号（选填）" class="mt-3">
          <el-select v-model="deviceModel" placeholder="选择或输入设备型号" filterable allow-create clearable style="width:300px;">
            <el-option v-for="d in deviceOptions" :key="d" :label="d" :value="d" />
          </el-select>
        </el-form-item>

        <el-button type="primary" size="large" :loading="loading" :disabled="fileList.length === 0"
          @click="startDiagnosis" class="diagnose-btn">
          {{ loading ? 'AI 诊断中...' : '开始诊断' }}
        </el-button>
      </div>

      <!-- 诊断结果 -->
      <div v-if="diagnosisResult" class="result-section">
        <div class="result-header">
          <el-tag :type="resultStatusType" size="large" class="fault-tag">
            {{ diagnosisResult.faultType || '未识别' }}
          </el-tag>
          <el-progress v-if="diagnosisResult.confidence"
            :percentage="Math.round(diagnosisResult.confidence * 100)"
            :status="diagnosisResult.confidence > 0.6 ? 'success' : 'warning'"
            :width="60" type="circle" :stroke-width="6" />
        </div>

        <!-- 诊断详情 -->
        <template v-if="diagnosisResult.diagnosisResult">
          <el-descriptions :column="1" border size="small" class="mt-3">
            <el-descriptions-item label="故障描述">{{ diagnosisResult.diagnosisResult.faultDescription }}</el-descriptions-item>
            <el-descriptions-item label="故障部位">{{ diagnosisResult.diagnosisResult.faultLocation }}</el-descriptions-item>
          </el-descriptions>

          <div class="section-title mt-3">可能原因</div>
          <el-tag v-for="(cause, i) in diagnosisResult.diagnosisResult.possibleCauses" :key="i"
            class="cause-tag" type="warning" effect="plain">{{ cause }}</el-tag>

          <div class="section-title mt-3">检修建议</div>
          <div v-for="(s, i) in diagnosisResult.repairSuggestions" :key="i" class="suggestion-step">
            <div class="step-num">步骤 {{ i + 1 }}</div>
            <p>{{ s.step }}</p>
            <div class="step-meta">
              <el-tag v-for="t in s.tools" :key="t" size="small" effect="plain">{{ t }}</el-tag>
              <el-tag v-for="p in s.spareParts" :key="p" size="small" type="danger" effect="plain">{{ p }}</el-tag>
            </div>
          </div>
        </template>

        <div v-if="diagnosisResult.status === 2" class="fail-section">
          <el-result icon="error" title="诊断失败" sub-title="AI 诊断服务暂时不可用，请稍后重试" />
        </div>

        <div class="result-actions mt-3">
          <el-button @click="resetDiagnosis">重新拍照</el-button>
          <el-button type="primary" :disabled="!diagnosisResult.faultType"
            @click="goGeneratePlan">生成检修方案</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { uploadDiagnosis } from '@/api/diagnosis'

const router = useRouter()
const uploadRef = ref(null)
const fileList = ref([])
const deviceModel = ref('')
const deviceOptions = ref(['LG-75A', 'ISW-200-315', 'Y2-280M-4', 'S11-M-1000/10', 'LG-110A'])
const loading = ref(false)
const diagnosisResult = ref(null)

function handlePreview(file) {}

async function startDiagnosis() {
  loading.value = true
  try {
    const files = fileList.value.map(f => f.raw || f)
    const res = await uploadDiagnosis(files, deviceModel.value)
    diagnosisResult.value = res.data
  } catch (e) {
    ElMessage.error('诊断失败：' + (e.message || '服务异常'))
  } finally {
    loading.value = false
  }
}

function resetDiagnosis() {
  diagnosisResult.value = null
  fileList.value = []
}

function goGeneratePlan() {
  router.push({
    path: '/workflow/plan-generate',
    query: { deviceModel: deviceModel.value, faultDesc: diagnosisResult.value?.diagnosisResult?.faultDescription || '' }
  })
}
</script>

<style scoped>
.photo-diagnosis { padding: 20px; max-width: 800px; margin: 0 auto; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.upload-section { text-align: center; padding: 20px 0; }
.mt-3 { margin-top: 16px; }
.diagnose-btn { margin-top: 20px; width: 240px; }
.result-header { display: flex; align-items: center; gap: 16px; margin-bottom: 16px; }
.fault-tag { font-size: 16px; padding: 8px 16px; }
.result-status { font-size: 12px; color: #64748b; }
.section-title { font-size: 14px; font-weight: 600; color: #e2e8f0; margin-bottom: 8px; }
.cause-tag { margin: 4px; }
.suggestion-step { background: rgba(0,212,255,0.04); border: 1px solid rgba(0,212,255,0.1); border-radius: 8px; padding: 12px; margin-bottom: 8px; }
.step-num { font-size: 12px; color: #00d4ff; font-weight: 600; margin-bottom: 4px; }
.suggestion-step p { margin: 4px 0; color: #94a3b8; font-size: 13px; }
.step-meta { display: flex; gap: 4px; flex-wrap: wrap; margin-top: 4px; }
.result-actions { display: flex; gap: 12px; justify-content: center; }
.fail-section { padding: 20px 0; }
</style>
```

- [ ] **Step 3: 创建 DiagnosisHistory.vue**

```vue
<template>
  <div class="diagnosis-history">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>📋 诊断历史</span>
          <el-button size="small" @click="$router.push('/diagnosis')">返回诊断</el-button>
        </div>
      </template>

      <el-table :data="records" stripe v-loading="loading">
        <el-table-column prop="faultType" label="故障类型" width="150">
          <template #default="{ row }">
            <el-tag v-if="row.faultType" size="small">{{ row.faultType }}</el-tag>
            <span v-else style="color:#909399">诊断失败</span>
          </template>
        </el-table-column>
        <el-table-column prop="deviceModel" label="设备型号" width="150" />
        <el-table-column label="诊断结果" min-width="200">
          <template #default="{ row }">
            <span style="color:#94a3b8;font-size:13px">
              {{ row.diagnosisResult?.faultDescription || '暂无描述' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="诊断时间" width="180" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="viewDetail(row.id)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-if="total > pageSize"
        v-model:current-page="page" :page-size="pageSize" :total="total"
        layout="prev, pager, next" @current-change="loadData" class="mt-3" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getDiagnosisHistory } from '@/api/diagnosis'

const router = useRouter()
const records = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

onMounted(() => loadData())

async function loadData() {
  loading.value = true
  try {
    const res = await getDiagnosisHistory(page.value, pageSize.value)
    records.value = res.data.records
    total.value = res.data.total
  } catch {} finally { loading.value = false }
}

function viewDetail(id) {
  router.push({ path: '/diagnosis', query: { id }})
}
</script>

<style scoped>
.diagnosis-history { padding: 20px; max-width: 900px; margin: 0 auto; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.mt-3 { margin-top: 16px; }
</style>
```

- [ ] **Step 4: 修改路由**

在 `repair-knowledge-web/src/router/index.js` 中添加：

```javascript
{
  path: '/diagnosis',
  name: 'PhotoDiagnosis',
  component: () => import('@/views/diagnosis/PhotoDiagnosis.vue'),
  meta: { title: '拍照识故障' }
},
{
  path: '/diagnosis/history',
  name: 'DiagnosisHistory',
  component: () => import('@/views/diagnosis/DiagnosisHistory.vue'),
  meta: { title: '诊断历史' }
}
```

---

### Task 5: 后端 — Device 实体 + Mapper + DTO

**Files:**
- Create: `repair-backend/src/main/java/com/repair/modules/device/entity/Device.java`
- Create: `repair-backend/src/main/java/com/repair/modules/device/mapper/DeviceMapper.java`
- Create: `repair-backend/src/main/java/com/repair/modules/device/dto/DeviceVO.java`
- Create: `repair-backend/src/main/java/com/repair/modules/device/dto/DashboardOverviewVO.java`

- [ ] **Step 1: 创建 Device 实体**

```java
package com.repair.modules.device.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("device")
public class Device {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceName;
    private String deviceModel;
    private String deviceType;
    private String manufacturer;
    private LocalDate installDate;
    private Integer warrantyYears;
    private BigDecimal healthScore;
    private Integer riskLevel;
    private LocalDate lastRepairDate;
    private Integer totalRepairs;
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
```

- [ ] **Step 2: 创建 Mapper**

```java
package com.repair.modules.device.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.modules.device.entity.Device;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DeviceMapper extends BaseMapper<Device> {
}
```

- [ ] **Step 3: 创建 DeviceVO**

```java
package com.repair.modules.device.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class DeviceVO {
    private Long id;
    private String deviceName;
    private String deviceModel;
    private String deviceType;
    private String manufacturer;
    private String installDate;
    private Integer warrantyYears;
    private BigDecimal healthScore;
    private Integer riskLevel;
    private String riskLevelName;
    private String lastRepairDate;
    private Integer totalRepairs;
    private Integer status;
    // 评分明细（详情页使用）
    private List<ScoreDimension> scoreDetails;
    private String createTime;

    @Data
    public static class ScoreDimension {
        private String name;
        private BigDecimal score;
        private Integer weight;
        private BigDecimal deducted;
    }
}
```

- [ ] **Step 4: 创建 DashboardOverviewVO**

```java
package com.repair.modules.device.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class DashboardOverviewVO {
    private Long totalDevices;
    private Long runningDevices;
    private Double avgHealthScore;
    /** 健康分对比上周趋势: up/down/flat */
    private String trend;
    private Long warningCount;   // 预警(risk_level=2)
    private Long dangerCount;    // 危险(risk_level=3)
    private Long recentRepairs;  // 近7天维修次数
    /** 健康分布: [{name: '健康', value: 5}, {name: '关注', value: 3}] */
    private List<Map<String, Object>> healthDistribution;
    /** 风险分布: [{name: '正常', value: 4}, {name: '关注', value: 2}] */
    private List<Map<String, Object>> riskDistribution;
}
```

---

### Task 6: 后端 — 健康评分引擎 + 设备管理 + Controller

**Files:**
- Create: `repair-backend/src/main/java/com/repair/modules/device/service/HealthScoreService.java`
- Create: `repair-backend/src/main/java/com/repair/modules/device/service/DeviceManageService.java`
- Create: `repair-backend/src/main/java/com/repair/modules/device/controller/DeviceManageController.java`
- Create: `repair-backend/src/main/java/com/repair/modules/device/controller/DashboardController.java`

- [ ] **Step 1: 创建 HealthScoreService（评分引擎）**

```java
package com.repair.modules.device.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.modules.device.entity.Device;
import com.repair.modules.device.mapper.DeviceMapper;
import com.repair.modules.plan.entity.RepairPlan;
import com.repair.modules.plan.mapper.RepairPlanMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HealthScoreService {

    private final DeviceMapper deviceMapper;
    private final RepairPlanMapper repairPlanMapper;

    /**
     * 定时任务：每天凌晨2点重新计算所有设备健康分
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledRefresh() {
        log.info("开始定时刷新设备健康评分");
        List<Device> devices = deviceMapper.selectList(null);
        for (Device device : devices) {
            try {
                refreshScore(device);
            } catch (Exception e) {
                log.error("刷新设备 {} 健康分失败", device.getId(), e);
            }
        }
        log.info("设备健康评分刷新完成，共{}台", devices.size());
    }

    /**
     * 刷新单台设备健康分
     */
    public void refreshScore(Device device) {
        double score = 100.0;

        // 1. 设备年龄扣分（权重25%）
        if (device.getInstallDate() != null) {
            long months = ChronoUnit.MONTHS.between(device.getInstallDate(), LocalDate.now());
            if (months > 12) {
                long extraYears = (months - 12) / 12;
                double ageDeduction = Math.min(extraYears * 5.0, 25.0);
                score -= ageDeduction;
            }
        }

        // 2. 维修频率扣分（权重30%）— 近2年维修次数
        LocalDate twoYearsAgo = LocalDate.now().minusYears(2);
        long recentRepairs = repairPlanMapper.selectCount(
            new LambdaQueryWrapper<RepairPlan>()
                .eq(RepairPlan::getDeviceModel, device.getDeviceModel())
                .ge(RepairPlan::getCreateTime, twoYearsAgo.atStartOfDay())
        );
        double repairDeduction = Math.min(recentRepairs * 8.0, 30.0);
        score -= repairDeduction;

        // 3. 最近维修扣分（权重20%）
        if (device.getLastRepairDate() != null) {
            long daysSinceRepair = ChronoUnit.DAYS.between(device.getLastRepairDate(), LocalDate.now());
            if (daysSinceRepair <= 30) {
                score -= 10.0;
            } else if (daysSinceRepair <= 90) {
                score -= 5.0;
            }
        }

        // 4. 故障严重度（权重25%）
        long emergencyRepairs = repairPlanMapper.selectCount(
            new LambdaQueryWrapper<RepairPlan>()
                .eq(RepairPlan::getDeviceModel, device.getDeviceModel())
                .eq(RepairPlan::getRepairLevel, 2)
                .ge(RepairPlan::getCreateTime, twoYearsAgo.atStartOfDay())
        );
        long overhaulRepairs = repairPlanMapper.selectCount(
            new LambdaQueryWrapper<RepairPlan>()
                .eq(RepairPlan::getDeviceModel, device.getDeviceModel())
                .eq(RepairPlan::getRepairLevel, 1)
                .ge(RepairPlan::getCreateTime, twoYearsAgo.atStartOfDay())
        );
        double severityDeduction = Math.min(emergencyRepairs * 10.0 + overhaulRepairs * 5.0, 25.0);
        score -= severityDeduction;

        // 最终分
        score = Math.max(0, Math.min(100, score));
        device.setHealthScore(BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP));

        // 风险等级映射
        if (score >= 80) device.setRiskLevel(0);
        else if (score >= 60) device.setRiskLevel(1);
        else if (score >= 40) device.setRiskLevel(2);
        else device.setRiskLevel(3);

        // 更新 totalRepairs
        device.setTotalRepairs((int) recentRepairs);

        deviceMapper.updateById(device);
    }
}
```

- [ ] **Step 2: 创建 DeviceManageService**

```java
package com.repair.modules.device.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.BusinessException;
import com.repair.common.PageResult;
import com.repair.modules.device.dto.DeviceVO;
import com.repair.modules.device.entity.Device;
import com.repair.modules.device.mapper.DeviceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DeviceManageService {

    private final DeviceMapper deviceMapper;
    private final HealthScoreService healthScoreService;

    public PageResult<DeviceVO> listDevices(long page, long size, String keyword,
                                            String deviceType, Integer riskLevel) {
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Device::getDeviceName, keyword)
                .or().like(Device::getDeviceModel, keyword));
        }
        if (StringUtils.hasText(deviceType)) wrapper.eq(Device::getDeviceType, deviceType);
        if (riskLevel != null) wrapper.eq(Device::getRiskLevel, riskLevel);
        wrapper.orderByAsc(Device::getHealthScore);

        Page<Device> pg = deviceMapper.selectPage(new Page<>(page, size), wrapper);
        List<DeviceVO> vos = pg.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return PageResult.of(vos, pg.getTotal(), page, size);
    }

    public DeviceVO getDevice(Long id) {
        Device device = deviceMapper.selectById(id);
        if (device == null) throw new BusinessException(404, "设备不存在");
        DeviceVO vo = toVO(device);

        // 填充评分明细
        List<DeviceVO.ScoreDimension> details = new ArrayList<>();
        DimensionHelper helper = new DimensionHelper(device);
        details.add(helper.dim("设备年龄", 25, helper.ageScore()));
        details.add(helper.dim("维修频率", 30, helper.repairFreqScore()));
        details.add(helper.dim("最近维修", 20, helper.recentRepairScore()));
        details.add(helper.dim("故障严重度", 25, helper.severityScore()));
        vo.setScoreDetails(details);

        return vo;
    }

    public DeviceVO createDevice(Device device) {
        if (!StringUtils.hasText(device.getDeviceName())) throw new BusinessException(400, "设备名称不能为空");
        if (!StringUtils.hasText(device.getDeviceModel())) throw new BusinessException(400, "设备型号不能为空");
        device.setHealthScore(BigDecimal.valueOf(100));
        device.setRiskLevel(0);
        device.setStatus(1);
        deviceMapper.insert(device);
        return toVO(device);
    }

    public DeviceVO updateDevice(Long id, Device device) {
        Device existing = deviceMapper.selectById(id);
        if (existing == null) throw new BusinessException(404, "设备不存在");
        device.setId(id);
        deviceMapper.updateById(device);
        healthScoreService.refreshScore(deviceMapper.selectById(id));
        return toVO(deviceMapper.selectById(id));
    }

    public void deleteDevice(Long id) {
        if (deviceMapper.selectById(id) == null) throw new BusinessException(404, "设备不存在");
        deviceMapper.deleteById(id);
    }

    public void refreshScore() {
        List<Device> all = deviceMapper.selectList(null);
        for (Device d : all) healthScoreService.refreshScore(d);
    }

    private DeviceVO toVO(Device d) {
        if (d == null) return null;
        DeviceVO vo = new DeviceVO();
        vo.setId(d.getId());
        vo.setDeviceName(d.getDeviceName());
        vo.setDeviceModel(d.getDeviceModel());
        vo.setDeviceType(d.getDeviceType());
        vo.setManufacturer(d.getManufacturer());
        vo.setInstallDate(d.getInstallDate() != null ? d.getInstallDate().toString() : null);
        vo.setWarrantyYears(d.getWarrantyYears());
        vo.setHealthScore(d.getHealthScore());
        vo.setRiskLevel(d.getRiskLevel());
        vo.setRiskLevelName(getRiskLevelName(d.getRiskLevel()));
        vo.setLastRepairDate(d.getLastRepairDate() != null ? d.getLastRepairDate().toString() : null);
        vo.setTotalRepairs(d.getTotalRepairs());
        vo.setStatus(d.getStatus());
        vo.setCreateTime(d.getCreateTime() != null ? d.getCreateTime().toString() : null);
        return vo;
    }

    private String getRiskLevelName(Integer level) {
        if (level == null) return "未知";
        return switch (level) {
            case 0 -> "正常";
            case 1 -> "关注";
            case 2 -> "预警";
            case 3 -> "危险";
            default -> "未知";
        };
    }

    /** 辅助计算各维度分数（用于雷达图） */
    class DimensionHelper {
        final Device device;
        DimensionHelper(Device d) { this.device = d; }
        DeviceVO.ScoreDimension dim(String name, int weight, double remain) {
            DeviceVO.ScoreDimension d = new DeviceVO.ScoreDimension();
            d.setName(name);
            d.setWeight(weight);
            d.setScore(BigDecimal.valueOf(remain).setScale(2, RoundingMode.HALF_UP));
            d.setDeducted(BigDecimal.valueOf(weight - remain).setScale(2, RoundingMode.HALF_UP));
            return d;
        }
        double ageScore() {
            if (device.getInstallDate() == null) return 25;
            long months = ChronoUnit.MONTHS.between(device.getInstallDate(), LocalDate.now());
            return Math.max(0, 25 - Math.max(0, (months - 12) / 12 * 5));
        }
        double repairFreqScore() {
            long count = Optional.ofNullable(device.getTotalRepairs()).orElse(0);
            return Math.max(0, 30 - count * 8);
        }
        double recentRepairScore() {
            if (device.getLastRepairDate() == null) return 20;
            long days = ChronoUnit.DAYS.between(device.getLastRepairDate(), LocalDate.now());
            if (days <= 30) return 10;
            if (days <= 90) return 15;
            return 20;
        }
        double severityScore() { return 25; }
    }
}
```

- [ ] **Step 3: 创建 DeviceManageController**

```java
package com.repair.modules.device.controller;

import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.modules.device.dto.DeviceVO;
import com.repair.modules.device.entity.Device;
import com.repair.modules.device.service.DeviceManageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class DeviceManageController {

    private final DeviceManageService deviceManageService;

    @GetMapping("/api/device/list")
    public Result<PageResult<DeviceVO>> list(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String deviceType,
            @RequestParam(required = false) Integer riskLevel) {
        return Result.success(deviceManageService.listDevices(page, size, keyword, deviceType, riskLevel));
    }

    @GetMapping("/api/device/{id}")
    public Result<DeviceVO> detail(@PathVariable Long id) {
        return Result.success(deviceManageService.getDevice(id));
    }

    @PostMapping("/api/device")
    public Result<DeviceVO> create(@RequestBody Device device) {
        return Result.success(deviceManageService.createDevice(device));
    }

    @PutMapping("/api/device/{id}")
    public Result<DeviceVO> update(@PathVariable Long id, @RequestBody Device device) {
        return Result.success(deviceManageService.updateDevice(id, device));
    }

    @DeleteMapping("/api/device/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        deviceManageService.deleteDevice(id);
        return Result.success();
    }

    @PostMapping("/api/device/refresh-score")
    public Result<Void> refreshScore() {
        deviceManageService.refreshScore();
        return Result.success();
    }
}
```

- [ ] **Step 4: 创建 DashboardController**

```java
package com.repair.modules.device.controller;

import com.repair.common.Result;
import com.repair.modules.device.dto.DashboardOverviewVO;
import com.repair.modules.device.mapper.DeviceMapper;
import com.repair.modules.plan.mapper.RepairPlanMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequiredArgsConstructor
public class DashboardController {

    private final DeviceMapper deviceMapper;
    private final RepairPlanMapper repairPlanMapper;

    @GetMapping("/api/dashboard/overview")
    public Result<DashboardOverviewVO> overview() {
        List<com.repair.modules.device.entity.Device> allDevices = deviceMapper.selectList(null);

        DashboardOverviewVO vo = new DashboardOverviewVO();
        vo.setTotalDevices((long) allDevices.size());
        vo.setRunningDevices(allDevices.stream().filter(d -> d.getStatus() == 1).count());
        vo.setWarningCount(allDevices.stream().filter(d -> d.getRiskLevel() == 2).count());
        vo.setDangerCount(allDevices.stream().filter(d -> d.getRiskLevel() == 3).count());

        // 平均健康分
        double avg = allDevices.stream()
            .filter(d -> d.getHealthScore() != null)
            .mapToDouble(d -> d.getHealthScore().doubleValue())
            .average().orElse(0);
        vo.setAvgHealthScore(BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP).doubleValue());

        // 近7天维修次数
        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        long recentRepairs = repairPlanMapper.selectCount(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.repair.modules.plan.entity.RepairPlan>()
                .ge(com.repair.modules.plan.entity.RepairPlan::getCreateTime, weekAgo)
        );
        vo.setRecentRepairs(recentRepairs);

        // 健康分布
        long green = allDevices.stream().filter(d -> d.getRiskLevel() == 0).count();
        long yellow = allDevices.stream().filter(d -> d.getRiskLevel() == 1).count();
        long orange = allDevices.stream().filter(d -> d.getRiskLevel() == 2).count();
        long red = allDevices.stream().filter(d -> d.getRiskLevel() == 3).count();
        vo.setHealthDistribution(List.of(
            Map.of("name", "健康", "value", green),
            Map.of("name", "关注", "value", yellow),
            Map.of("name", "预警", "value", orange),
            Map.of("name", "危险", "value", red)
        ));

        return Result.success(vo);
    }
}
```

---

### Task 7: 前端 — 健康仪表盘页面

**Files:**
- Create: `repair-knowledge-web/src/views/dashboard/HealthDashboard.vue`
- Create: `repair-knowledge-web/src/views/dashboard/DeviceDetail.vue`
- Create: `repair-knowledge-web/src/api/dashboard.js`
- Modify: `repair-knowledge-web/src/router/index.js`

- [ ] **Step 1: 创建 API `src/api/dashboard.js`**

```javascript
import request from '@/utils/request'

export function getOverview() {
  return request({ url: '/dashboard/overview', method: 'get' })
}

export function getDeviceList(params) {
  return request({ url: '/device/list', method: 'get', params })
}

export function getDeviceDetail(id) {
  return request({ url: `/device/${id}`, method: 'get' })
}

export function createDevice(data) {
  return request({ url: '/device', method: 'post', data })
}

export function updateDevice(id, data) {
  return request({ url: `/device/${id}`, method: 'put', data })
}

export function deleteDevice(id) {
  return request({ url: `/device/${id}`, method: 'delete' })
}

export function refreshScores() {
  return request({ url: '/device/refresh-score', method: 'post' })
}
```

- [ ] **Step 2: 创建 HealthDashboard.vue**

模板关键结构：
```vue
<template>
  <div class="health-dashboard">
    <!-- 概览卡片 -->
    <el-row :gutter="16" class="overview-cards">
      <el-col :span="4"><div class="stat-card"><div class="stat-value">{{ overview.totalDevices }}</div><div class="stat-label">设备总数</div></div></el-col>
      <el-col :span="5"><div class="stat-card primary"><div class="stat-value">{{ overview.avgHealthScore }}</div><div class="stat-label">平均健康分</div></div></el-col>
      <el-col :span="5"><div class="stat-card danger"><div class="stat-value">{{ overview.dangerCount + overview.warningCount }}</div><div class="stat-label">🔴 需关注设备</div></div></el-col>
      <el-col :span="5"><div class="stat-card"><div class="stat-value">{{ overview.recentRepairs }}</div><div class="stat-label">近7天维修</div></div></el-col>
      <el-col :span="5"><el-button type="primary" @click="refreshScores" :loading="refreshing">刷新评分</el-button></el-col>
    </el-row>

    <!-- ECharts 区域 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :span="8"><div ref="gaugeRef" class="chart-box" /></el-col>
      <el-col :span="8"><div ref="pieRef" class="chart-box" /></el-col>
      <el-col :span="8"><div ref="barRef" class="chart-box" /></el-col>
    </el-row>

    <!-- 设备列表 -->
    <el-card><el-table :data="devices" @row-click="goDetail">...</el-table></el-card>
  </div>
</template>
```

- [ ] **Step 2 (续): HealthDashboard 脚本 — 加载数据 + ECharts 渲染**

```javascript
<script setup>
import { ref, onMounted, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOverview, getDeviceList, refreshScores as apiRefresh } from '@/api/dashboard'

const router = useRouter()
const overview = ref({ totalDevices: 0, avgHealthScore: 0, dangerCount: 0, warningCount: 0, recentRepairs: 0, healthDistribution: [] })
const devices = ref([])
const loading = ref(false)
const refreshing = ref(false)

const gaugeRef = ref(null)
const pieRef = ref(null)
const barRef = ref(null)

onMounted(async () => {
  await loadData()
  nextTick(() => renderCharts())
})

watch(() => overview.value.healthDistribution, () => {
  nextTick(() => renderCharts())
}, { deep: true })

async function loadData() {
  loading.value = true
  try {
    const [overviewRes, deviceRes] = await Promise.all([
      getOverview(), getDeviceList({ page: 1, size: 100 })
    ])
    overview.value = overviewRes.data
    devices.value = deviceRes.data.records || []
  } catch {} finally { loading.value = false }
}

function renderCharts() {
  // 仪表盘
  if (gaugeRef.value) {
    const chart = echarts.init(gaugeRef.value)
    chart.setOption({
      series: [{
        type: 'gauge', center: ['50%', '60%'], radius: '80%',
        min: 0, max: 100, splitNumber: 5,
        axisLine: {
          lineStyle: {
            color: [[0.4, '#ef4444'], [0.6, '#eab308'], [1, '#22c55e']],
            width: 12
          }
        },
        detail: { formatter: '{value}', fontSize: 28, color: '#e2e8f0' },
        data: [{ value: overview.value.avgHealthScore, name: '平均健康分' }]
      }]
    })
  }
  // 饼图
  if (pieRef.value && overview.value.healthDistribution.length > 0) {
    const chart = echarts.init(pieRef.value)
    chart.setOption({
      tooltip: { trigger: 'item' },
      series: [{
        type: 'pie', radius: ['40%', '70%'],
        data: overview.value.healthDistribution,
        color: ['#22c55e', '#eab308', '#f97316', '#ef4444'],
        label: { color: '#94a3b8', fontSize: 12 }
      }]
    })
  }
  // 健康排行榜（取最低5台）
  if (barRef.value) {
    const sorted = [...devices.value].sort((a, b) => a.healthScore - b.healthScore).slice(0, 5)
    const chart = echarts.init(barRef.value)
    chart.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: { type: 'value', max: 100, axisLabel: { color: '#64748b' } },
      yAxis: { type: 'category', data: sorted.map(d => d.deviceName), axisLabel: { color: '#94a3b8', fontSize: 11 } },
      series: [{
        type: 'bar', data: sorted.map(d => ({
          value: d.healthScore,
          itemStyle: { color: d.healthScore >= 80 ? '#22c55e' : d.healthScore >= 60 ? '#eab308' : '#ef4444' }
        }))
      }]
    })
  }
}

function goDetail(row) { router.push(`/device/${row.id}`) }

async function refreshScores() {
  refreshing.value = true
  try {
    await apiRefresh()
    ElMessage.success('评分已刷新')
    await loadData()
  } catch {} finally { refreshing.value = false }
}
</script>
```

- [ ] **Step 3: 创建 DeviceDetail.vue**

核心结构：
```vue
<template>
  <div class="device-detail">
    <el-card>
      <template #header>设备详情 - {{ device.deviceName }}</template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="设备名称">{{ device.deviceName }}</el-descriptions-item>
        <el-descriptions-item label="设备型号">{{ device.deviceModel }}</el-descriptions-item>
        <el-descriptions-item label="制造商">{{ device.manufacturer }}</el-descriptions-item>
        <el-descriptions-item label="安装日期">{{ device.installDate }}</el-descriptions-item>
        <el-descriptions-item label="健康评分">
          <el-tag :type="device.riskLevel === 0 ? 'success' : device.riskLevel === 1 ? 'warning' : 'danger'">
            {{ device.healthScore }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="风险等级">{{ device.riskLevelName }}</el-descriptions-item>
        <el-descriptions-item label="累计维修">{{ device.totalRepairs }}次</el-descriptions-item>
        <el-descriptions-item label="最近维修">{{ device.lastRepairDate || '无' }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <!-- 雷达图：各维度评分 -->
    <el-card class="mt-3"><div ref="radarRef" class="chart-box" /></el-card>
  </div>
</template>
```

雷达图在 mounted 中用 echarts.init(radarRef) 渲染：

```javascript
<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { getDeviceDetail } from '@/api/dashboard'

const route = useRoute()
const device = ref({})
const radarRef = ref(null)

onMounted(async () => {
  try {
    const res = await getDeviceDetail(route.params.id)
    device.value = res.data
    nextTick(() => renderRadar())
  } catch { ElMessage.error('加载失败') }
})

function renderRadar() {
  if (!radarRef.value || !device.value.scoreDetails) return
  const chart = echarts.init(radarRef.value)
  chart.setOption({
    radar: {
      indicator: device.value.scoreDetails.map(d => ({ name: d.name, max: d.weight })),
      axisName: { color: '#94a3b8' },
      splitArea: { areaStyle: { color: ['rgba(56,189,248,0.02)', 'rgba(56,189,248,0.05)'] } }
    },
    series: [{
      type: 'radar', data: [{ value: device.value.scoreDetails.map(d => d.score), name: '评分' }],
      areaStyle: { color: 'rgba(56,189,248,0.2)' },
      lineStyle: { color: '#38bdf8', width: 2 },
      itemStyle: { color: '#38bdf8' }
    }]
  })
}
</script>
```

- [ ] **Step 4: 修改路由**

```javascript
{
  path: '/dashboard',
  name: 'HealthDashboard',
  component: () => import('@/views/dashboard/HealthDashboard.vue'),
  meta: { title: '健康仪表盘' }
},
{
  path: '/device/:id',
  name: 'DeviceDetail',
  component: () => import('@/views/dashboard/DeviceDetail.vue'),
  meta: { title: '设备详情' }
}
```

---

### Task 8: 后端 — 方案生成增强（AI 替换 + PDF）

**Files:**
- Modify: `repair-backend/src/main/java/com/repair/modules/plan/service/RepairPlanService.java`
- Modify: `repair-backend/src/main/java/com/repair/modules/plan/controller/RepairPlanController.java`
- Modify: `repair-backend/pom.xml`

- [ ] **Step 1: pom.xml 添加 iText 依赖**

```xml
<!-- iText PDF -->
<dependency>
    <groupId>com.itextpdf</groupId>
    <artifactId>itext7-core</artifactId>
    <version>8.0.4</version>
    <type>pom</type>
</dependency>
```

- [ ] **Step 2: 替换 RepairPlanService.generatePlan 中的 mock 为 AI 调用**

找到 `buildMockPlan()` 调用（第70行附近），替换为：

```java
// 调用 AI 生成方案
String planJson = generatePlanWithAi(deviceModel, faultDesc, repairLevel, context);
```

新增 AI 生成方法：

```java
private String generatePlanWithAi(String deviceModel, String faultDesc,
                                   Integer repairLevel, String knowledgeContext) {
    String levelName = repairLevel == 2 ? "紧急检修" : repairLevel == 1 ? "大修" : "日常检修";
    
    String prompt = String.format("""
        你是一个设备检修专家。根据以下信息生成检修方案，以JSON格式输出，不要包含markdown标记。
        
        设备型号：%s
        故障描述：%s
        检修等级：%s
        
        参考知识库内容：
        %s
        
        请按以下JSON格式输出：
        {
          "totalEstimatedTime": 预计总分钟数,
          "steps": [
            {
              "stepNo": 1,
              "title": "步骤标题",
              "content": "详细操作说明",
              "tools": ["工具1", "工具2"],
              "estimatedTime": 预计分钟数,
              "safetyWarning": "安全警告（没有则为空字符串）",
              "isKeyStep": true
            }
          ]
        }
        """, deviceModel, faultDesc, levelName, 
        knowledgeContext != null ? knowledgeContext : "无相关知识");
    
    try {
        ChatClient chatClient = chatClientBuilder.build();
        String result = chatClient.prompt().user(prompt).call().content();
        // 清理 ```json ``` 包裹
        result = result.replaceAll("```json\\s*|```\\s*", "").trim();
        return result;
    } catch (Exception e) {
        log.error("AI生成方案失败，回退到mock", e);
        return buildMockPlan(deviceModel, faultDesc, repairLevel);
    }
}
```

需要注入 `ChatClient.Builder`：
```java
private final ChatClient.Builder chatClientBuilder;
```
（在构造函数中添加此参数）

- [ ] **Step 3: 新增 PDF 导出方法**

在 `RepairPlanService` 中新增：

```java
/**
 * 导出检修方案为 PDF
 */
public byte[] exportPdf(Long planId) {
    RepairPlan plan = repairPlanMapper.selectById(planId);
    if (plan == null) throw new BusinessException(404, "方案不存在");

    Map<String, Object> planContent;
    try {
        planContent = new ObjectMapper().readValue(plan.getPlanContent(),
            new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
    } catch (Exception e) {
        throw new BusinessException(500, "方案内容解析失败");
    }

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> steps = (List<Map<String, Object>>) planContent.getOrDefault("steps", new ArrayList<>());

    try (java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream()) {
        com.itextpdf.kernel.pdf.PdfWriter writer = new com.itextpdf.kernel.pdf.PdfWriter(baos);
        com.itextpdf.kernel.pdf.PdfDocument pdf = new com.itextpdf.kernel.pdf.PdfDocument(writer);
        com.itextpdf.layout.Document document = new com.itextpdf.layout.Document(pdf,
            com.itextpdf.kernel.geom.PageSize.A4);

        // 标题
        document.add(new com.itextpdf.layout.element.Paragraph("🔧 检修方案")
            .setFontSize(22).setBold().setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER));
        document.add(new com.itextpdf.layout.element.Paragraph("方案编号: " + plan.getPlanNo())
            .setFontSize(11).setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER));
        document.add(new com.itextpdf.layout.element.Paragraph(" ")
            .setMarginBottom(10));

        // 设备信息表
        com.itextpdf.layout.element.Table infoTable = new com.itextpdf.layout.element.Table(
            new float[]{1, 2, 1, 2});
        infoTable.addCell(createCell("设备型号", true));
        infoTable.addCell(createCell(plan.getDeviceModel(), false));
        infoTable.addCell(createCell("检修等级", true));
        infoTable.addCell(createCell(
            plan.getRepairLevel() == 2 ? "紧急检修" : plan.getRepairLevel() == 1 ? "大修" : "日常检修", false));
        infoTable.addCell(createCell("预计耗时", true));
        int totalTime = planContent.get("totalEstimatedTime") instanceof Number
            ? ((Number) planContent.get("totalEstimatedTime")).intValue() : 0;
        infoTable.addCell(createCell(totalTime + " 分钟", false));
        infoTable.addCell(createCell("生成日期", true));
        infoTable.addCell(createCell(java.time.LocalDate.now().toString(), false));
        document.add(infoTable);
        document.add(new com.itextpdf.layout.element.Paragraph(" "));

        // 步骤
        for (Map<String, Object> step : steps) {
            int stepNo = ((Number) step.getOrDefault("stepNo", 0)).intValue();
            String title = (String) step.getOrDefault("title", "");
            String content = (String) step.getOrDefault("content", "");
            int estTime = ((Number) step.getOrDefault("estimatedTime", 0)).intValue();
            boolean isKey = Boolean.TRUE.equals(step.get("isKeyStep"));
            @SuppressWarnings("unchecked")
            List<String> tools = (List<String>) step.getOrDefault("tools", new ArrayList<>());
            String safetyWarning = (String) step.getOrDefault("safetyWarning", "");

            com.itextpdf.layout.element.Paragraph stepTitle = new com.itextpdf.layout.element.Paragraph(
                "步骤 " + stepNo + ": " + title + " (" + estTime + "分钟)")
                .setFontSize(13).setBold();
            if (isKey) {
                stepTitle.setFontColor(com.itextpdf.kernel.colors.ColorConstants.RED);
            }
            document.add(stepTitle);

            document.add(new com.itextpdf.layout.element.Paragraph(content)
                .setFontSize(11).setMarginLeft(12));

            if (!tools.isEmpty()) {
                document.add(new com.itextpdf.layout.element.Paragraph("工具: " + String.join(", ", tools))
                    .setFontSize(10).setFontColor(com.itextpdf.kernel.colors.ColorConstants.GRAY)
                    .setMarginLeft(12));
            }

            if (org.springframework.util.StringUtils.hasText(safetyWarning)) {
                document.add(new com.itextpdf.layout.element.Paragraph("⚠ " + safetyWarning)
                    .setFontSize(10).setFontColor(com.itextpdf.kernel.colors.ColorConstants.RED)
                    .setMarginLeft(12));
            }

            document.add(new com.itextpdf.layout.element.Paragraph(" "));
        }

        // 签名区
        document.add(new com.itextpdf.layout.element.Paragraph("━".repeat(50))
            .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER));
        document.add(new com.itextpdf.layout.element.Paragraph("安全确认清单")
            .setFontSize(14).setBold().setMarginTop(10));
        document.add(new com.itextpdf.layout.element.Paragraph("☐ 已断电  ☐ 已挂牌  ☐ 工具齐备  ☐ 安全措施已落实")
            .setFontSize(11).setMarginTop(6));
        document.add(new com.itextpdf.layout.element.Paragraph(" ")
            .setMarginTop(20));
        document.add(new com.itextpdf.layout.element.Paragraph(
            "检修员签名: ______________    日期: ______________")
            .setFontSize(11).setMarginTop(10));

        document.close();
        return baos.toByteArray();
    } catch (Exception e) {
        log.error("PDF导出失败 planId={}", planId, e);
        throw new BusinessException(500, "PDF导出失败");
    }
}

private com.itextpdf.layout.element.Cell createCell(String text, boolean isHeader) {
    com.itextpdf.layout.element.Cell cell = new com.itextpdf.layout.element.Cell()
        .setPadding(5)
        .setFontSize(10);
    if (isHeader) {
        cell.setBackgroundColor(com.itextpdf.kernel.colors.ColorConstants.LIGHT_GRAY)
            .setBold();
    }
    cell.add(new com.itextpdf.layout.element.Paragraph(text != null ? text : ""));
    return cell;
}
```

- [ ] **Step 4: 在 RepairPlanController 中新增 PDF 导出端点**

```java
@GetMapping("/api/plan/{id}/export")
public ResponseEntity<byte[]> exportPdf(@PathVariable Long id) {
    byte[] pdfBytes = repairPlanService.exportPdf(id);
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(org.springframework.http.MediaType.APPLICATION_PDF);
    headers.setContentDisposition(org.springframework.http.ContentDisposition.attachment()
        .filename("repair_plan_" + id + ".pdf", java.nio.charset.StandardCharsets.UTF_8).build());
    return ResponseEntity.ok().headers(headers).body(pdfBytes);
}
```

---

### Task 9: 前端 — 方案生成接真实 SSE + PDF 导出按钮

**Files:**
- Modify: `repair-knowledge-web/src/views/workflow/PlanGenerate.vue`
- Modify: `repair-knowledge-web/src/views/workflow/PlanDetail.vue`
- Modify: `repair-knowledge-web/src/api/knowledgebase.js`

- [ ] **Step 1: 在 API 层新增 PDF 导出方法**

`src/api/knowledgebase.js` 添加：

```javascript
export function exportPlanPdf(planId) {
  return request({ url: `/plan/${planId}/export`, method: 'get', responseType: 'blob' })
}
```

- [ ] **Step 2: 改造 PlanGenerate.vue**

核心改动：
1. 表单提交后调用真实 SSE 接口 `POST /api/plan/generate`
2. 使用 EventSource 或 fetch + ReadableStream 处理 SSE 事件
3. 根据 progress 事件更新进度条
4. 根据 end 事件展示真实方案

```javascript
// 替换原 startGenerate 方法
async function startGenerate() {
  generating.value = true; generated.value = true
  try {
    const res = await fetch('/api/plan/generate', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + getToken() },
      body: JSON.stringify({
        deviceModel: form.deviceModel,
        faultDesc: form.faultDesc,
        repairLevel: form.repairLevel === 'emergency' ? 2 : form.repairLevel === 'overhaul' ? 1 : 0
      })
    })
    const reader = res.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      // 解析 SSE 事件
      const events = buffer.split('\n\n')
      buffer = events.pop() || ''
      for (const event of events) {
        for (const line of event.split('\n')) {
          if (line.startsWith('data:')) {
            const data = JSON.parse(line.slice(5))
            handleSseEvent(data)
          }
        }
      }
    }
  } catch (e) {
    ElMessage.error('方案生成失败')
  } finally {
    generating.value = false
  }
}

function handleSseEvent(data) {
  if (data.type === 'progress') {
    // 更新进度
  } else if (data.type === 'end') {
    generatedPlan.value = data.plan
    generatedPlan.value.planId = data.planId
    generatedPlan.value.planNo = data.planNo
  }
}
```

注意需要引入 `getToken`（从 `@/utils/auth` 导入）。

在方案展示结果区增加导出按钮：

```vue
<el-button type="primary" @click="exportPdf" :disabled="!generatedPlan?.planId">
  导出 PDF
</el-button>
```

```javascript
import { exportPlanPdf } from '@/api/knowledgebase'

async function exportPdf() {
  try {
    const res = await exportPlanPdf(generatedPlan.value.planId)
    const url = window.URL.createObjectURL(new Blob([res], { type: 'application/pdf' }))
    const a = document.createElement('a')
    a.href = url
    a.download = `检修方案_${generatedPlan.value.planNo || generatedPlan.value.planId}.pdf`
    a.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('PDF 已导出')
  } catch {
    ElMessage.error('导出失败')
  }
}
```

- [ ] **Step 3: 修改 PlanDetail.vue 增加导出按钮**

在页面合适位置添加：

```vue
<el-button v-if="plan.status >= 1" type="primary" size="small" @click="exportPdf">导出 PDF</el-button>
```

并增加对应的导出方法（同上）。

---

### Task 10: 智能推荐

**Files:**
- Create: `repair-backend/src/main/java/com/repair/modules/recommend/service/RecommendService.java`
- Create: `repair-backend/src/main/java/com/repair/modules/recommend/controller/RecommendController.java`
- Create: `repair-backend/src/main/java/com/repair/modules/recommend/dto/RecommendVO.java`

- [ ] **Step 1: 创建 RecommendVO**

```java
package com.repair.modules.recommend.dto;

import lombok.Data;

@Data
public class RecommendVO {
    private Long id;
    private String type;       // case / plan / knowledge
    private String title;
    private String deviceModel;
    private String faultType;
    private String summary;    // 摘要内容
    private String createTime;
}
```

- [ ] **Step 2: 创建 RecommendService**

```java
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

    /**
     * 推荐相似案例（按 deviceModel + faultType）
     */
    public List<RecommendVO> recommendCases(String deviceModel, String faultType, Long excludeId) {
        LambdaQueryWrapper<RepairCase> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RepairCase::getStatus, 2); // 只推荐已通过案例
        if (excludeId != null) wrapper.ne(RepairCase::getId, excludeId);

        // 排序：同deviceModel且同faultType > 同deviceModel > 同faultType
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

    /**
     * 推荐相似方案（按 deviceModel）
     */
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

    /**
     * 推荐相关知识（按 deviceModel + faultType）
     */
    public List<RecommendVO> recommendKnowledge(String deviceModel, String faultType) {
        LambdaQueryWrapper<KnowledgeDocument> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KnowledgeDocument::getStatus, 1);
        if (deviceModel != null) wrapper.eq(KnowledgeDocument::getDeviceModel, deviceModel);
        wrapper.orderByDesc(KnowledgeDocument::getCreateTime)
            .last("LIMIT 5");

        List<KnowledgeDocument> docs = knowledgeDocumentMapper.selectList(wrapper);
        if (docs.isEmpty() && faultType != null) {
            wrapper = new LambdaQueryWrapper<>();
            wrapper.like(KnowledgeDocument::getContent, faultType)
                .last("LIMIT 5");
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
```

- [ ] **Step 3: 创建 RecommendController**

```java
package com.repair.modules.recommend.controller;

import com.repair.common.Result;
import com.repair.modules.recommend.dto.RecommendVO;
import com.repair.modules.recommend.service.RecommendService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class RecommendController {

    private final RecommendService recommendService;

    @GetMapping("/api/recommend/cases")
    public Result<List<RecommendVO>> recommendCases(
            @RequestParam(required = false) String deviceModel,
            @RequestParam(required = false) String faultType,
            @RequestParam(required = false) Long excludeId) {
        return Result.success(recommendService.recommendCases(deviceModel, faultType, excludeId));
    }

    @GetMapping("/api/recommend/plans")
    public Result<List<RecommendVO>> recommendPlans(
            @RequestParam(required = false) String deviceModel) {
        return Result.success(recommendService.recommendPlans(deviceModel));
    }

    @GetMapping("/api/recommend/knowledge")
    public Result<List<RecommendVO>> recommendKnowledge(
            @RequestParam(required = false) String deviceModel,
            @RequestParam(required = false) String faultType) {
        return Result.success(recommendService.recommendKnowledge(deviceModel, faultType));
    }
}
```

- [ ] **Step 4: 前端 — 案例详情页插入推荐区块**

在 `repair-knowledge-web/src/views/knowledge/Search.vue`（或案例详情组件）中，在案例内容下方增加推荐区：

```vue
<template v-if="recommendations.length > 0">
  <el-divider />
  <div class="recommend-section">
    <h3>🔗 相似案例推荐</h3>
    <p class="recommend-tip" v-if="recommendations.length > 0">
      已有 {{ recommendations.length }} 台同型号设备出现类似故障
    </p>
    <el-card v-for="item in recommendations" :key="item.id" class="recommend-card" shadow="hover" @click="goCase(item)">
      <div class="recommend-header">
        <el-tag size="small">{{ item.faultType }}</el-tag>
        <span class="recommend-device">{{ item.deviceModel }}</span>
      </div>
      <p class="recommend-summary">{{ item.summary }}</p>
    </el-card>
  </div>
</template>
```

并在 `script setup` 中添加：
```javascript
const recommendations = ref([])

async function loadRecommendations(deviceModel, faultType, caseId) {
  try {
    const res = await recommendCases(deviceModel, faultType, caseId)
    recommendations.value = res.data || []
  } catch {}
}
```

---

### Task 11: 集成验证

- [ ] **Step 1: 启动后端**

```bash
cd repair-backend && mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

- [ ] **Step 2: 启动前端**

```bash
cd repair-knowledge-web && npm run dev
```

- [ ] **Step 3: 测试拍照识故障**

1. 访问 `/diagnosis` 页面
2. 上传一张设备故障图片
3. 等待 AI 诊断完成
4. 验证故障类型、置信度、检修建议展示正常
5. 点击"生成检修方案"跳转到方案生成页

- [ ] **Step 4: 测试健康仪表盘**

1. 访问 `/dashboard` 页面
2. 验证概览统计卡片数据正确
3. 验证 ECharts 图表渲染正常
4. 点击设备行进入详情页
5. 验证雷达图展示各维度评分

- [ ] **Step 5: 测试方案生成 + PDF**

1. 访问 `/workflow/plan-generate`
2. 选择设备、填写故障描述
3. 验证 SSE 进度条正常推进
4. 验证 AI 生成的真实方案展示
5. 点击"导出 PDF"，验证 PDF 下载且内容完整

- [ ] **Step 6: 测试智能推荐**

1. 查看任意案例详情
2. 验证下方出现"相似案例推荐"区块
3. 验证推荐语显示"已有 N 台同型号设备..."
4. 点击推荐项跳转查看详情
