package com.example.epamnequitechnicaltest.franchise.controller;

import com.example.epamnequitechnicaltest.franchise.dto.ProductRenameRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductRequest;
import com.example.epamnequitechnicaltest.franchise.dto.ProductResponse;
import com.example.epamnequitechnicaltest.franchise.dto.StockUpdateRequest;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

    @Nested
    @DisplayName("findProducts")
    class FindProducts {

        @Test
        @DisplayName("shouldReturnAllProductsWhenBranchIdIsNotProvided")
        void shouldReturnAllProductsWhenBranchIdIsNotProvided() {
            when(productService.getProducts(null, null))
                    .thenReturn(Mono.just(List.of(
                            new ProductResponse(100L, 1L, "Cuenta de ahorros", 50L),
                            new ProductResponse(101L, 2L, "Cuenta corriente", 30L))));

            webTestClient.get()
                    .uri(PRODUCTS_PATH)
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().doesNotExist("Location")
                    .expectBody()
                    .jsonPath("$.length()").isEqualTo(2)
                    .jsonPath("$[0].id").isEqualTo(100)
                    .jsonPath("$[0].branchId").isEqualTo(1)
                    .jsonPath("$[0].name").isEqualTo("Cuenta de ahorros")
                    .jsonPath("$[0].stock").isEqualTo(50);

            verify(productService, times(1)).getProducts(null, null);
        }

        @Test
        @DisplayName("shouldReturnFilteredProductsWhenBranchIdIsProvided")
        void shouldReturnFilteredProductsWhenBranchIdIsProvided() {
            when(productService.getProducts(1L, null))
                    .thenReturn(Mono.just(List.of(
                            new ProductResponse(100L, 1L, "Cuenta de ahorros", 50L))));

            webTestClient.get()
                    .uri(PRODUCTS_PATH + "?branchId=1")
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().doesNotExist("Location")
                    .expectBody()
                    .jsonPath("$.length()").isEqualTo(1)
                    .jsonPath("$[0].id").isEqualTo(100)
                    .jsonPath("$[0].branchId").isEqualTo(1)
                    .jsonPath("$[0].name").isEqualTo("Cuenta de ahorros")
                    .jsonPath("$[0].stock").isEqualTo(50);

            verify(productService, times(1)).getProducts(1L, null);
            verify(productService, times(0)).getProducts(null, null);
        }

        @Test
        @DisplayName("shouldReturnIntersectionWhenBothBranchIdAndFranchiseIdAreProvided")
        void shouldReturnIntersectionWhenBothBranchIdAndFranchiseIdAreProvided() {
            when(productService.getProducts(1L, 2L))
                    .thenReturn(Mono.just(List.of(
                            new ProductResponse(100L, 1L, "Cuenta de ahorros", 50L))));

            webTestClient.get()
                    .uri(PRODUCTS_PATH + "?branchId=1&franchiseId=2")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.length()").isEqualTo(1)
                    .jsonPath("$[0].id").isEqualTo(100)
                    .jsonPath("$[0].branchId").isEqualTo(1)
                    .jsonPath("$[0].name").isEqualTo("Cuenta de ahorros")
                    .jsonPath("$[0].stock").isEqualTo(50);

            verify(productService, times(1)).getProducts(1L, 2L);
            verify(productService, times(0)).getProducts(1L, null);
            verify(productService, times(0)).getProducts(null, 2L);
            verify(productService, times(0)).getProducts(null, null);
        }

        @Test
        @DisplayName("shouldReturnFranchiseProductsWhenOnlyFranchiseIdIsProvided")
        void shouldReturnFranchiseProductsWhenOnlyFranchiseIdIsProvided() {
            when(productService.getProducts(null, 2L))
                    .thenReturn(Mono.just(List.of(
                            new ProductResponse(100L, 1L, "Cuenta de ahorros", 50L),
                            new ProductResponse(101L, 3L, "Cuenta corriente", 30L))));

            webTestClient.get()
                    .uri(PRODUCTS_PATH + "?franchiseId=2")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.length()").isEqualTo(2)
                    .jsonPath("$[0].id").isEqualTo(100)
                    .jsonPath("$[1].id").isEqualTo(101);

            verify(productService, times(1)).getProducts(null, 2L);
            verify(productService, times(0)).getProducts(null, null);
        }

        @Test
        @DisplayName("shouldReturnEmptyArrayWhenThereAreNoProducts")
        void shouldReturnEmptyArrayWhenThereAreNoProducts() {
            when(productService.getProducts(null, null))
                    .thenReturn(Mono.just(List.of()));

            webTestClient.get()
                    .uri(PRODUCTS_PATH)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.length()").isEqualTo(0);

            verify(productService, times(1)).getProducts(null, null);
        }
    }

    @Nested
    @DisplayName("updateStock")
    class UpdateStock {

        @Test
        @DisplayName("shouldReturnUpdatedProductWhenStockIsValid")
        void shouldReturnUpdatedProductWhenStockIsValid() {
            when(productService.updateStock(eq(100L), any()))
                    .thenReturn(Mono.just(new ProductResponse(100L, 1L, "Cuenta de ahorros", 99L)));

            ArgumentCaptor<StockUpdateRequest> captor = ArgumentCaptor.forClass(StockUpdateRequest.class);

            webTestClient.put()
                    .uri(PRODUCTS_PATH + "/100/stock")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"stock\":99}")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(100)
                    .jsonPath("$.stock").isEqualTo(99);

            verify(productService, times(1)).updateStock(eq(100L), captor.capture());
            assertThat(captor.getValue().stock()).isEqualTo(99L);
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus400WhenStockIsNegative")
        void shouldReturnProblemDetailWithStatus400WhenStockIsNegative() {
            webTestClient.put()
                    .uri(PRODUCTS_PATH + "/100/stock")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"stock\":-5}")
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(400)
                    .jsonPath("$.errors[0].field").isEqualTo("stock");

            verify(productService, times(0)).updateStock(any(), any());
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus404WhenProductDoesNotExist")
        void shouldReturnProblemDetailWithStatus404WhenProductDoesNotExist() {
            when(productService.updateStock(eq(100L), any()))
                    .thenReturn(Mono.error(new ResourceNotFoundException("Product", 100L)));

            webTestClient.put()
                    .uri(PRODUCTS_PATH + "/100/stock")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"stock\":99}")
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(404)
                    .jsonPath("$.detail").value(detail ->
                            org.junit.jupiter.api.Assertions.assertTrue(
                                    String.valueOf(detail).contains("Product")));

            verify(productService, times(1)).updateStock(eq(100L), any());
        }
    }

    @Nested
    @DisplayName("renameProduct")
    class RenameProduct {

        @Test
        @DisplayName("shouldReturnRenamedProductWhenNameIsValid")
        void shouldReturnRenamedProductWhenNameIsValid() {
            when(productService.renameProduct(eq(100L), any()))
                    .thenReturn(Mono.just(new ProductResponse(100L, 1L, "Cuenta premium", 50L)));

            ArgumentCaptor<ProductRenameRequest> captor = ArgumentCaptor.forClass(ProductRenameRequest.class);

            webTestClient.put()
                    .uri(PRODUCTS_PATH + "/100")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"Cuenta premium\"}")
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().doesNotExist("Location")
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(100)
                    .jsonPath("$.branchId").isEqualTo(1)
                    .jsonPath("$.name").isEqualTo("Cuenta premium")
                    .jsonPath("$.stock").isEqualTo(50);

            verify(productService, times(1)).renameProduct(eq(100L), captor.capture());
            assertThat(captor.getValue().name()).isEqualTo("Cuenta premium");
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus400WhenNameIsBlank")
        void shouldReturnProblemDetailWithStatus400WhenNameIsBlank() {
            webTestClient.put()
                    .uri(PRODUCTS_PATH + "/100")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"   \"}")
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(400)
                    .jsonPath("$.errors[0].field").isEqualTo("name");

            verify(productService, times(0)).renameProduct(any(), any());
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus404WhenProductDoesNotExist")
        void shouldReturnProblemDetailWithStatus404WhenProductDoesNotExist() {
            when(productService.renameProduct(eq(100L), any()))
                    .thenReturn(Mono.error(new ResourceNotFoundException("Product", 100L)));

            webTestClient.put()
                    .uri(PRODUCTS_PATH + "/100")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"Cuenta premium\"}")
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(404)
                    .jsonPath("$.detail").value(detail ->
                            org.junit.jupiter.api.Assertions.assertTrue(
                                    String.valueOf(detail).contains("Product")));

            verify(productService, times(1)).renameProduct(eq(100L), any());
        }
    }

    @Nested
    @DisplayName("deleteProduct")
    class DeleteProduct {

        @Test
        @DisplayName("shouldReturnNoContentWhenProductExists")
        void shouldReturnNoContentWhenProductExists() {
            when(productService.deleteProduct(100L))
                    .thenReturn(Mono.empty());

            webTestClient.delete()
                    .uri(PRODUCTS_PATH + "/100")
                    .exchange()
                    .expectStatus().isNoContent()
                    .expectHeader().doesNotExist("Location")
                    .expectBody().isEmpty();

            verify(productService, times(1)).deleteProduct(100L);
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus404WhenProductDoesNotExist")
        void shouldReturnProblemDetailWithStatus404WhenProductDoesNotExist() {
            when(productService.deleteProduct(100L))
                    .thenReturn(Mono.error(new ResourceNotFoundException("Product", 100L)));

            webTestClient.delete()
                    .uri(PRODUCTS_PATH + "/100")
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(404)
                    .jsonPath("$.detail").value(detail ->
                            org.junit.jupiter.api.Assertions.assertTrue(
                                    String.valueOf(detail).contains("Product")));

            verify(productService, times(1)).deleteProduct(100L);
        }
    }
}