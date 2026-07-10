package com.repair.modules.repaircase.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 案例提交/编辑请求 DTO — 仅暴露允许用户写入的字段
 */
@Data
public class CaseRequest {

    @NotBlank(message = "标题不能为空")
    private String title;

    private String deviceModel;

    private String faultType;

    @NotBlank(message = "故障现象描述不能为空")
    private String faultDesc;

    private String causeAnalysis;

    @NotBlank(message = "处理措施不能为空")
    private String solution;

    private String experience;

    private List<String> images;
}
