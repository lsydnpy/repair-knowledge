package com.repair.modules.knowledge.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateKnowledgeRequest {
    @Size(max = 200, message = "标题长度不能超过200字")
    private String title;

    private String content;
    private Integer docType;
    private String deviceModel;
    private String faultType;
}
