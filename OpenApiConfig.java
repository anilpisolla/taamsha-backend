package com.taamsha.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Generates interactive Swagger UI at /swagger-ui/index.html
 * Accessible without authentication for developer convenience.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI taamshaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Taamsha Village Portal API")
                        .description("""
                                Digital encyclopedia and resource portal for Taamsha village,
                                Nirmal District, Telangana. Supports bilingual content (Telugu + English)
                                across four user roles: Farmers, Students, Children, and Youth.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Taamsha Portal Team")
                                .email("admin@taamsha.in"))
                        .license(new License()
                                .name("Private — Taamsha Village")
                                .url("https://taamsha.in")))
                .servers(List.of(
                        new Server().url("/api").description("Current server"),
                        new Server().url("http://localhost:8080/api").description("Local development")))
                .addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"))
                .components(new Components()
                        .addSecuritySchemes("Bearer Authentication",
                                new SecurityScheme()
                                        .name("Bearer Authentication")
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Paste your JWT access token here")));
    }
}
