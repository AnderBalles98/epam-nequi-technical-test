package com.example.epamnequitechnicaltest.franchise.controller;

import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRenameRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseResponse;
import com.example.epamnequitechnicaltest.franchise.dto.TopStockProductResponse;
import com.example.epamnequitechnicaltest.franchise.service.FranchiseService;
import com.example.epamnequitechnicaltest.franchise.service.TopStockProductService;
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

@WebFluxTest(FranchiseController.class)
@Import(GlobalExceptionHandler.class)
class FranchiseControllerTest {

    private static final Long FRANCHISE_ID = 1L;
    private static final String FRANCHISE_NAME = "Nequi Centro";
    private static final String FRANCHISES_PATH = "/api/v1/franchises";
    private static final String TOP_STOCK_PRODUCTS_PATH = "/api/v1/franchises/1/top-stock-products";

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private FranchiseService franchiseService;

    @MockitoBean
    private TopStockProductService topStockProductService;

    @Nested
    @DisplayName("createFranchise")
    class CreateFranchise {

        @Test
        @DisplayName("shouldReturnCreatedWithoutLocationHeaderWhenRequestIsValid")
        void shouldReturnCreatedWithoutLocationHeaderWhenRequestIsValid() {
            when(franchiseService.createFranchise(any()))
                    .thenReturn(Mono.just(new FranchiseResponse(FRANCHISE_ID, FRANCHISE_NAME)));

            ArgumentCaptor<FranchiseRequest> captor = ArgumentCaptor.forClass(FranchiseRequest.class);

            webTestClient.post()
                    .uri(FRANCHISES_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"" + FRANCHISE_NAME + "\"}")
                    .exchange()
                    .expectStatus().isCreated()
                    .expectHeader().doesNotExist("Location")
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(FRANCHISE_ID)
                    .jsonPath("$.name").isEqualTo(FRANCHISE_NAME);

            verify(franchiseService, times(1)).createFranchise(captor.capture());
            assertThat(captor.getValue().name()).isEqualTo(FRANCHISE_NAME);
        }
    }

    @Nested
    @DisplayName("findAllFranchises")
    class FindAllFranchises {

        private static final FranchiseResponse FIRST = new FranchiseResponse(1L, "Nequi Centro");
        private static final FranchiseResponse SECOND = new FranchiseResponse(2L, "Nequi Norte");

        @Test
        @DisplayName("shouldReturnAllFranchisesWhenServiceReturnsData")
        void shouldReturnAllFranchisesWhenServiceReturnsData() {
            when(franchiseService.getAllFranchises()).thenReturn(Mono.just(List.of(FIRST, SECOND)));

            webTestClient.get()
                    .uri(FRANCHISES_PATH)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.length()").isEqualTo(2)
                    .jsonPath("$[0].id").isEqualTo(FIRST.id())
                    .jsonPath("$[0].name").isEqualTo(FIRST.name())
                    .jsonPath("$[1].id").isEqualTo(SECOND.id())
                    .jsonPath("$[1].name").isEqualTo(SECOND.name());

            verify(franchiseService, times(1)).getAllFranchises();
        }

        @Test
        @DisplayName("shouldReturnEmptyArrayWhenServiceReturnsNoData")
        void shouldReturnEmptyArrayWhenServiceReturnsNoData() {
            when(franchiseService.getAllFranchises()).thenReturn(Mono.just(List.of()));

            webTestClient.get()
                    .uri(FRANCHISES_PATH)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .json("[]");

            verify(franchiseService, times(1)).getAllFranchises();
        }
    }

    @Nested
    @DisplayName("renameFranchise")
    class RenameFranchise {

