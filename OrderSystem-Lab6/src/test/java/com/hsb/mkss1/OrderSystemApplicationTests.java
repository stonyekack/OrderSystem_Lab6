package com.hsb.mkss1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Smoke test of the complete application (real JPA adapter + H2 + sample data + OpenAPI). */
@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureRestTestClient
class OrderSystemApplicationTests {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private RestTestClient rest;

    @Test
    void sampleOrdersAreServed() {
        rest.get().uri("http://localhost:" + port + "/orders").exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> assertThat(body).contains("Alice Example", "Bob Beispiel", "Carla Muster"));
    }

    @Test
    void openApiDocumentDescribesTheApi() {
        rest.get().uri("http://localhost:" + port + "/v3/api-docs").exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> assertThat(body).contains("Order System REST API", "/orders/{orderId}/purchase",
                        "/orders/{orderId}/line-items/{lineItemId}"));
    }
}
