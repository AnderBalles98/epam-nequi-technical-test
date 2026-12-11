package com.example.epamnequitechnicaltest.franchise.service.impl;

import com.example.epamnequitechnicaltest.franchise.domain.Franchise;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRenameRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseResponse;
import com.example.epamnequitechnicaltest.franchise.mapper.FranchiseMapper;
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
class FranchiseServiceImplTest {

    private static final Long FRANCHISE_ID = 42L;
    private static final String FRANCHISE_NAME = "Frantise A";

    @Mock
    private FranchiseRepository franchiseRepository;

    @Mock
    private FranchiseMapper franchiseMapper;

    @InjectMocks
    private FranchiseServiceImpl franchiseService;

    private FranchiseRequest request;

    @BeforeEach
    void setUp() {
        request = new FranchiseRequest(FRANCHISE_NAME);
    }

    @Nested
    @DisplayName("createFranchise")
    class CreateFranchise {

        @Test
        @DisplayName("saves the franchise and returns the mapped response")
        void shouldSaveFranchiseAndReturnMappedResponse() {
            Franchise entityToSave = Franchise.builder().name(FRANCHISE_NAME).build();
            Franchise savedEntity = Franchise.builder()
                    .id(FRANCHISE_ID)
                    .name(FRANCHISE_NAME)
                    .build();
            FranchiseResponse expectedResponse = new FranchiseResponse(FRANCHISE_ID, FRANCHISE_NAME);

            when(franchiseMapper.toEntity(request)).thenReturn(entityToSave);
            when(franchiseRepository.save(entityToSave)).thenReturn(Mono.just(savedEntity));
            when(franchiseMapper.toResponse(savedEntity)).thenReturn(expectedResponse);

            StepVerifier.create(franchiseService.createFranchise(request))
                    .expectNext(expectedResponse)
                    .verifyComplete();

            ArgumentCaptor<Franchise> savedEntityCaptor = ArgumentCaptor.forClass(Franchise.class);
            verify(franchiseRepository, times(1)).save(savedEntityCaptor.capture());
            assertThat(savedEntityCaptor.getValue().getId()).isNull();
            assertThat(savedEntityCaptor.getValue().getName()).isEqualTo(FRANCHISE_NAME);
            verify(franchiseMapper, times(1)).toEntity(request);
            verify(franchiseMapper, times(1)).toResponse(savedEntity);
        }
    }

    @Nested
    @DisplayName("findAllFranchises")
    class FindAllFranchises {

        private Franchise firstFranchise;
        private Franchise secondFranchise;
        private FranchiseResponse firstResponse;
        private FranchiseResponse secondResponse;

        @BeforeEach
        void setUpFranchises() {
            firstFranchise = Franchise.builder().id(FRANCHISE_ID).name(FRANCHISE_NAME).build();
            secondFranchise = Franchise.builder().id(FRANCHISE_ID + 1).name("Frantise B").build();
            firstResponse = new FranchiseResponse(FRANCHISE_ID, FRANCHISE_NAME);
            secondResponse = new FranchiseResponse(FRANCHISE_ID + 1, "Frantise B");
        }

        @Test
        @DisplayName("returns the mapped franchise responses in repository order")
        void shouldReturnMappedFranchisesWhenRepositoryHasData() {
            when(franchiseRepository.findAll()).thenReturn(Flux.just(firstFranchise, secondFranchise));
            when(franchiseMapper.toResponse(firstFranchise)).thenReturn(firstResponse);
            when(franchiseMapper.toResponse(secondFranchise)).thenReturn(secondResponse);

            StepVerifier.create(franchiseService.getAllFranchises())
                    .expectNext(List.of(firstResponse, secondResponse))
                    .verifyComplete();

            verify(franchiseRepository, times(1)).findAll();
        }

        @Test
        @DisplayName("returns a single emission of an empty list when there are no franchises")
        void shouldReturnEmptyListWhenRepositoryHasNoData() {
            when(franchiseRepository.findAll()).thenReturn(Flux.empty());

            StepVerifier.create(franchiseService.getAllFranchises())
                    .expectNext(List.of())
                    .verifyComplete();

            verify(franchiseRepository, times(1)).findAll();
        }

