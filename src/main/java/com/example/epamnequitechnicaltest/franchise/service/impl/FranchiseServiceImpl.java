package com.example.epamnequitechnicaltest.franchise.service.impl;

import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseResponse;
import com.example.epamnequitechnicaltest.franchise.mapper.FranchiseMapper;
import com.example.epamnequitechnicaltest.franchise.repository.FranchiseRepository;
import com.example.epamnequitechnicaltest.franchise.service.FranchiseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Reactive implementation of {@link FranchiseService}.
 * <p>
 * Creation is a single reactive chain: map the request to an entity, save it and
 * map the saved entity back to a response. Duplicate names are allowed by design:
 * name uniqueness is not a requirement of the technical test, and franchises are
 * identified only by their id (listing endpoints expose the ids to clients).
 */
@Service
@RequiredArgsConstructor
public class FranchiseServiceImpl implements FranchiseService {

    private final FranchiseRepository franchiseRepository;

    private final FranchiseMapper franchiseMapper;

    @Override
    public Mono<FranchiseResponse> createFranchise(FranchiseRequest request) {
        return franchiseRepository.save(franchiseMapper.toEntity(request))
                .map(franchiseMapper::toResponse);
    }

    @Override
    public Mono<List<FranchiseResponse>> getAllFranchises() {
        return franchiseRepository.findAll()
                .map(franchiseMapper::toResponse)
                .collectList();
    }
}