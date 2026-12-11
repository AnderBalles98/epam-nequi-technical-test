package com.example.epamnequitechnicaltest.franchise.service.impl;

import com.example.epamnequitechnicaltest.franchise.domain.Branch;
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
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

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
}