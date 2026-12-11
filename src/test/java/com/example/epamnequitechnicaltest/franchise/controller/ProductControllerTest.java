package com.example.epamnequitechnicaltest.franchise.controller;

import com.example.epamnequitechnicaltest.franchise.dto.ProductRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductResponse;
import com.example.epamnequitechnicaltest.franchise.service.ProductService;
import com.example.epamnequitechnicaltest.shared.exception.GlobalExceptionHandler;
import com.example.epamnequitechnicaltest.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@WebFluxTest(ProductController.class)
@Import(GlobalExceptionHandler.class)
class ProductControllerTest {

    private static final String PRODUCTS_PATH = "/api/v1/products";

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ProductService productService;

    @Nested
    @DisplayName("addProduct")
    class AddProduct {

        @Test
        @DisplayName("shouldReturnCreatedWhenRequestIsValid")
        void shouldReturnCreatedWhenRequestIsValid() {
            when(productService.addProduct(any()))
                    .thenReturn(Mono.just(new ProductResponse(100L, 1L, "Cuenta de ahorros", 50L)));

            ArgumentCaptor<ProductRequest> captor = ArgumentCaptor.forClass(ProductRequest.class);

            webTestClient.post()
                    .uri(PRODUCTS_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"branchId\":1,\"name\":\"Cuenta de ahorros\",\"stock\":50}")
                    .exchange()
                    .expectStatus().isCreated()
                    .expectHeader().doesNotExist("Location")
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(100)
                    .jsonPath("$.branchId").isEqualTo(1)
                    .jsonPath("$.name").isEqualTo("Cuenta de ahorros")
                    .jsonPath("$.stock").isEqualTo(50);

            verify(productService, times(1)).addProduct(captor.capture());
            assertThat(captor.getValue().branchId()).isEqualTo(1L);
            assertThat(captor.getValue().name()).isEqualTo("Cuenta de ahorros");
            assertThat(captor.getValue().stock()).isEqualTo(50L);
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus404WhenBranchDoesNotExist")
        void shouldReturnProblemDetailWithStatus404WhenBranchDoesNotExist() {
            when(productService.addProduct(any()))
                    .thenReturn(Mono.error(new ResourceNotFoundException("Branch", 1L)));

            webTestClient.post()
                    .uri(PRODUCTS_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"branchId\":1,\"name\":\"Cuenta de ahorros\",\"stock\":50}")
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(404)
                    .jsonPath("$.detail").value(detail ->
                            org.junit.jupiter.api.Assertions.assertTrue(
                                    String.valueOf(detail).contains("Branch")));

            verify(productService, times(1)).addProduct(any());
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus400WhenStockIsNegative")
        void shouldReturnProblemDetailWithStatus400WhenStockIsNegative() {
            webTestClient.post()
                    .uri(PRODUCTS_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"branchId\":1,\"name\":\"X\",\"stock\":-5}")
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(400)
                    .jsonPath("$.errors[0].field").isEqualTo("stock");

            verify(productService, times(0)).addProduct(any());
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus400WhenBranchIdIsMissing")
        void shouldReturnProblemDetailWithStatus400WhenBranchIdIsMissing() {
            webTestClient.post()
                    .uri(PRODUCTS_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"X\",\"stock\":1}")
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(400)
                    .jsonPath("$.errors[0].field").isEqualTo("branchId");

            verify(productService, times(0)).addProduct(any());
        }
    }
}