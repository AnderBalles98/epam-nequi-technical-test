package com.example.epamnequitechnicaltest.franchise.service;

import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseResponse;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Use-case contract for the franchise bounded context. Returns {@code Mono} so the
 * caller composes the flow without blocking, per the project reactive conventions.
 */
public interface FranchiseService {

    /**
     * Creates a franchise with an unregistered name.
     *
     * @param request the creation payload, validated upstream
     * @return a {@code Mono} emitting the response of the persisted franchise
     */
    Mono<FranchiseResponse> createFranchise(FranchiseRequest request);

    /**
     * Lists all registered franchises.
     *
     * @return a {@code Mono} emitting the response of every franchise, possibly empty
     */
    Mono<List<FranchiseResponse>> getAllFranchises();
}