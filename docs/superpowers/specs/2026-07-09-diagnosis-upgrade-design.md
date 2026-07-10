# 拍照识故障升级设计

## 概述

两个改造：
1. **诊断流程拆分为两步** — 多模态模型做图片分析，文本模型做文字诊断，班组长可配置所用模型
2. **二维码扫码拍照** — 检修员在 PC 端生成二维码，手机扫码拍照后上传回 PC 端

---

## 1. 诊断流程拆分

### 现状

`PhotoDiagnosis.vue` → `POST /api/diagnosis/upload` → `DiagnosisService` → `Glm4vService`（一个模型做图片识别+文字诊断）

### 改造后流程

```
拍照上传 → 步骤一：多模态识别 → 步骤二：文字诊断 → 展示结果
               ↓                       ↓
          GLM-4v / 其他视觉模型    DeepSeek / 其他文本模型
```

### 后端改动

#### 新增 `TextDiagnosisService`

- 调用文本模型（DeepSeek，通过 Spring AI 的 ChatClient）
- 输入：`{ faultType, faultLocation, confidence, deviceModel }`
- 输出：`{ faultDescription, possibleCauses[], repairSuggestions[] }`
- Prompt 模板基于现有 `Glm4vService.doDiagnose()` 的诊断部分，去掉图片分析

#### 修改 `DiagnosisService.diagnose()`

```java
// 步骤 1：多模态识别
MultimodalResult visual = multimodalService.analyze(images, deviceModel);
// visual = { faultType, faultLocation, confidence }

// 步骤 2：文字诊断
TextDiagnosisResult text = textDiagnosisService.diagnose(
    visual.getFaultType(), visual.getFaultLocation(),
    visual.getConfidence(), deviceModel
);
// text = { faultDescription, possibleCauses, repairSuggestions }

// 合并结果
DiagnosisVO vo = assembleResult(visual, text, deviceModel, imageUrls);
```

#### `MultimodalService` 重构（原 `Glm4vService`）

- 保留现有 GLM-4v 调用逻辑
- 从 `model_config` 表读取已启用的多模态模型配置（`type = 'chat'` + 模型标识含视觉能力）
- 输出精简为图片分析相关字段，不再包含文字诊断内容

#### 保留已有 API 不变

`POST /api/diagnosis/upload` 的请求/响应格式不变，只是内部逻辑变为两步。

### 前端改动

`PhotoDiagnosis.vue`：
- 点击"开始诊断"后，展示两步进度指示器：
  - 🖼️ 步骤一：图片分析（多模态）— 进度条 + 状态
  - 💬 步骤二：文字诊断（文本模型）— 进度条 + 状态
- 结果展示区不变

### 模型配置权限

当前 `SystemConfig.vue` 和 `ModelConfig.vue` 的 route meta 为 `role: 'admin'`，班组长（supervisor）无法访问。需要改为 `role: 'supervisor'`，使班组长也能配置 AI 模型。

---

## 2. 二维码扫码拍照

### 流程

```
PC 端                          后端                      手机端
  │                             │                         │
  ├─ POST /session/create ─────→│                         │
  │←─ { sessionId } ────────────│                         │
  │                             │                         │
  ├─ 生成二维码 ────────────────│                         │
  │  (含 sessionId)            │                         │
  │                             │                         │
  │                             │                         ├─ 扫码打开 snap.html
  │                             │                         │
  │                             │                         ├─ getUserMedia 调摄像头
  │                             │                         ├─ 拍照 → 预览 → 重拍
  │                             │                         │
  │                             │←─ POST /session/{id}/upload ─┤
  │                             │    (multipart 图片)        │
  │                             │                         │
  ├─ 每 2s GET /session/{id}/photos ─→│                    │
  │←─ [新照片列表] ─────────────   │                         │
  │                             │                         │
  ├─ 照片加入 fileList          │                         │
  ├─ 用户点击"开始诊断"          │                         │
```

### 后端新增

#### `SessionStore` — 临时会话存储

