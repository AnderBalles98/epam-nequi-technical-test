package com.example.epamnequitechnicaltest.shared.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.reactive.resource.NoResourceFoundException;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Translates cross-cutting web layer exceptions into RFC 7807 problem
 * representations so clients never receive stack traces or internal details.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Maps bean validation failures on the request body to a 400 problem
     * document listing each offending field with its constraint message.
     *
     * @param exception the bind exception carrying the field errors
     * @return a {@code Mono} emitting the 400 problem detail
     */
    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ProblemDetail> handleValidationErrors(WebExchangeBindException exception) {
        List<FieldValidationError> fieldErrors = exception.getBindingResult().getFieldErrors()
                .stream()
                .map(fieldError -> new FieldValidationError(
                        fieldError.getField(),
                        fieldError.getDefaultMessage()))
                .toList();

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "The request body contains invalid fields");
        problemDetail.setTitle("Bad Request");
        problemDetail.setProperty("errors", fieldErrors);
        return Mono.just(problemDetail);
    }

    /**
     * Maps a missing domain resource to a 404 problem document that names
     * the resource type and the offending identifier.
     *
     * @param exception the exception carrying the missing resource name and id
     * @return a {@code Mono} emitting the 404 problem detail
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public Mono<ProblemDetail> handleResourceNotFound(ResourceNotFoundException exception) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage());
        problemDetail.setTitle("Not Found");
        problemDetail.setProperty("resource", exception.getResource());
        problemDetail.setProperty("id", exception.getId());
        return Mono.just(problemDetail);
    }

    /**
     * Maps requests for unmapped paths to a 404 problem document instead of
     * letting the catch-all turn WebFlux's NoResourceFoundException into a
     * misleading 500. Covers unknown URLs, typos and actuator endpoints that
     * are deliberately not exposed over HTTP.
     *
     * @param exception the no-resource-found exception thrown by the router
     * @return a {@code Mono} emitting the 404 problem detail
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public Mono<ProblemDetail> handleNoResourceFound(NoResourceFoundException exception) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                "No resource found for this path");
        problemDetail.setTitle("Not Found");
        return Mono.just(problemDetail);
    }

    /**
     * Catch-all mapping for any unhandled exception: the stack trace is logged
     * server-side while the client receives only a generic 500 problem document,
     * so internal messages are never leaked in the response body.
     *
     * @param exception the unhandled exception
     * @return a {@code Mono} emitting the generic 500 problem detail
     */
    @ExceptionHandler(Exception.class)
    public Mono<ProblemDetail> handleUnexpectedError(Exception exception) {
        log.error("Unexpected error processing the request", exception);
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Unexpected error processing the request");
        problemDetail.setTitle("Internal Server Error");
        return Mono.just(problemDetail);
    }
}