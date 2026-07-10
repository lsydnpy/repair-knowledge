# 拍照识故障升级 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 改造拍照识故障功能：诊断拆分为多模态+文本两步模型，新增二维码扫码拍照上传

**Architecture:** 后端 Spring Boot 3 + Spring AI（DeepSeek）+ 现有 MyBatis-Plus，前端 Vue 3 + Element Plus。新增 SessionStore 管理临时上传会话，TextDiagnosisService 调用文本模型，手机端独立 HTML 页面用 getUserMedia 拍照

**Tech Stack:** Spring Boot 3.3, Spring AI 1.0.0-M3, Vue 3.4, Element Plus 2.7, qrcode npm

---

## 文件结构

| 文件 | 操作 | 职责 |
|------|------|------|
| `repair-knowledge-web/src/router/index.js` | 修改 | SystemConfig/ModelConfig 路由权限改为 supervisor |
| `repair-knowledge-web/src/components/common/AppSidebar.vue` | 修改 | 班组长侧边栏添加"系统配置"和"AI大模型配置"菜单 |
| `repair-backend/src/main/java/com/repair/modules/diagnosis/service/SessionStore.java` | 新建 | 临时上传会话管理（内存 Map + 定时清理） |
| `repair-backend/src/main/java/com/repair/modules/diagnosis/controller/SessionController.java` | 新建 | 3 个 session API 端点 |
| `repair-backend/src/main/java/com/repair/modules/diagnosis/service/TextDiagnosisService.java` | 新建 | 调用 DeepSeek 文本模型做文字诊断 |
| `repair-backend/src/main/java/com/repair/modules/diagnosis/service/Glm4vService.java` | 修改 | 精简为纯图片分析输出 |
| `repair-backend/src/main/java/com/repair/modules/diagnosis/service/DiagnosisService.java` | 修改 | 两步诊断流程编排 |
| `repair-knowledge-web/package.json` | 修改 | 添加 qrcode 依赖 |
| `repair-knowledge-web/src/api/diagnosis.js` | 修改 | 新增 session 相关 API |
| `repair-knowledge-web/src/views/diagnosis/PhotoDiagnosis.vue` | 修改 | 两步进度 + 二维码 + 轮询 |
| `repair-backend/src/main/resources/static/h5/snap.html` | 新建 | 手机拍照页 |

---

### Task 1: 路由权限 — 班组长可访问模型配置

**Files:**
- Modify: `repair-knowledge-web/src/router/index.js:219-232`
- Modify: `repair-knowledge-web/src/components/common/AppSidebar.vue:15-89`

- [ ] **Step 1: 修改路由权限**

把 `system-config` 和 `model-config` 两个路由的 `role` 从 `'admin'` 改为 `'supervisor'`：

`router/index.js`:
```js
// 修改前
{ path: 'system-config', ..., meta: { title: '系统配置', icon: 'Setting', role: 'admin' } }
{ path: 'model-config', ..., meta: { title: 'AI大模型配置', icon: 'Cpu', role: 'admin' } }

// 修改后
{ path: 'system-config', ..., meta: { title: '系统配置', icon: 'Setting', role: 'supervisor' } }
{ path: 'model-config', ..., meta: { title: 'AI大模型配置', icon: 'Cpu', role: 'supervisor' } }
```

- [ ] **Step 2: 班组长侧边栏添加菜单项**

`AppSidebar.vue`，在 `<template v-if="userStore.isAdmin">` 菜单项的最后，`</template>` 之前添加：

```html
<el-menu-item index="/admin/model-config">
  <el-icon><Cpu /></el-icon>
  <template #title>AI大模型配置</template>
</el-menu-item>
```

在班组长专属区域（`<template v-else-if="userStore.isSupervisor">`），`/admin/feedback` 菜单项之后添加：

```html
<el-menu-item index="/admin/system-config">
  <el-icon><Setting /></el-icon>
  <template #title>系统配置</template>
</el-menu-item>
<el-menu-item index="/admin/model-config">
  <el-icon><Cpu /></el-icon>
  <template #title>AI大模型配置</template>
</el-menu-item>
```

还需要在 AppSidebar.vue 的 script 中确认 `Cpu` 图标已导入。查看文件开头的 import：

```js
// 确保有
import { Cpu, Setting } from '@element-plus/icons-vue'  // Cpu 可能已有，Setting 应该已有
```

