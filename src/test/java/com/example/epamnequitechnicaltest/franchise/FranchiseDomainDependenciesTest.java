package com.example.epamnequitechnicaltest.franchise;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Plain JUnit 5 test (no Spring context) that proves Lombok annotation
 * processing and Jakarta Bean Validation are usable from the project's
 * test classpath.
 */
class FranchiseDomainDependenciesTest {

    private static final String VALID_NAME = "Franchise A";

    @RequiredArgsConstructor
    static class LombokSample {
        private final String name;

        String getName() {
            return name;
        }
    }

    static class ValidationSample {
        @NotBlank
        private String name;

        ValidationSample(String name) {
            this.name = name;
        }
    }

    @Test
    @DisplayName("Lombok generates the required-args constructor and the field assignment works")
    void shouldGenerateConstructorWhenRequiredArgsConstructorIsApplied() {
        LombokSample sample = new LombokSample(VALID_NAME);

        assertThat(sample.getName()).isEqualTo(VALID_NAME);
    }

    @Test
    @DisplayName("Validator reports no violations for a valid bean")
    void shouldReturnEmptyViolationsWhenValueIsNotBlank() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

        Set<ConstraintViolation<ValidationSample>> violations =
                validator.validate(new ValidationSample(VALID_NAME));

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Validator reports exactly one violation when value is blank")
    void shouldReturnSingleViolationWhenValueIsBlank() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

        Set<ConstraintViolation<ValidationSample>> nullViolations =
                validator.validate(new ValidationSample(null));
        Set<ConstraintViolation<ValidationSample>> blankViolations =
                validator.validate(new ValidationSample("   "));

        assertThat(nullViolations).hasSize(1);
        assertThat(blankViolations).hasSize(1);
    }
}