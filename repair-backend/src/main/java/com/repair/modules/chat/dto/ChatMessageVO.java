package com.repair.modules.chat.dto;

import lombok.Data;
import java.util.List;

/**
 * 对话消息响应 VO — 含 roleName 和 references，对应 GET /api/chat/session/{id}/messages
 */
@Data
public class ChatMessageVO {

    private Long id;
    private Integer role;
    private String roleName;
    private String content;
    private List<Reference> references;
    private Integer tokenCount;
    private String createTime;

    @Data
    public static class Reference {
        private Long id;
        private String title;
    }
}
