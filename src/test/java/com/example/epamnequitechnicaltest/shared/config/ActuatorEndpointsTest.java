package com.example.epamnequitechnicaltest.shared.config;

import com.example.epamnequitechnicaltest.EpamNequiTechnicalTestApplication;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Contract test for the actuator exposure policy: over real HTTP only
 * {@code /actuator/health} and {@code /actuator/info} are published, every
 * other endpoint (env, beans, ...) stays closed with 404. The context is the
 * real application on a random port; Boot 4's {@code @AutoConfigureWebTestClient}
 * binds the {@link WebTestClient} to the running server.
 */
@SpringBootTest(
        classes = EpamNequiTechnicalTestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class ActuatorEndpointsTest {

    @Autowired
    private WebTestClient webTestClient;

    @Nested
    @DisplayName("health")
    class Health {

        @Test
        @DisplayName("shouldReturnUpWhenHealthEndpointIsCalled")
        void shouldReturnUpWhenHealthEndpointIsCalled() {
            webTestClient.get().uri("/actuator/health")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.status").isEqualTo("UP");
        }
    }

    @Nested
    @DisplayName("info")
    class Info {

        @Test
        @DisplayName("shouldReturnOkWhenInfoEndpointIsCalled")
        void shouldReturnOkWhenInfoEndpointIsCalled() {
            webTestClient.get().uri("/actuator/info")
                    .exchange()
                    .expectStatus().isOk();
        }
    }

    @Nested
    @DisplayName("exposure policy")
    class ExposurePolicy {

        @Test
        @DisplayName("shouldReturnNotFoundWhenEnvEndpointIsRequested")
        void shouldReturnNotFoundWhenEnvEndpointIsRequested() {
            webTestClient.get().uri("/actuator/env")
                    .exchange()
                    .expectStatus().isNotFound();
        }

        @Test
        @DisplayName("shouldReturnNotFoundWhenBeansEndpointIsRequested")
        void shouldReturnNotFoundWhenBeansEndpointIsRequested() {
            webTestClient.get().uri("/actuator/beans")
                    .exchange()
                    .expectStatus().isNotFound();
        }
    }
}