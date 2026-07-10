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
    /** 图片URL列表(JSON) */
    private String imageUrls;
    private String faultType;
    private BigDecimal confidence;
    /** AI诊断详细结果(JSON) */
    private String diagnosisResult;
    /** 检修建议(JSON) */
    private String repairSuggestions;
    private Integer status;
    private Long createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
