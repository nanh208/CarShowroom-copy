package com.ares.shop.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI aresOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ARES Model Car Shop API")
                        .version("1.0.0")
                        .description("API hệ thống ARES Toys (Showroom xe mô hình, RC Builder, Đấu giá, Ký gửi, Tạp chí, Xưởng dịch vụ & POS)")
                        .contact(new Contact().name("ARES Toys Engineering").email("no-reply@ares.vn")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
