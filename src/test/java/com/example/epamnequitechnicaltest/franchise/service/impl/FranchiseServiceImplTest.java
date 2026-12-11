package com.example.epamnequitechnicaltest.franchise.service.impl;

import com.example.epamnequitechnicaltest.franchise.domain.Franchise;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseResponse;
import com.example.epamnequitechnicaltest.franchise.mapper.FranchiseMapper;
import com.example.epamnequitechnicaltest.franchise.repository.FranchiseRepository;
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
}