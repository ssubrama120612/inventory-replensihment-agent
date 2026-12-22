package com.inventory.assistant.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI inventoryCoreOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Inventory Agent Service API")
                        .version("v1")
                        .description("""
                                Inventory Agent application
                                """))
                .servers(List.of(new Server().url("http://localhost:8081").description("Local development")));
    }
}