- [ ] **Step 3: 提交**

---

### Task 2: SessionStore — 临时上传会话管理

**Files:**
- Create: `repair-backend/src/main/java/com/repair/modules/diagnosis/service/SessionStore.java`

- [ ] **Step 1: 创建 SessionStore**

```java
package com.repair.modules.diagnosis.service;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

@Slf4j
@Component
public class SessionStore {

    private final ConcurrentMap<String, SessionInfo> sessions = new ConcurrentHashMap<>();

    @Data
    public static class PhotoInfo {
        private String filename;
        private String url;
        private Instant uploadedAt;
    }

    @Data
    public static class SessionInfo {
        private String sessionId;
        private final List<PhotoInfo> photos = new ArrayList<>();
        private Instant createdAt = Instant.now();
    }

    public String createSession() {
        String sessionId = UUID.randomUUID().toString().replace("-", "");
        SessionInfo info = new SessionInfo();
        info.setSessionId(sessionId);
        sessions.put(sessionId, info);
        log.debug("Created upload session: {}", sessionId);
        return sessionId;
    }

    public void addPhoto(String sessionId, String filename, String url) {
        SessionInfo info = sessions.get(sessionId);
        if (info == null) {
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }
        PhotoInfo photo = new PhotoInfo();
        photo.setFilename(filename);
        photo.setUrl(url);
        photo.setUploadedAt(Instant.now());
        info.photos.add(photo);
        log.debug("Photo added to session {}: {}", sessionId, filename);
    }

    public List<PhotoInfo> getPhotos(String sessionId) {
        SessionInfo info = sessions.get(sessionId);
        if (info == null) return List.of();
        return List.copyOf(info.photos);
    }

    /**
     * 每 10 分钟清理超过 30 分钟的会话
     */
    @Scheduled(fixedRate = 600000)
    public void cleanup() {
        Instant cutoff = Instant.now().minusSeconds(1800);
        sessions.entrySet().removeIf(entry -> entry.getValue().getCreatedAt().isBefore(cutoff));
        log.debug("Session cleanup done, active sessions: {}", sessions.size());
    }
}
```

- [ ] **Step 2: 确认 Spring Boot 启用定时任务**

检查启动类（`repair-backend/src/main/java/com/repair/RepairApplication.java`）是否已添加 `@EnableScheduling`，如没有则添加：

```java
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class RepairApplication {
    public static void main(String[] args) {
        SpringApplication.run(RepairApplication.class, args);
    }
}
```

- [ ] **Step 3: 提交**

---

### Task 3: Session API 端点

**Files:**
- Create: `repair-backend/src/main/java/com/repair/modules/diagnosis/controller/SessionController.java`
- Modify: `repair-knowledge-web/src/api/diagnosis.js`（前端 API，放在 Task 7 做）
- Modify: `repair-backend/src/main/java/com/repair/modules/diagnosis/service/DiagnosisService.java`（注入 FileService 已在）

- [ ] **Step 1: 创建 SessionController**

```java
package com.repair.modules.diagnosis.controller;

import com.repair.common.Result;
import com.repair.modules.diagnosis.service.SessionStore;
import com.repair.modules.file.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class SessionController {

    private final SessionStore sessionStore;
    private final FileService fileService;

    @PostMapping("/api/diagnosis/session/create")
    public Result<Map<String, String>> createSession() {
        String sessionId = sessionStore.createSession();
        return Result.success(Map.of("sessionId", sessionId));
    }

    @PostMapping("/api/diagnosis/session/{sessionId}/upload")
    public Result<Void> uploadPhoto(
            @PathVariable String sessionId,
            @RequestParam("image") MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return Result.error(400, "请上传图片");
        }
        try {
            var fileVo = fileService.upload(image, 2);
            sessionStore.addPhoto(sessionId, image.getOriginalFilename(), fileVo.getUrl());
            return Result.success(null);
        } catch (Exception e) {
            return Result.error(500, "图片上传失败: " + e.getMessage());
        }
    }

    @GetMapping("/api/diagnosis/session/{sessionId}/photos")
    public Result<List<SessionStore.PhotoInfo>> getPhotos(@PathVariable String sessionId) {
        return Result.success(sessionStore.getPhotos(sessionId));
    }
}
```

- [ ] **Step 2: 提交**

---

### Task 4: TextDiagnosisService — 文本模型诊断