        @Test
        @DisplayName("shouldReturnRenamedFranchiseWhenNameIsValid")
        void shouldReturnRenamedFranchiseWhenNameIsValid() {
            when(franchiseService.renameFranchise(eq(FRANCHISE_ID), any()))
                    .thenReturn(Mono.just(new FranchiseResponse(FRANCHISE_ID, "Nequi Nuevo")));

            ArgumentCaptor<FranchiseRenameRequest> captor =
                    ArgumentCaptor.forClass(FranchiseRenameRequest.class);

            webTestClient.put()
                    .uri(FRANCHISES_PATH + "/" + FRANCHISE_ID)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"Nequi Nuevo\"}")
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().doesNotExist("Location")
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(FRANCHISE_ID)
                    .jsonPath("$.name").isEqualTo("Nequi Nuevo");

            verify(franchiseService, times(1)).renameFranchise(eq(FRANCHISE_ID), captor.capture());
            assertThat(captor.getValue().name()).isEqualTo("Nequi Nuevo");
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus400WhenNameIsBlank")
        void shouldReturnProblemDetailWithStatus400WhenNameIsBlank() {
            webTestClient.put()
                    .uri(FRANCHISES_PATH + "/" + FRANCHISE_ID)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"   \"}")
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                    .expectBody()
                    .jsonPath("$.errors[0].field").isEqualTo("name");

            verify(franchiseService, times(0)).renameFranchise(any(), any());
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus404WhenFranchiseDoesNotExist")
        void shouldReturnProblemDetailWithStatus404WhenFranchiseDoesNotExist() {
            when(franchiseService.renameFranchise(eq(FRANCHISE_ID), any()))
                    .thenReturn(Mono.error(new ResourceNotFoundException("Franchise", FRANCHISE_ID)));

            webTestClient.put()
                    .uri(FRANCHISES_PATH + "/" + FRANCHISE_ID)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"Nequi Nuevo\"}")
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                    .expectBody()
                    .jsonPath("$.detail").value(detail ->
                            org.assertj.core.api.Assertions.assertThat((String) detail).contains("Franchise"));
        }
    }

    @Nested
    @DisplayName("findTopStockProducts")
    class FindTopStockProducts {

        @Test
        @DisplayName("shouldReturnTopStockProductPerBranchWhenFranchiseExists")
        void shouldReturnTopStockProductPerBranchWhenFranchiseExists() {
            when(topStockProductService.findTopStockProducts(1L))
                    .thenReturn(Mono.just(List.of(
                            new TopStockProductResponse(10L, "Sucursal Norte", 100L, "Cuenta de ahorros", 99L),
                            new TopStockProductResponse(11L, "Sucursal Sur", 101L, "Tarjeta", 40L))));

            webTestClient.get()
                    .uri(TOP_STOCK_PRODUCTS_PATH)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.length()").isEqualTo(2)
                    .jsonPath("$[0].branchId").isEqualTo(10)
                    .jsonPath("$[0].branchName").isEqualTo("Sucursal Norte")
                    .jsonPath("$[0].productId").isEqualTo(100)
                    .jsonPath("$[0].productName").isEqualTo("Cuenta de ahorros")
                    .jsonPath("$[0].stock").isEqualTo(99);

            verify(topStockProductService, times(1)).findTopStockProducts(1L);
        }

        @Test
        @DisplayName("shouldReturnEmptyArrayWhenFranchiseHasNoProducts")
        void shouldReturnEmptyArrayWhenFranchiseHasNoProducts() {
            when(topStockProductService.findTopStockProducts(1L))
                    .thenReturn(Mono.just(List.of()));

            webTestClient.get()
                    .uri(TOP_STOCK_PRODUCTS_PATH)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.length()").isEqualTo(0);
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus404WhenFranchiseDoesNotExist")
        void shouldReturnProblemDetailWithStatus404WhenFranchiseDoesNotExist() {
            when(topStockProductService.findTopStockProducts(1L))
                    .thenReturn(Mono.error(new ResourceNotFoundException("Franchise", 1L)));

            webTestClient.get()
                    .uri(TOP_STOCK_PRODUCTS_PATH)
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(404)
                    .jsonPath("$.detail").value(detail ->
                            org.assertj.core.api.Assertions.assertThat((String) detail).contains("Franchise"));
        }
    }
}