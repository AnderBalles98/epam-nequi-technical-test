package com.example.epamnequitechnicaltest.franchise.service.impl;

import com.example.epamnequitechnicaltest.franchise.domain.Branch;
import com.example.epamnequitechnicaltest.franchise.dto.BranchRenameRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchRequest;
import com.example.epamnequitechnicaltest.franchise.dto.BranchResponse;
import com.example.epamnequitechnicaltest.franchise.mapper.BranchMapper;
import com.example.epamnequitechnicaltest.franchise.repository.BranchRepository;
import com.example.epamnequitechnicaltest.franchise.repository.FranchiseRepository;
import com.example.epamnequitechnicaltest.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BranchServiceImplTest {

    private static final Long FRANCHISE_ID = 42L;
    private static final Long BRANCH_ID = 10L;
    private static final String BRANCH_NAME = "Branch A";

    @Mock
    private FranchiseRepository franchiseRepository;

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private BranchMapper branchMapper;

    @InjectMocks
    private BranchServiceImpl branchService;

    private BranchRequest request;

    @BeforeEach
    void setUp() {
        request = new BranchRequest(FRANCHISE_ID, BRANCH_NAME);
    }

    @Nested
    @DisplayName("addBranch")
    class AddBranch {

        @Test
        @DisplayName("saves the branch and returns the mapped response when the franchise exists")
        void shouldReturnCreatedBranchWhenFranchiseExists() {
            Branch entityToSave = Branch.builder()
                    .franchiseId(FRANCHISE_ID)
                    .name(BRANCH_NAME)
                    .build();
            Branch savedBranch = Branch.builder()
                    .id(BRANCH_ID)
                    .franchiseId(FRANCHISE_ID)
                    .name(BRANCH_NAME)
                    .build();
            BranchResponse expectedResponse = new BranchResponse(BRANCH_ID, FRANCHISE_ID, BRANCH_NAME);

            when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(true));
            when(branchMapper.toEntity(FRANCHISE_ID, request)).thenReturn(entityToSave);
            when(branchRepository.save(entityToSave)).thenReturn(Mono.just(savedBranch));
            when(branchMapper.toResponse(savedBranch)).thenReturn(expectedResponse);

            StepVerifier.create(branchService.addBranch(FRANCHISE_ID, request))
                    .expectNext(expectedResponse)
                    .verifyComplete();

            verify(franchiseRepository, times(1)).existsById(FRANCHISE_ID);
            ArgumentCaptor<Branch> savedBranchCaptor = ArgumentCaptor.forClass(Branch.class);
            verify(branchRepository, times(1)).save(savedBranchCaptor.capture());
            assertThat(savedBranchCaptor.getValue().getFranchiseId()).isEqualTo(FRANCHISE_ID);
            assertThat(savedBranchCaptor.getValue().getName()).isEqualTo(BRANCH_NAME);
            assertThat(savedBranchCaptor.getValue().getId()).isNull();
        }

        @Test
        @DisplayName("fails with ResourceNotFoundException when the franchise does not exist")
        void shouldFailWithResourceNotFoundExceptionWhenFranchiseDoesNotExist() {
            when(franchiseRepository.existsById(FRANCHISE_ID)).thenReturn(Mono.just(false));

            StepVerifier.create(branchService.addBranch(FRANCHISE_ID, request))
                    .expectErrorSatisfies(error -> assertThat(error)
                            .isInstanceOf(ResourceNotFoundException.class)
                            .hasMessageContaining(String.valueOf(FRANCHISE_ID)))
                    .verify();

            verify(branchRepository, times(0)).save(any());
        }

        @Test
        @DisplayName("propagates the error when the franchise lookup fails")
        void shouldPropagateErrorWhenFranchiseLookupFails() {
            when(franchiseRepository.existsById(FRANCHISE_ID))
                    .thenReturn(Mono.error(new IllegalStateException("db down")));

            StepVerifier.create(branchService.addBranch(FRANCHISE_ID, request))
                    .expectError(IllegalStateException.class)
                    .verify();

            verify(branchRepository, times(0)).save(any());
        }
    }

    @Nested
    @DisplayName("findBranches")
    class FindBranches {

        private Branch firstBranch;
        private Branch secondBranch;
        private Branch thirdBranch;
        private BranchResponse firstResponse;
        private BranchResponse secondResponse;
        private BranchResponse thirdResponse;

        @BeforeEach
        void setUpBranches() {
            firstBranch = Branch.builder().id(1L).franchiseId(FRANCHISE_ID).name("Branch A").build();
            secondBranch = Branch.builder().id(2L).franchiseId(FRANCHISE_ID).name("Branch B").build();
            thirdBranch = Branch.builder().id(3L).franchiseId(FRANCHISE_ID + 1).name("Branch C").build();
            firstResponse = new BranchResponse(1L, FRANCHISE_ID, "Branch A");
            secondResponse = new BranchResponse(2L, FRANCHISE_ID, "Branch B");
            thirdResponse = new BranchResponse(3L, FRANCHISE_ID + 1, "Branch C");
        }

        @Test
        @DisplayName("returns only the branches of the given franchise when a franchiseId is provided")
        void shouldReturnFilteredBranchesWhenFranchiseIdIsProvided() {
            when(branchRepository.findByFranchiseId(FRANCHISE_ID))
                    .thenReturn(Flux.just(firstBranch, secondBranch));
            when(branchMapper.toResponse(firstBranch)).thenReturn(firstResponse);
            when(branchMapper.toResponse(secondBranch)).thenReturn(secondResponse);

            StepVerifier.create(branchService.getBranches(FRANCHISE_ID))
                    .expectNext(List.of(firstResponse, secondResponse))
                    .verifyComplete();

            verify(branchRepository, times(1)).findByFranchiseId(FRANCHISE_ID);
            verify(branchRepository, times(0)).findAll();
        }

        @Test
        @DisplayName("returns all branches when no franchiseId is provided")
        void shouldReturnAllBranchesWhenFranchiseIdIsNotProvided() {
            when(branchRepository.findAll())
                    .thenReturn(Flux.just(firstBranch, secondBranch, thirdBranch));
            when(branchMapper.toResponse(firstBranch)).thenReturn(firstResponse);
            when(branchMapper.toResponse(secondBranch)).thenReturn(secondResponse);
            when(branchMapper.toResponse(thirdBranch)).thenReturn(thirdResponse);

            StepVerifier.create(branchService.getBranches(null))
                    .expectNext(List.of(firstResponse, secondResponse, thirdResponse))
                    .verifyComplete();

            verify(branchRepository, times(1)).findAll();
            verify(branchRepository, times(0)).findByFranchiseId(any());
        }

        @Test
        @DisplayName("returns a single emission of an empty list when there are no branches, filtered and unfiltered")
        void shouldReturnEmptyListWhenThereAreNoBranches() {
            // Filtered and unfiltered variants share the same empty-list contract, so both
            // are asserted in one test to keep the fixture stubbing symmetric and avoid
            // duplicating the same StepVerifier shape twice.
            when(branchRepository.findByFranchiseId(FRANCHISE_ID)).thenReturn(Flux.empty());
            when(branchRepository.findAll()).thenReturn(Flux.empty());

            StepVerifier.create(branchService.getBranches(FRANCHISE_ID))
                    .expectNext(List.of())
                    .verifyComplete();

            StepVerifier.create(branchService.getBranches(null))
                    .expectNext(List.of())
                    .verifyComplete();

            verify(branchRepository, times(1)).findByFranchiseId(FRANCHISE_ID);
            verify(branchRepository, times(1)).findAll();
        }

        @Test
        @DisplayName("propagates the error when the repository fails, filtered and unfiltered")
        void shouldPropagateErrorWhenRepositoryFails() {
            when(branchRepository.findByFranchiseId(FRANCHISE_ID))
                    .thenReturn(Flux.error(new IllegalStateException("db down")));
            when(branchRepository.findAll())
                    .thenReturn(Flux.error(new IllegalStateException("db down")));

            StepVerifier.create(branchService.getBranches(FRANCHISE_ID))
                    .expectError(IllegalStateException.class)
                    .verify();

            StepVerifier.create(branchService.getBranches(null))
                    .expectError(IllegalStateException.class)
                    .verify();

            verify(branchRepository, times(1)).findByFranchiseId(FRANCHISE_ID);
            verify(branchRepository, times(1)).findAll();
        }
    }

    @Nested
    @DisplayName("renameBranch")
    class RenameBranch {

        private static final Long EXISTING_ID = 10L;
        private static final BranchRenameRequest RENAME_REQUEST = new BranchRenameRequest("New");

        @Test
        @DisplayName("updates the existing branch name and returns the renamed response")
        void shouldRenameBranchAndReturnResponseWhenBranchExists() {
            Branch existing = Branch.builder().id(EXISTING_ID).franchiseId(FRANCHISE_ID).name("Old").build();
            Branch renamed = Branch.builder().id(EXISTING_ID).franchiseId(FRANCHISE_ID).name("New").build();
            BranchResponse expectedResponse = new BranchResponse(EXISTING_ID, FRANCHISE_ID, "New");

            when(branchRepository.findById(EXISTING_ID)).thenReturn(Mono.just(existing));
            when(branchRepository.save(any(Branch.class))).thenReturn(Mono.just(renamed));
            when(branchMapper.toResponse(renamed)).thenReturn(expectedResponse);

            StepVerifier.create(branchService.renameBranch(EXISTING_ID, RENAME_REQUEST))
                    .expectNext(expectedResponse)
                    .verifyComplete();

            ArgumentCaptor<Branch> savedCaptor = ArgumentCaptor.forClass(Branch.class);
            verify(branchRepository, times(1)).findById(EXISTING_ID);
            verify(branchRepository, times(1)).save(savedCaptor.capture());
            assertThat(savedCaptor.getValue().getId()).isEqualTo(EXISTING_ID);
            assertThat(savedCaptor.getValue().getFranchiseId()).isEqualTo(FRANCHISE_ID);
            assertThat(savedCaptor.getValue().getName()).isEqualTo("New");
        }

        @Test
        @DisplayName("fails with ResourceNotFoundException when the branch does not exist")
        void shouldFailWithResourceNotFoundExceptionWhenBranchDoesNotExist() {
            when(branchRepository.findById(EXISTING_ID)).thenReturn(Mono.empty());

            StepVerifier.create(branchService.renameBranch(EXISTING_ID, RENAME_REQUEST))
                    .expectErrorMatches(error -> error instanceof ResourceNotFoundException
                            && error.getMessage().contains(String.valueOf(EXISTING_ID)))
                    .verify();

            verify(branchRepository, times(0)).save(any(Branch.class));
        }

        @Test
        @DisplayName("propagates the error when findById fails")
        void shouldPropagateErrorWhenFindByIdFails() {
            when(branchRepository.findById(EXISTING_ID)).thenReturn(Mono.error(new IllegalStateException("db down")));

            StepVerifier.create(branchService.renameBranch(EXISTING_ID, RENAME_REQUEST))
                    .expectError(IllegalStateException.class)
                    .verify();

            verify(branchRepository, times(0)).save(any(Branch.class));
        }
    }
}