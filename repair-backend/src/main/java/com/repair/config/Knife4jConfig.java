package com.repair.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("设备检修知识检索与作业辅助系统 API")
                .description("摩托车发动机维修知识库管理、AI智能问答、检修方案生成")
                .version("1.0.0")
                .contact(new Contact()
                    .name("Repair System Team")
                    .email("admin@repair.com")))
            .schemaRequirement("Bearer", new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("JWT Token 认证，格式: Bearer {token}"))
            .addSecurityItem(new SecurityRequirement().addList("Bearer"));
    }
}
