package com.repair.modules.knowledge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateKnowledgeRequest {
    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题长度不能超过200字")
    private String title;

    @NotBlank(message = "内容不能为空")
    private String content;

    private Integer docType;
    private String deviceModel;
    private String faultType;
}
