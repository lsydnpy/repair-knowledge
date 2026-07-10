package com.repair.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 通用文件访问
        registry.addResourceHandler("/files/**")
                .addResourceLocations("file:./uploads/");

        // 摩托车维修手册图片访问
        registry.addResourceHandler("/motorcycle_images/**")
                .addResourceLocations("file:./images/motorcycle_images/");
    }
}
