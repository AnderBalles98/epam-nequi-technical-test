package com.example.epamnequitechnicaltest.shared.exception;

import com.example.epamnequitechnicaltest.franchise.controller.FranchiseController;
import com.example.epamnequitechnicaltest.franchise.service.FranchiseService;
import com.example.epamnequitechnicaltest.franchise.service.TopStockProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.resource.NoResourceFoundException;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@WebFluxTest(FranchiseController.class)
@Import(GlobalExceptionHandler.class)
class GlobalExceptionHandlerTest {

    private static final String FRANCHISES_PATH = "/api/v1/franchises";

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private FranchiseService franchiseService;

    @MockitoBean
    private TopStockProductService topStockProductService;

    @Nested
    @DisplayName("handleValidationErrors")
    class HandleValidationErrors {

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus400AndFieldErrorsWhenRequestBodyIsInvalid")
        void shouldReturnProblemDetailWithStatus400AndFieldErrorsWhenRequestBodyIsInvalid() {
            webTestClient.post()
                    .uri(FRANCHISES_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"   \"}")
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(400)
                    .jsonPath("$.title").isNotEmpty()
                    .jsonPath("$.detail").isNotEmpty()
                    .jsonPath("$.errors[0].field").isEqualTo("name")
                    .jsonPath("$.errors[0].message").isNotEmpty();

            verify(franchiseService, times(0)).createFranchise(any());
        }
    }

    @Nested
    @DisplayName("handleResourceNotFound")
    class HandleResourceNotFound {

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus404WhenResourceIsNotFound")
        void shouldReturnProblemDetailWithStatus404WhenResourceIsNotFound() {
            when(franchiseService.getAllFranchises())
                    .thenReturn(Mono.error(new ResourceNotFoundException("Franchise", 99L)));

            webTestClient.get()
                    .uri(FRANCHISES_PATH)
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(404)
                    .jsonPath("$.title").isNotEmpty()
                    .jsonPath("$.detail").value(detail ->
                            org.junit.jupiter.api.Assertions.assertTrue(
                                    String.valueOf(detail).contains("Franchise")))
                    .jsonPath("$.resource").isEqualTo("Franchise")
                    .jsonPath("$.id").isEqualTo(99);

            verify(franchiseService, times(1)).getAllFranchises();
        }
    }

    @Nested
    @DisplayName("handleNoResourceFound")
    class HandleNoResourceFound {

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus404WhenPathIsNotMapped")
        void shouldReturnProblemDetailWithStatus404WhenPathIsNotMapped() {
            webTestClient.get()
                    .uri("/api/v1/does-not-exist")
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(404)
                    .jsonPath("$.title").isEqualTo("Not Found")
                    .jsonPath("$.detail").isEqualTo("No resource found for this path");
        }
    }

    @Nested
    @DisplayName("handleUnexpectedError")
    class HandleUnexpectedError {

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus500AndNoInternalDetailsWhenUnexpectedErrorOccurs")
        void shouldReturnProblemDetailWithStatus500AndNoInternalDetailsWhenUnexpectedErrorOccurs() {
            when(franchiseService.getAllFranchises())
                    .thenReturn(Mono.error(new IllegalStateException("db down - secret internal detail")));

            webTestClient.get()
                    .uri(FRANCHISES_PATH)
                    .exchange()
                    .expectStatus().isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR)
                    .expectHeader().contentType("application/problem+json")
                    .expectBody(String.class)
                    .consumeWith(body -> {
                        String payload = body.getResponseBody();
                        org.assertj.core.api.Assertions.assertThat(payload)
                                .contains("\"status\":500")
                                .contains("\"title\":\"Internal Server Error\"")
                                .doesNotContain("db down")
                                .doesNotContain("secret internal detail")
                                .doesNotContain("IllegalStateException");
                    });

            verify(franchiseService, times(1)).getAllFranchises();
        }
    }
}