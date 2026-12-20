package com.inventory.core.config;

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
                        .title("Inventory Core Service API")
                        .version("v1")
                        .description("""
                                Backend business system for an online retail warehouse.
                                It owns all business rules: stock checks, sales processing, supplier availability \
                                and the purchase request lifecycle (DRAFT -> SUBMITTED -> RECEIVED / CANCELLED).
                                All errors use a common format with a machine readable errorCode."""))
                .servers(List.of(new Server().url("http://localhost:8080").description("Local development")));
    }
}