**Files:**
- Create: `repair-backend/src/main/java/com/repair/modules/diagnosis/service/TextDiagnosisService.java`

- [ ] **Step 1: 创建 TextDiagnosisService**

使用 Spring AI 的 ChatClient 调用 DeepSeek（已有 `spring.ai.openai.api-key` 配置）。

```java
package com.repair.modules.diagnosis.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TextDiagnosisService {

    private final ChatClient.Builder chatClientBuilder;
    private final ObjectMapper objectMapper;

    /**
     * 根据图片分析结果生成文字诊断
     * @param faultType 故障类型（来自多模态分析）
     * @param faultLocation 故障部位
     * @param confidence 置信度
     * @param deviceModel 设备型号
     * @return 诊断结果 JSON 字符串
     */
    public String diagnose(String faultType, String faultLocation, Double confidence, String deviceModel) {
        String prompt = buildPrompt(faultType, faultLocation, confidence, deviceModel);

        String response = chatClientBuilder.build()
            .prompt(prompt)
            .call()
            .content();

        log.debug("Text diagnosis response: {}", response);
        return response;
    }

    private String buildPrompt(String faultType, String faultLocation, Double confidence, String deviceModel) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一个专业的设备故障诊断专家。");
        if (deviceModel != null && !deviceModel.isBlank()) {
            sb.append("设备型号：").append(deviceModel).append("。");
        }
        sb.append("基于以下图片分析结果，生成详细的故障诊断报告。\n\n");
        sb.append("图片分析结果：\n");
        sb.append("- 故障类型：").append(faultType != null ? faultType : "未知").append("\n");
        sb.append("- 故障部位：").append(faultLocation != null ? faultLocation : "未知").append("\n");
        sb.append("- 置信度：").append(String.format("%.0f%%", confidence != null ? confidence * 100 : 0)).append("\n\n");
        sb.append("请输出以下 JSON 格式（不要包含其他内容）：\n");
        sb.append("{\n");
        sb.append("  \"faultDescription\": \"故障现象描述，基于图片分析结果进行详细说明\",\n");
        sb.append("  \"possibleCauses\": [\"原因1\", \"原因2\", \"原因3\"],\n");
        sb.append("  \"repairSuggestions\": [\n");
        sb.append("    {\"step\": \"操作步骤描述\", \"tools\": [\"工具1\"], \"spareParts\": [\"备件1\"]}\n");
        sb.append("  ]\n");
        sb.append("}");
        return sb.toString();
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd repair-backend
mvn compile -q
```

- [ ] **Step 3: 提交**

---

### Task 5: 重构 Glm4vService — 精简为纯图片分析

**Files:**
- Modify: `repair-backend/src/main/java/com/repair/modules/diagnosis/service/Glm4vService.java`

- [ ] **Step 1: 修改 doDiagnose 方法的 prompt**

将 prompt 中的 JSON 输出从全部字段精简为仅图片分析结果：

```java
// 修改前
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

// 修改后
String prompt = "你是一个专业的设备故障诊断专家。仅分析图片中设备的视觉故障情况，按以下JSON格式输出，不要包含其他内容：\n" +
    "{\n" +
    "  \"faultType\": \"故障类型名称\",\n" +
    "  \"confidence\": 0.95,\n" +
    "  \"faultLocation\": \"故障部位\"\n" +
    "}";
```

- [ ] **Step 2: 提交**

---

### Task 6: 修改 DiagnosisService — 两步诊断流程

**Files:**
- Modify: `repair-backend/src/main/java/com/repair/modules/diagnosis/service/DiagnosisService.java`

- [ ] **Step 1: 修改 diagnose 方法为两步调用**

注入 `TextDiagnosisService`，修改 `diagnose()` 方法：

