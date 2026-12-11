package com.example.epamnequitechnicaltest.franchise.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

/**
 * Spring Data R2DBC entity for the {@code product} table.
 * The default naming strategy splits camel-case property names with '_' and lowercases
 * them, so {@code branchId}/{@code createdAt}/{@code updatedAt} map onto the
 * {@code branch_id}/{@code created_at}/{@code updated_at} columns without explicit
 * {@code @Column} annotations, mirroring {@link Branch}.
 * <p>
 * {@code branchId} is the only owning reference: the branch already determines the
 * franchise through its FK, so the product carries no franchiseId (user decision:
 * creating a product requires only the branch).
 * {@code version} is annotated with {@code @Version} so Spring Data R2DBC performs
 * optimistic locking on updates; it is left null on insert so the initialisation and
 * the schema default ({@code version BIGINT NOT NULL DEFAULT 0}) apply.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("product")
public class Product {

    @Id
    private Long id;

    private Long branchId;

    private String name;

    private Long stock;

    @Version
    private Long version;

    private Instant createdAt;

    private Instant updatedAt;
}