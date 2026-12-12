package com.campus.repair.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 文档基础信息：让 Swagger 页面显示项目名和版本，而不是默认的 "OpenAPI definition"。
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI campusRepairOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("校园报修管理系统 API")
                        .version("v1.0.0")
                        .description("第 1 组 · 校园报修管理系统：3 张表、8 个接口（报修单 5 + 分类 3）。"
                                + "统一响应结构 {code, message, data, timestamp}；HTTP 状态固定 200，业务码放在 code 字段。"));
    }
}