```java
// 新增依赖
private final TextDiagnosisService textDiagnosisService;

// 修改 diagnose 方法的 GLM-4v 调用部分（从 line 60 起）
// 修改前：
try {
    String aiResult = glm4vService.diagnose(base64List, deviceModel, apiKey);
    if (aiResult == null) { ... }

    Map<String, Object> aiJson = objectMapper.readValue(aiResult, ...);

    String faultType = (String) aiJson.getOrDefault("faultType", "");
    Double confidence = ...;

    List<Map<String, Object>> suggestionsRaw = ...;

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

} catch (Exception e) { ... }

// 修改后：
try {
    // 步骤 1：多模态图片分析
    String visualResult = glm4vService.diagnose(base64List, deviceModel, apiKey);
    if (visualResult == null) {
        record.setStatus(2);
        diagnosisRecordMapper.updateById(record);
        return toVO(record);
    }

    Map<String, Object> visualJson = objectMapper.readValue(visualResult,
        new TypeReference<Map<String, Object>>() {});

    String faultType = (String) visualJson.getOrDefault("faultType", "");
    Double confidence = visualJson.get("confidence") instanceof Number
        ? ((Number) visualJson.get("confidence")).doubleValue() : 0.0;
    String faultLocation = (String) visualJson.getOrDefault("faultLocation", "");

    // 更新基本故障信息
    record.setFaultType(faultType);
    record.setConfidence(BigDecimal.valueOf(confidence));
    diagnosisRecordMapper.updateById(record);

    // 步骤 2：文字诊断
    String textResult = textDiagnosisService.diagnose(faultType, faultLocation, confidence, deviceModel);

    Map<String, Object> textJson = objectMapper.readValue(textResult,
        new TypeReference<Map<String, Object>>() {});

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> suggestionsRaw = (List<Map<String, Object>>) textJson.getOrDefault("repairSuggestions", new ArrayList<>());

    Map<String, Object> resultMap = new HashMap<>();
    resultMap.put("faultDescription", textJson.getOrDefault("faultDescription", ""));
    resultMap.put("faultLocation", faultLocation);
    resultMap.put("possibleCauses", textJson.getOrDefault("possibleCauses", new ArrayList<>()));
    record.setDiagnosisResult(objectMapper.writeValueAsString(resultMap));
    record.setRepairSuggestions(objectMapper.writeValueAsString(suggestionsRaw));
    record.setStatus(1);
    diagnosisRecordMapper.updateById(record);

} catch (Exception e) {
    log.error("AI诊断失败 diagnosisId={}", diagnosisId, e);
    record.setStatus(2);
    diagnosisRecordMapper.updateById(record);
}
```

注意：`DiagnosisService` 构造函数（`@RequiredArgsConstructor`）会自动注入 `TextDiagnosisService`，无需修改构造函数。

- [ ] **Step 2: 提交**

---

### Task 7: 前端 — Session API + qrcode 依赖

**Files:**
- Modify: `repair-knowledge-web/package.json`
- Modify: `repair-knowledge-web/src/api/diagnosis.js`

- [ ] **Step 1: 安装 qrcode 依赖**

```bash
cd repair-knowledge-web
npm install qrcode
npm install -D @types/qrcode  # TypeScript 类型（可选，JS 项目不需要）
```

- [ ] **Step 2: 添加 session API 到 diagnosis.js**

`repair-knowledge-web/src/api/diagnosis.js`，在文件末尾添加：

```javascript
export function createUploadSession() {
  return request({ url: '/diagnosis/session/create', method: 'post' })
}

export function uploadMobilePhoto(sessionId, file) {
  const formData = new FormData()
  formData.append('image', file)
  return request({
    url: `/diagnosis/session/${sessionId}/upload`,
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function getSessionPhotos(sessionId) {
  return request({ url: `/diagnosis/session/${sessionId}/photos`, method: 'get' })
}
```

- [ ] **Step 3: 提交**

---

### Task 8: PhotoDiagnosis.vue — 两步进度 + 二维码 + 轮询

**Files:**
- Modify: `repair-knowledge-web/src/views/diagnosis/PhotoDiagnosis.vue`

- [ ] **Step 1: 在 script setup 中添加新导入和状态**

在 `import` 部分添加：
```javascript
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
// 新增：
import QRCode from 'qrcode'
import { createUploadSession, getSessionPhotos } from '@/api/diagnosis'
```

在 `const diagnosisResult = ref(null)` 之后添加：
```javascript
// 二维码 & 手机上传
const showQrSection = ref(false)
const qrCodeDataUrl = ref('')
const sessionId = ref('')
const sessionPollTimer = ref(null)
const qrUrl = computed(() => {
  if (!sessionId.value) return ''
  return `${window.location.origin}/h5/snap.html?session=${sessionId.value}`
})
```

在 `const loading = ref(false)` 之后添加：
```javascript
// 诊断步骤状态
const diagnosisStep = ref(0) // 0=未开始, 1=图片分析中, 2=文字诊断中, 3=完成
```

- [ ] **Step 2: 添加二维码生成和轮询方法**

