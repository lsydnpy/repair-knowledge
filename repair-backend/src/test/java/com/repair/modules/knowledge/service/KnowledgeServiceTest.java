package com.repair.modules.knowledge.service;

import com.repair.modules.knowledge.service.impl.KnowledgeServiceImpl;
import com.repair.modules.knowledge.mapper.KnowledgeDocumentMapper;
import com.repair.modules.knowledge.mapper.SearchHistoryMapper;
import com.repair.modules.user.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 知识检索服务单元测试
 */
@ExtendWith(MockitoExtension.class)
class KnowledgeServiceTest {

    @InjectMocks
    private KnowledgeServiceImpl knowledgeService;

    @Mock
    private KnowledgeDocumentMapper knowledgeDocumentMapper;

    @Mock
    private SearchHistoryMapper searchHistoryMapper;

    @Mock
    private SysUserMapper sysUserMapper;

    @Test
    void contextLoads() {
        // 验证 Mock 环境正确初始化
        assertNotNull(knowledgeService);
    }
}
