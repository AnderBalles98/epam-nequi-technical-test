package com.example.epamnequitechnicaltest.franchise.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

/**
 * Spring Data R2DBC entity for the {@code branch} table.
 * The default naming strategy splits camel-case property names with '_' and lowercases
 * them, so {@code franchiseId}/{@code createdAt}/{@code updatedAt} map onto the
 * {@code franchise_id}/{@code created_at}/{@code updated_at} columns without explicit
 * {@code @Column} annotations.
 * {@code Instant} fields are used against the {@code TIMESTAMP} columns; see the
 * Franchise mapper documentation for the conversion rationale.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("branch")
public class Branch {

    @Id
    private Long id;

    private Long franchiseId;

    private String name;

    private Instant createdAt;

    private Instant updatedAt;
}