在 `resetDiagnosis` 函数之前添加：
```javascript
async function startMobileUpload() {
  try {
    const res = await createUploadSession()
    sessionId.value = res.data.sessionId
    // 将 qrUrl 生成二维码
    QRCode.toDataURL(qrUrl.value, { width: 200, margin: 2 })
      .then(url => { qrCodeDataUrl.value = url })
    showQrSection.value = true
    // 开始轮询
    sessionPollTimer.value = setInterval(async () => {
      try {
        const res = await getSessionPhotos(sessionId.value)
        const photos = res.data || []
        // 找到不在当前 fileList 中的新照片
        photos.forEach(p => {
          const exists = fileList.value.some(f => f.url === p.url)
          if (!exists) {
            fileList.value.push({
              name: p.filename || `photo-${Date.now()}.jpg`,
              url: p.url,
              status: 'success'
            })
          }
        })
      } catch (e) {
        console.error('Poll session photos failed:', e)
      }
    }, 2000)
  } catch (e) {
    ElMessage.error('创建上传会话失败')
  }
}

function stopPolling() {
  if (sessionPollTimer.value) {
    clearInterval(sessionPollTimer.value)
    sessionPollTimer.value = null
  }
}

onUnmounted(() => { stopPolling() })
```

- [ ] **Step 3: 修改 startDiagnosis 添加步骤状态**

修改 `startDiagnosis` 函数：
```javascript
async function startDiagnosis() {
  stopPolling() // 停止轮询
  loading.value = true
  diagnosisStep.value = 1 // 图片分析中
  try {
    const files = fileList.value.map(f => f.raw || f)
    // 暂时不用步骤间回调，后端完成两步后统一返回
    const res = await uploadDiagnosis(files, deviceModel.value)
    diagnosisStep.value = 3 // 完成
    diagnosisResult.value = res.data
  } catch (e) {
    ElMessage.error('诊断失败：' + (e.message || '服务异常'))
    diagnosisStep.value = 0
  } finally {
    loading.value = false
  }
}
```

- [ ] **Step 4: 在模板中添加两步进度指示器**

在上传区域和"开始诊断"按钮之间（在 `<el-button type="primary" ... @click="startDiagnosis"` 之前）添加：

```html
<!-- 两步进度指示器 -->
<div v-if="diagnosisStep > 0 && !diagnosisResult" class="step-progress">
  <div class="step-item" :class="{ active: diagnosisStep >= 1, done: diagnosisStep > 1 }">
    <div class="step-icon">
      <span v-if="diagnosisStep > 1">✓</span>
      <span v-else>🖼️</span>
    </div>
    <div class="step-info">
      <div class="step-label">步骤一：图片分析</div>
      <div class="step-desc">多模态模型识别故障</div>
      <el-progress v-if="diagnosisStep === 1" :percentage="80" :stroke-width="4" :show-text="false" status="active" />
      <el-progress v-else :percentage="100" :stroke-width="4" :show-text="false" status="success" />
    </div>
  </div>
  <div class="step-arrow">↓</div>
  <div class="step-item" :class="{ active: diagnosisStep >= 2, done: diagnosisStep > 2 }">
    <div class="step-icon">
      <span v-if="diagnosisStep > 2">✓</span>
      <span v-else-if="diagnosisStep >= 2">💬</span>
      <span v-else>💬</span>
    </div>
    <div class="step-info">
      <div class="step-label">步骤二：文字诊断</div>
      <div class="step-desc">生成故障描述与建议</div>
      <el-progress v-if="diagnosisStep === 2" :percentage="60" :stroke-width="4" :show-text="false" status="active" />
      <el-progress v-else-if="diagnosisStep > 2" :percentage="100" :stroke-width="4" :show-text="false" status="success" />
      <el-progress v-else :percentage="0" :stroke-width="4" :show-text="false" />
    </div>
  </div>
</div>
```

注：由于当前后端是同步返回，前端无法区分步骤一结束/步骤二开始的精确时刻。上述代码中 `diagnosisStep` 的变化在 `startDiagnosis` 中：
- `diagnosisStep = 1` 在 API 调用前设置
- `diagnosisStep = 3` 在成功返回后设置
- 如需更精细的步骤显示，可改为后端异步 + 轮询模式，但当前同步方式已经能展示"分析中→完成"的视觉反馈

