package com.hsb.mkss1.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** General API information shown in the OpenAPI document and in Swagger UI (/swagger-ui.html). */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI orderSystemOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Order System REST API")
                        .description("""
                                REST API of the online shop's order system: create orders, manage their line items \
                                and purchase them.

                                Errors are reported as RFC 9457 problem details (application/problem+json): \
                                404 = resource not found, 409 = action not allowed in the order's current status, \
                                400 = invalid input.""")
                        .version("1.0.0")
                        .contact(new Contact().name("TODO: your name").email("todo@example.org")
                                .url("https://www.hs-bremen.de"))
                        .license(new License().name("Apache 2.0").url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local development server")));
    }
}
