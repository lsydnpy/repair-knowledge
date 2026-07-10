package com.repair.modules.chat.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 对话消息表
 */
@Data
@TableName("chat_message")
public class ChatMessage {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long sessionId;

    /** 角色: 0用户 / 1助手 / 2系统 */
    private Integer role;

    private String content;

    /** 类型: 0文本 */
    private Integer messageType;

    /** 图片URL列表(JSON) */
    private String imageUrls;

    private Integer tokenCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableLogic
    private Integer deleted;
}
