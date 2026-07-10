package com.repair.modules.file.dto;

import lombok.Data;

/**
 * 文件上传响应 VO — 比实体多 url 字段
 */
@Data
public class SysFileVO {

    private Long id;
    private String fileName;
    private Long fileSize;
    private String fileType;
    private String url;
}
