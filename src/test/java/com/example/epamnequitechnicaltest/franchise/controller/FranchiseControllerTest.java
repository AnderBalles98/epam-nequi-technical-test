package com.example.epamnequitechnicaltest.franchise.controller;

import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseResponse;
import com.example.epamnequitechnicaltest.franchise.service.FranchiseService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@WebFluxTest(FranchiseController.class)
class FranchiseControllerTest {

    private static final Long FRANCHISE_ID = 1L;
    private static final String FRANCHISE_NAME = "Nequi Centro";
    private static final String FRANCHISES_PATH = "/api/v1/franchises";

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private FranchiseService franchiseService;

    @Nested
    @DisplayName("createFranchise")
    class CreateFranchise {

        @Test
        @DisplayName("shouldReturnCreatedWithLocationWhenRequestIsValid")
        void shouldReturnCreatedWithLocationWhenRequestIsValid() {
            when(franchiseService.createFranchise(any()))
                    .thenReturn(Mono.just(new FranchiseResponse(FRANCHISE_ID, FRANCHISE_NAME)));

            ArgumentCaptor<FranchiseRequest> captor = ArgumentCaptor.forClass(FranchiseRequest.class);

            webTestClient.post()
                    .uri(FRANCHISES_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"" + FRANCHISE_NAME + "\"}")
                    .exchange()
                    .expectStatus().isCreated()
                    .expectHeader().valueEquals("Location", FRANCHISES_PATH + "/" + FRANCHISE_ID)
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
}