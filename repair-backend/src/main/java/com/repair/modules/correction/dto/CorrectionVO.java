package com.repair.modules.correction.dto;

import lombok.Data;

/**
 * 修正记录 VO — 含展示字段 sourceTypeName, createByName
 */
@Data
public class CorrectionVO {

    private Long id;
    private Integer sourceType;
    private String sourceTypeName;
    private Long sourceId;
    private String originalContent;
    private String correctedContent;
    private String correctionReason;
    private Long createBy;
    private String createByName;
    private String createTime;
}
