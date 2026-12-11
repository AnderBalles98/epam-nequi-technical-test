package com.example.epamnequitechnicaltest.franchise.controller;

import com.example.epamnequitechnicaltest.franchise.dto.BranchRenameRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchResponse;
import com.example.epamnequitechnicaltest.franchise.service.BranchService;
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

@WebFluxTest(BranchController.class)
@Import(GlobalExceptionHandler.class)
class BranchControllerTest {

    private static final Long FRANCHISE_ID = 1L;
    private static final String BRANCHES_PATH = "/api/v1/branches";

    private static final BranchResponse BRANCH_NORTE =
            new BranchResponse(10L, FRANCHISE_ID, "Sucursal Norte");
    private static final BranchResponse BRANCH_SUR =
            new BranchResponse(11L, FRANCHISE_ID, "Sucursal Sur");

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private BranchService branchService;

    @Nested
    @DisplayName("addBranch")
    class AddBranch {

        @Test
        @DisplayName("shouldReturnCreatedWithoutLocationHeaderWhenRequestIsValid")
        void shouldReturnCreatedWithoutLocationHeaderWhenRequestIsValid() {
            when(branchService.addBranch(eq(FRANCHISE_ID), any()))
                    .thenReturn(Mono.just(new BranchResponse(10L, FRANCHISE_ID, "Sucursal Norte")));

            ArgumentCaptor<BranchRequest> captor = ArgumentCaptor.forClass(BranchRequest.class);

            webTestClient.post()
                    .uri(BRANCHES_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"franchiseId\":1,\"name\":\"Sucursal Norte\"}")
                    .exchange()
                    .expectStatus().isCreated()
                    .expectHeader().doesNotExist("Location")
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(10)
                    .jsonPath("$.franchiseId").isEqualTo(FRANCHISE_ID)
                    .jsonPath("$.name").isEqualTo("Sucursal Norte");

            verify(branchService, times(1)).addBranch(eq(FRANCHISE_ID), captor.capture());
            assertThat(captor.getValue().franchiseId()).isEqualTo(FRANCHISE_ID);
            assertThat(captor.getValue().name()).isEqualTo("Sucursal Norte");
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus404WhenFranchiseDoesNotExist")
        void shouldReturnProblemDetailWithStatus404WhenFranchiseDoesNotExist() {
            when(branchService.addBranch(eq(FRANCHISE_ID), any()))
                    .thenReturn(Mono.error(new ResourceNotFoundException("Franchise", FRANCHISE_ID)));

            webTestClient.post()
                    .uri(BRANCHES_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"franchiseId\":1,\"name\":\"Sucursal Norte\"}")
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(404)
                    .jsonPath("$.detail").value(detail ->
                            org.junit.jupiter.api.Assertions.assertTrue(
                                    String.valueOf(detail).contains("Franchise")));

            verify(branchService, times(1)).addBranch(eq(FRANCHISE_ID), any());
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus400WhenNameIsBlank")
        void shouldReturnProblemDetailWithStatus400WhenNameIsBlank() {
            webTestClient.post()
                    .uri(BRANCHES_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"franchiseId\":1,\"name\":\"   \"}")
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(400)
                    .jsonPath("$.detail").isNotEmpty();

            verify(branchService, times(0)).addBranch(any(), any());
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus400WhenFranchiseIdIsMissing")
        void shouldReturnProblemDetailWithStatus400WhenFranchiseIdIsMissing() {
            webTestClient.post()
                    .uri(BRANCHES_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"Sucursal Norte\"}")
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectHeader().contentType("application/problem+json")
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(400)
                    .jsonPath("$.detail").isNotEmpty();

            verify(branchService, times(0)).addBranch(any(), any());
        }
    }

    @Nested
    @DisplayName("renameBranch")
    class RenameBranch {

        @Test
        @DisplayName("shouldReturnRenamedBranchWhenNameIsValid")
        void shouldReturnRenamedBranchWhenNameIsValid() {
            when(branchService.renameBranch(eq(10L), any()))
                    .thenReturn(Mono.just(new BranchResponse(10L, FRANCHISE_ID, "Sucursal Nueva")));

            ArgumentCaptor<BranchRenameRequest> captor =
                    ArgumentCaptor.forClass(BranchRenameRequest.class);

            webTestClient.put()
                    .uri(BRANCHES_PATH + "/10")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"Sucursal Nueva\"}")
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().doesNotExist("Location")
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(10)
                    .jsonPath("$.franchiseId").isEqualTo(FRANCHISE_ID)
                    .jsonPath("$.name").isEqualTo("Sucursal Nueva");

            verify(branchService, times(1)).renameBranch(eq(10L), captor.capture());
            assertThat(captor.getValue().name()).isEqualTo("Sucursal Nueva");
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus400WhenNameIsBlank")
        void shouldReturnProblemDetailWithStatus400WhenNameIsBlank() {
            webTestClient.put()
                    .uri(BRANCHES_PATH + "/10")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"   \"}")
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                    .expectBody()
                    .jsonPath("$.errors[0].field").isEqualTo("name");

            verify(branchService, times(0)).renameBranch(any(), any());
        }

        @Test
        @DisplayName("shouldReturnProblemDetailWithStatus404WhenBranchDoesNotExist")
        void shouldReturnProblemDetailWithStatus404WhenBranchDoesNotExist() {
            when(branchService.renameBranch(eq(10L), any()))
                    .thenReturn(Mono.error(new ResourceNotFoundException("Branch", 10L)));

            webTestClient.put()
                    .uri(BRANCHES_PATH + "/10")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"name\":\"Sucursal Nueva\"}")
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                    .expectBody()
                    .jsonPath("$.detail").value(detail ->
                            org.assertj.core.api.Assertions.assertThat((String) detail).contains("Branch"));
        }
    }