        @Test
        @DisplayName("propagates the error when the repository findAll fails")
        void shouldPropagateErrorWhenRepositoryFindAllFails() {
            when(franchiseRepository.findAll()).thenReturn(Flux.error(new IllegalStateException("db down")));

            StepVerifier.create(franchiseService.getAllFranchises())
                    .expectError(IllegalStateException.class)
                    .verify();

            verify(franchiseRepository, times(1)).findAll();
        }

        @Test
        @DisplayName("propagates the same error when the repository save fails")
        void shouldPropagateSameErrorWhenRepositorySaveFails() {
            Franchise entityToSave = Franchise.builder().name(FRANCHISE_NAME).build();
            IllegalStateException dbFailure = new IllegalStateException("db down");

            when(franchiseMapper.toEntity(request)).thenReturn(entityToSave);
            when(franchiseRepository.save(entityToSave)).thenReturn(Mono.error(dbFailure));

            StepVerifier.create(franchiseService.createFranchise(request))
                    .expectErrorMatches(error -> error == dbFailure)
                    .verify();

            verify(franchiseRepository, times(1)).save(entityToSave);
        }
    }

    @Nested
    @DisplayName("renameFranchise")
    class RenameFranchise {

        private static final Long EXISTING_ID = 1L;
        private static final FranchiseRenameRequest RENAME_REQUEST = new FranchiseRenameRequest("New");

        @Test
        @DisplayName("updates the existing franchise name and returns the renamed response")
        void shouldRenameFranchiseAndReturnResponseWhenFranchiseExists() {
            Franchise existing = Franchise.builder().id(EXISTING_ID).name("Old").build();
            Franchise renamed = Franchise.builder().id(EXISTING_ID).name("New").build();
            FranchiseResponse expectedResponse = new FranchiseResponse(EXISTING_ID, "New");

            when(franchiseRepository.findById(EXISTING_ID)).thenReturn(Mono.just(existing));
            when(franchiseRepository.save(any(Franchise.class))).thenReturn(Mono.just(renamed));
            when(franchiseMapper.toResponse(renamed)).thenReturn(expectedResponse);

            StepVerifier.create(franchiseService.renameFranchise(EXISTING_ID, RENAME_REQUEST))
                    .expectNext(expectedResponse)
                    .verifyComplete();

            ArgumentCaptor<Franchise> savedCaptor = ArgumentCaptor.forClass(Franchise.class);
            verify(franchiseRepository, times(1)).findById(EXISTING_ID);
            verify(franchiseRepository, times(1)).save(savedCaptor.capture());
            assertThat(savedCaptor.getValue().getId()).isEqualTo(EXISTING_ID);
            assertThat(savedCaptor.getValue().getName()).isEqualTo("New");
        }

        @Test
        @DisplayName("fails with ResourceNotFoundException when the franchise does not exist")
        void shouldFailWithResourceNotFoundExceptionWhenFranchiseDoesNotExist() {
            when(franchiseRepository.findById(EXISTING_ID)).thenReturn(Mono.empty());

            StepVerifier.create(franchiseService.renameFranchise(EXISTING_ID, RENAME_REQUEST))
                    .expectErrorMatches(error -> error instanceof ResourceNotFoundException
                            && error.getMessage().contains(String.valueOf(EXISTING_ID)))
                    .verify();

            verify(franchiseRepository, times(0)).save(any(Franchise.class));
        }

        @Test
        @DisplayName("propagates the error when findById fails")
        void shouldPropagateErrorWhenFindByIdFails() {
            when(franchiseRepository.findById(EXISTING_ID)).thenReturn(Mono.error(new IllegalStateException("db down")));

            StepVerifier.create(franchiseService.renameFranchise(EXISTING_ID, RENAME_REQUEST))
                    .expectError(IllegalStateException.class)
                    .verify();

            verify(franchiseRepository, times(0)).save(any(Franchise.class));
        }
    }
}