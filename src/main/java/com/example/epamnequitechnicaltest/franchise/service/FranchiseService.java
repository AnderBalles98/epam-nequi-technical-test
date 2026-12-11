package com.example.epamnequitechnicaltest.franchise.service;

import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRenameRequest;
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

    /**
     * Renames an existing franchise. Uses PUT semantics: the request carries the
     * single mandatory name attribute, so it fully replaces the stored value.
     *
     * @param franchiseId the identifier of the franchise to rename
     * @param request the rename payload, validated upstream
     * @return a {@code Mono} emitting 200-worthy response of the renamed franchise;
     *         errors with {@code ResourceNotFoundException} when the franchise does not exist
     */
    Mono<FranchiseResponse> renameFranchise(Long franchiseId, FranchiseRenameRequest request);
}