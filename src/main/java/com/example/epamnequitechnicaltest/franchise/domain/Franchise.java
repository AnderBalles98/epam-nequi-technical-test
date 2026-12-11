package com.example.epamnequitechnicaltest.franchise.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

/**
 * Spring Data R2DBC entity for the {@code franchise} table.
 * The default naming strategy splits camel-case property names with '_' and lowercases
 * them, so {@code createdAt}/{@code updatedAt} map onto the {@code created_at}/{@code updated_at}
 * columns without explicit {@code @Column} annotations.
 * {@code Instant} fields are used against the {@code TIMESTAMP} columns; see the mapper
 * documentation for the conversion rationale.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("franchise")
public class Franchise {

    @Id
    private Long id;

    private String name;

    private Instant createdAt;

    private Instant updatedAt;
}