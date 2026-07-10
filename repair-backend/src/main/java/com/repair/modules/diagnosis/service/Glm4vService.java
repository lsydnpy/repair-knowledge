package com.repair.modules.diagnosis.service;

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
            throw new com.repair.common.BusinessException(500, "GLM-4V 未配置，请在系统设置中配置模型");
        }
        return config;
    }

    /**
     * 调用多模态模型进行图片分析（仅视觉识别，不做文字诊断）
     * @param base64Images 图片列表
     * @param deviceModel 设备型号（选填）
     * @param apiKey 前端传入的 API Key（不为空则优先使用，否则读数据库配置）
     * @return AI 返回的分析 JSON 文本（仅含 faultType, confidence, faultLocation）
     */
    public String diagnose(List<String> base64Images, String deviceModel, String apiKey) {
        if (base64Images == null || base64Images.isEmpty()) {
            throw new com.repair.common.BusinessException(400, "至少需要一张图片");
        }

        String effectiveKey;
        String endpoint;
        String modelId;

        if (StringUtils.hasText(apiKey)) {
            effectiveKey = apiKey;
            endpoint = "https://open.bigmodel.cn/api/paas/v4";
            modelId = "glm-4v";
        } else {
            ModelConfig config = getGlm4vConfig();
            effectiveKey = config.getApiKey();
            endpoint = config.getApiEndpoint();
            modelId = config.getModelIdentifier();
        }

        return doDiagnose(base64Images, deviceModel, effectiveKey, endpoint, modelId);
    }

    /**
     * 实际的多模态 API 调用（仅输出图片分析结果）
     */
    private String doDiagnose(List<String> base64Images, String deviceModel,
                               String apiKey, String apiEndpoint, String modelId) {
        List<Map<String, Object>> contentList = new ArrayList<>();

        String prompt = "你是一个专业的设备故障诊断专家。仅分析图片中设备的视觉故障情况，按以下JSON格式输出，不要包含其他内容：\n" +
            "{\n" +
            "  \"faultType\": \"故障类型名称\",\n" +
            "  \"confidence\": 0.95,\n" +
            "  \"faultLocation\": \"故障部位\"\n" +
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
        requestBody.put("model", modelId);
        requestBody.put("messages", List.of(userMessage));
        requestBody.put("temperature", 0.1);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        try {
            String endpoint = apiEndpoint.replaceAll("/+$", "") + "/chat/completions";
            ResponseEntity<String> response = restTemplate.exchange(
                endpoint, HttpMethod.POST,
                new HttpEntity<>(requestBody, headers),
                String.class
            );
            if (response.getStatusCode() == HttpStatusCode.valueOf(200) && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                JsonNode choices = root.path("choices");
                if (choices.isEmpty() || choices.get(0) == null) {
                    log.error("GLM-4V 返回空 choices: {}", response.getBody());
                    throw new com.repair.common.BusinessException(500, "AI诊断服务返回异常");
                }
                String content = choices.get(0).path("message").path("content").asText();
                content = content.replaceAll("```json\\s*|```\\s*", "").trim();
                return content;
            }
            log.error("GLM-4V 返回非200: {}", response.getStatusCode());
            throw new com.repair.common.BusinessException(500, "AI诊断服务调用失败");
        } catch (Exception e) {
            log.error("GLM-4V 调用失败", e);
            throw new com.repair.common.BusinessException(500, "AI诊断服务调用失败");
        }
    }
}
