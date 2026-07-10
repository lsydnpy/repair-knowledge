package com.repair.modules.system.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("model_config")
public class ModelConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String modelId;

    private String modelName;

    private String type;

    private String accessType;

    private String apiEndpoint;

    private String apiKey;

    private String modelIdentifier;

    private String params;

    @TableField("is_default")
    private Integer defaultFlag;

    @TableField("is_enabled")
    private Integer enabledFlag;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