    @Nested
    @DisplayName("findBranches")
    class FindBranches {

        @Test
        @DisplayName("shouldReturnAllBranchesWhenFranchiseIdIsNotProvided")
        void shouldReturnAllBranchesWhenFranchiseIdIsNotProvided() {
            when(branchService.getBranches(null))
                    .thenReturn(Mono.just(List.of(BRANCH_NORTE, BRANCH_SUR)));

            webTestClient.get()
                    .uri(BRANCHES_PATH)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.length()").isEqualTo(2)
                    .jsonPath("$[0].id").isEqualTo(10)
                    .jsonPath("$[0].franchiseId").isEqualTo(FRANCHISE_ID)
                    .jsonPath("$[0].name").isEqualTo("Sucursal Norte");

            verify(branchService, times(1)).getBranches(null);
        }

        @Test
        @DisplayName("shouldReturnFilteredBranchesWhenFranchiseIdIsProvided")
        void shouldReturnFilteredBranchesWhenFranchiseIdIsProvided() {
            when(branchService.getBranches(FRANCHISE_ID))
                    .thenReturn(Mono.just(List.of(BRANCH_NORTE)));

            webTestClient.get()
                    .uri(BRANCHES_PATH + "?franchiseId=1")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.length()").isEqualTo(1)
                    .jsonPath("$[0].id").isEqualTo(10)
                    .jsonPath("$[0].name").isEqualTo("Sucursal Norte");

            verify(branchService, times(1)).getBranches(FRANCHISE_ID);
            verify(branchService, times(0)).getBranches(null);
        }

        @Test
        @DisplayName("shouldReturnEmptyArrayWhenThereAreNoBranches")
        void shouldReturnEmptyArrayWhenThereAreNoBranches() {
            when(branchService.getBranches(null))
                    .thenReturn(Mono.just(List.of()));

            webTestClient.get()
                    .uri(BRANCHES_PATH)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .json("[]");

            verify(branchService, times(1)).getBranches(null);
        }
    }
}