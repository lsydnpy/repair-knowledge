package com.repair.modules.diagnosis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TextDiagnosisService {

    private final ChatClient.Builder chatClientBuilder;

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
