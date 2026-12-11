package com.example.epamnequitechnicaltest.franchise.controller;

import com.example.epamnequitechnicaltest.franchise.dto.FranchiseRequest;
import com.example.epamnequitechnicaltest.franchise.dto.FranchiseResponse;
import com.example.epamnequitechnicaltest.franchise.service.FranchiseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * HTTP adapter for the franchise bounded context. Only translates requests to
 * the use-case contract; all business logic lives in {@link FranchiseService}.
 */
@RestController
@RequestMapping("/api/v1/franchises")
@RequiredArgsConstructor
public class FranchiseController {

    private final FranchiseService franchiseService;

    /**
     * Creates a franchise and responds with 201 Created; the newly created
     * franchise representation is returned in the response body only (the id
     * is in the body, and no Location header is emitted).
     *
     * @param request the validated creation payload
     * @return a {@code Mono} emitting 201 Created with the franchise representation
     */
    @PostMapping
    public Mono<ResponseEntity<FranchiseResponse>> createFranchise(
            @Valid @RequestBody FranchiseRequest request) {
        return franchiseService.createFranchise(request)
                .map(response -> ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(response));
    }

    /**
     * Lists all registered franchises in a 200 response body.
     *
     * @return a {@code Mono} emitting the list of every franchise representation
     */
    @GetMapping
    public Mono<List<FranchiseResponse>> findAllFranchises() {
        return franchiseService.getAllFranchises();
    }
}