```java
@Component
public class SessionStore {
    private final ConcurrentMap<String, SessionInfo> sessions = new ConcurrentHashMap<>();
    
    public String createSession() { ... }
    public void addPhoto(String sessionId, String filename, byte[] data) { ... }
    public List<PhotoInfo> getPhotos(String sessionId) { ... }
    
    @Scheduled(fixedRate = 600000) // 每 10 分钟清理
    public void cleanup() { ... }  // 删除超过 30 分钟的会话
}

class SessionInfo {
    String sessionId;
    List<PhotoInfo> photos;
    Instant createdAt;
}

class PhotoInfo {
    String filename;
    String url;         // 图片访问 URL
    Instant uploadedAt;
}
```

#### API 端点

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/diagnosis/session/create` | 创建会话，返回 `{ sessionId }` |
| POST | `/api/diagnosis/session/{sessionId}/upload` | 手机上传照片（multipart） |
| GET | `/api/diagnosis/session/{sessionId}/photos` | PC 轮询获取会话中的照片列表 |

图片存储方式：上传到 MinIO（复用现有 MinIO 配置），或暂时存本地文件系统并生成临时访问 URL。

### 前端改动（PC 端）

`PhotoDiagnosis.vue` 新增"手机拍照上传"区域：

- **QR 码生成**：使用 `qrcode` npm 包（`import QRCode from 'qrcode'`），将包含 sessionId 的 URL 编码为 QR 码展示在页面
- **轮询**：创建会话后启动定时器，每 2 秒调用 `GET /session/{sessionId}/photos`
- **照片列表**：新照片自动加入 `fileList`，与直接上传的图片并列显示
- **清理**：开始诊断或关闭页面时停止轮询

### 前端改动（手机端）

`repair-backend/src/main/resources/static/h5/snap.html` — 独立 HTML 页面：

- 扫码打开 → 从 URL 参数读取 sessionId
- 调用 `navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } })` 打开后置摄像头
- 界面：实时预览 → 点击拍照 → 显示照片预览 → 可选重拍 → 点击上传
- 上传：`POST /api/diagnosis/session/{sessionId}/upload` 带 multipart 图片
- 上传成功后显示"上传成功"，可继续拍照

---

## 3. 涉及文件清单

### 诊断流程拆分

| 文件 | 改动 |
|------|------|
| `repair-backend/src/main/java/com/repair/modules/diagnosis/service/TextDiagnosisService.java` | **新建** — 文本模型诊断服务 |
| `repair-backend/src/main/java/com/repair/modules/diagnosis/service/Glm4vService.java` | 重构为多模态分析服务，输出精简 |
| `repair-backend/src/main/java/com/repair/modules/diagnosis/service/DiagnosisService.java` | 修改 diagnose() 为两步调用 |
| `repair-knowledge-web/src/views/diagnosis/PhotoDiagnosis.vue` | 添加两步进度指示器 |
| `repair-knowledge-web/src/router/index.js` | SystemConfig/ModelConfig 路由权限改为 supervisor |

### 二维码扫码拍照

| 文件 | 改动 |
|------|------|
| `repair-backend/src/main/java/com/repair/modules/diagnosis/service/SessionStore.java` | **新建** — 临时会话存储 |
| `repair-backend/src/main/java/com/repair/modules/diagnosis/controller/DiagnosisController.java` | 新增 3 个 session 端点 |
| `repair-backend/src/main/resources/static/h5/snap.html` | **新建** — 手机拍照页 |
| `repair-knowledge-web/src/views/diagnosis/PhotoDiagnosis.vue` | 添加二维码生成 + 轮询逻辑 |
| `repair-knowledge-web/src/api/diagnosis.js` | 新增 session API 调用 |
| `repair-knowledge-web/package.json` | 添加 `qrcode` 依赖 |

---

## 4. 验证方式

1. **诊断拆分**：上传图片 → 点击开始诊断 → 观察两步进度指示器依次完成 → 确认结果与之前一致
2. **模型配置权限**：使用班组长账号登录 → 访问系统配置 → 可看到 AI 模型配置区域
3. **二维码拍照**：
   - PC 端打开 `/diagnosis` → 点击"手机拍照" → 生成 QR 码
   - 手机扫码 → 打开拍照页 → 拍照 → 手动上传
   - PC 端 2 秒内显示新照片
   - 点击"开始诊断" → 正常走诊断流程
