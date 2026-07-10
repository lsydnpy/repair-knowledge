package com.repair;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class DeepSeekAiTest {

    @Autowired
    private ChatClient.Builder chatClientBuilder;

    @Test
    public void testDeepSeekChat() {
        System.out.println("====== 测试开始 ======");
        try {
            ChatClient chatClient = chatClientBuilder.build();
            String response = chatClient.prompt()
                    .user("你好，请问你是哪个大模型？")
                    .call()
                    .content();
            System.out.println("DeepSeek Response: " + response);
            System.out.println("====== 测试成功 ======");
        } catch (Exception e) {
            System.err.println("====== 测试失败 ======");
            e.printStackTrace();
        }
    }
}
