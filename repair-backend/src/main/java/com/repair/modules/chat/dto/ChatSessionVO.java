package com.repair.modules.chat.dto;

import lombok.Data;

/**
 * 会话列表 VO — 比实体多 lastMessage 字段
 */
@Data
public class ChatSessionVO {

    private Long id;
    private String sessionNo;
    private String title;
    private String modelId;
    private Integer messageCount;
    private String lastMessage;
    private String createTime;
    private String updateTime;
}