- [ ] **Step 5: 在模板中添加二维码区域**

在设备型号选择器和开始诊断按钮之间添加：

```html
<!-- 手机拍照上传 -->
<div class="mt-3">
  <el-button v-if="!showQrSection" size="small" @click="startMobileUpload">
    📱 手机拍照上传
  </el-button>
  <div v-else class="qr-section">
    <img :src="qrCodeDataUrl" alt="QR Code" class="qr-code" />
    <p class="qr-tip">请用手机扫描二维码拍照上传</p>
    <el-button size="small" @click="stopPolling(); showQrSection = false">关闭</el-button>
  </div>
</div>
```

- [ ] **Step 6: 添加对应 CSS**

在 `<style scoped>` 中添加：
```css
.step-progress { max-width: 400px; margin: 16px auto; text-align: left; }
.step-item { display: flex; align-items: flex-start; gap: 12px; padding: 12px; border-radius: 8px; border: 1px solid var(--sc-border, rgba(56,189,248,0.12)); opacity: 0.5; transition: all 0.3s; }
.step-item.active { opacity: 1; border-color: #3b82f6; background: rgba(59,130,246,0.06); }
.step-item.done { opacity: 1; border-color: #22c55e; background: rgba(34,197,94,0.06); }
.step-icon { font-size: 20px; width: 32px; height: 32px; border-radius: 50%; display: flex; align-items: center; justify-content: center; background: rgba(59,130,246,0.1); flex-shrink: 0; }
.step-item.done .step-icon { background: rgba(34,197,94,0.1); }
.step-info { flex: 1; min-width: 0; }
.step-label { font-size: 13px; font-weight: 600; margin-bottom: 2px; }
.step-desc { font-size: 11px; color: #64748b; margin-bottom: 6px; }
.step-arrow { text-align: center; color: #64748b; font-size: 14px; line-height: 1; }
.qr-section { text-align: center; padding: 12px; }
.qr-code { width: 160px; height: 160px; border-radius: 8px; }
.qr-tip { font-size: 12px; color: #64748b; margin: 8px 0; }
```

- [ ] **Step 7: 提交**

---

### Task 9: 手机拍照页面 snap.html

**Files:**
- Create: `repair-backend/src/main/resources/static/h5/snap.html`

- [ ] **Step 1: 创建 snap.html**

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
<title>拍照上传</title>
<style>
  * { margin: 0; padding: 0; box-sizing: border-box; }
  body { font-family: -apple-system, BlinkMacSystemFont, sans-serif; background: #000; color: #fff; min-height: 100vh; display: flex; flex-direction: column; }
  .header { padding: 16px; text-align: center; font-size: 16px; font-weight: 600; background: #111; }
  .view-container { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; position: relative; overflow: hidden; }
  video { width: 100%; max-height: 70vh; object-fit: cover; }
  canvas { display: none; }
  .preview-img { width: 100%; max-height: 70vh; object-fit: contain; }
  .controls { display: flex; gap: 16px; padding: 20px; justify-content: center; background: #111; }
  .btn { padding: 12px 32px; border: none; border-radius: 24px; font-size: 16px; cursor: pointer; font-weight: 600; }
  .btn-capture { background: #fff; color: #000; }
  .btn-retake { background: #333; color: #fff; }
  .btn-upload { background: #3b82f6; color: #fff; }
  .btn-upload:disabled { opacity: 0.5; }
  .status { text-align: center; padding: 12px; font-size: 13px; color: #94a3b8; }
  .status.success { color: #22c55e; }
  .status.error { color: #ef4444; }
</style>
</head>
<body>
<div class="header">📸 拍照上传</div>
<div class="view-container" id="viewContainer">
  <video id="video" autoplay playsinline></video>
  <img id="preview" class="preview-img" style="display:none;" />
  <canvas id="canvas"></canvas>
</div>
<div class="status" id="status">请允许摄像头访问</div>
<div class="controls" id="controls">
  <button class="btn btn-capture" id="captureBtn">拍照</button>
  <button class="btn btn-retake" id="retakeBtn" style="display:none;">重拍</button>
  <button class="btn btn-upload" id="uploadBtn" style="display:none;" disabled>上传中...</button>
</div>

<script>
const params = new URLSearchParams(window.location.search);
const sessionId = params.get('session');
if (!sessionId) {
  document.getElementById('status').textContent = '❌ 无效的会话';
  document.getElementById('status').className = 'status error';
}

const video = document.getElementById('video');
const preview = document.getElementById('preview');
const canvas = document.getElementById('canvas');
const captureBtn = document.getElementById('captureBtn');
const retakeBtn = document.getElementById('retakeBtn');
const uploadBtn = document.getElementById('uploadBtn');
const statusEl = document.getElementById('status');

let capturedBlob = null;
let stream = null;

// 启动摄像头
async function startCamera() {
  try {
    stream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: 'environment', width: { ideal: 1920 }, height: { ideal: 1080 } }
    });
    video.srcObject = stream;
    statusEl.textContent = '对准设备拍照';
    statusEl.className = 'status';
  } catch (e) {
    statusEl.textContent = '❌ 无法访问摄像头: ' + e.message;
    statusEl.className = 'status error';
    captureBtn.disabled = true;
  }
}
startCamera();

// 拍照
captureBtn.addEventListener('click', () => {
  canvas.width = video.videoWidth;
  canvas.height = video.videoHeight;
  canvas.getContext('2d').drawImage(video, 0, 0);
  canvas.toBlob((blob) => {
    capturedBlob = blob;
    preview.src = URL.createObjectURL(blob);
    preview.style.display = 'block';
    video.style.display = 'none';
    captureBtn.style.display = 'none';
    retakeBtn.style.display = 'inline-block';
    uploadBtn.style.display = 'inline-block';
    uploadBtn.textContent = '上传';
    uploadBtn.disabled = false;
    statusEl.textContent = '确认照片，点击上传';
    statusEl.className = 'status';
    // 停止摄像头
    if (stream) stream.getTracks().forEach(t => t.stop());
  }, 'image/jpeg', 0.85);
});

// 重拍
retakeBtn.addEventListener('click', () => {
  capturedBlob = null;
  preview.src = '';
  preview.style.display = 'none';
  video.style.display = 'block';
  captureBtn.style.display = 'inline-block';
  retakeBtn.style.display = 'none';
  uploadBtn.style.display = 'none';
  uploadBtn.disabled = true;
  statusEl.textContent = '对准设备拍照';
  statusEl.className = 'status';
  startCamera();
});

// 上传
uploadBtn.addEventListener('click', async () => {
  if (!capturedBlob || !sessionId) return;
  uploadBtn.disabled = true;
  uploadBtn.textContent = '上传中...';
  statusEl.textContent = '正在上传...';
  const formData = new FormData();
  formData.append('image', capturedBlob, `photo-${Date.now()}.jpg`);
  try {
    const BASE = window.location.origin;
    const res = await fetch(`${BASE}/api/diagnosis/session/${sessionId}/upload`, {
      method: 'POST', body: formData
    });
    if (res.ok) {
      statusEl.textContent = '✅ 上传成功！可继续拍照';
      statusEl.className = 'status success';
      // 重置，可继续拍下一张
      capturedBlob = null;
      preview.src = '';
      preview.style.display = 'none';
      video.style.display = 'block';
      captureBtn.style.display = 'inline-block';
      captureBtn.textContent = '继续拍照';
      retakeBtn.style.display = 'none';
      uploadBtn.style.display = 'none';
      startCamera();
    } else {
      const err = await res.json();
      statusEl.textContent = '❌ 上传失败: ' + (err.message || '未知错误');
      statusEl.className = 'status error';
      uploadBtn.disabled = false;
      uploadBtn.textContent = '上传';
    }
  } catch (e) {
    statusEl.textContent = '❌ 网络错误: ' + e.message;
    statusEl.className = 'status error';
    uploadBtn.disabled = false;
    uploadBtn.textContent = '上传';
  }
});
</script>
</body>
</html>
```

- [ ] **Step 2: 提交**

---

## 验证

1. **权限验证**：用班组长账号登录 → 左侧菜单出现"系统配置"和"AI大模型配置" → 可配置模型
2. **两步诊断验证**：上传图片 → 点击开始诊断 → 观察两步进度指示器（虽然因同步调用无法精确区分，但能看到进度变化） → 诊断结果与之前一致
3. **二维码验证**：
   - 打开 `/diagnosis` → 点击"📱 手机拍照上传" → 显示二维码
   - 手机扫码 → 打开拍照页 → 拍照 → 手动上传
   - PC 端 2 秒内显示新照片在列表中
   - 点击"开始诊断" → 正常诊断
