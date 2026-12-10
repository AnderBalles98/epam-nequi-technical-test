package com.example.epamnequitechnicaltest.shared.config;

import com.example.epamnequitechnicaltest.EpamNequiTechnicalTestApplication;
import io.r2dbc.spi.ConnectionFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.test.StepVerifier;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Boots the full application against the test-only in-memory H2 datasource and
 * proves that {@code schema-h2.sql} really created the franchise, branch and
 * product tables (columns, foreign keys and unique constraints) by querying
 * H2's {@code information_schema}.
 */
@SpringBootTest(classes = EpamNequiTechnicalTestApplication.class)
@Import(TestSchemaConfiguration.class)
class SchemaH2InitializationTest {

    private static final String COLUMNS_SQL = """
            SELECT COLUMN_NAME FROM information_schema.columns
            WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = '%s'
            """;

    private static final String CONSTRAINTS_SQL = """
            SELECT CONSTRAINT_NAME FROM information_schema.table_constraints
            WHERE TABLE_SCHEMA = 'PUBLIC' AND CONSTRAINT_TYPE = '%s'
            """;

    private static final String CONSTRAINT_COLUMNS_SQL = """
            SELECT COLUMN_NAME FROM information_schema.key_column_usage
            WHERE CONSTRAINT_NAME = '%s'
            """;

    private static final String INDEXES_SQL = """
            SELECT INDEX_NAME FROM information_schema.indexes
            WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = '%s'
            """;

    @Autowired
    private ConnectionFactory connectionFactory;

    private Set<String> queryColumnNames(String sql) {
        return queryColumnNames(sql, "COLUMN_NAME");
    }

    private Set<String> queryColumnNames(String sql, String columnName) {
        return DatabaseClient.create(connectionFactory).sql(sql)
                .map(row -> row.get(columnName, String.class))
                .all().collect(Collectors.toSet()).block();
    }

    private Set<String> queryIndexNames(String sql) {
        return DatabaseClient.create(connectionFactory).sql(sql)
                .map(row -> row.get("INDEX_NAME", String.class))
                .all().collect(Collectors.toSet()).block();
    }

    @Test
    @DisplayName("Schema script creates the franchise table with its expected columns")
    void shouldCreateFranchiseTableWithExpectedColumnsWhenSchemaScriptRuns() {
        String sql = COLUMNS_SQL.formatted("FRANCHISE");

        StepVerifier.create(DatabaseClient.create(connectionFactory).sql(sql)
                        .map(row -> row.get("COLUMN_NAME", String.class))
                        .all()
                        .collect(Collectors.toSet()))
                .assertNext(columns -> assertThat(columns).containsExactlyInAnyOrder(
                        "ID", "NAME", "CREATED_AT", "UPDATED_AT"))
                .verifyComplete();
    }

    @Test
    @DisplayName("Schema script creates the branch table with its expected columns")
    void shouldCreateBranchTableWithExpectedColumnsWhenSchemaScriptRuns() {
        String sql = COLUMNS_SQL.formatted("BRANCH");

        Set<String> columns = queryColumnNames(sql);

        assertThat(columns).containsExactlyInAnyOrder(
                "ID", "FRANCHISE_ID", "NAME", "CREATED_AT", "UPDATED_AT");
    }

    @Test
    @DisplayName("Schema script creates the product table with its expected columns")
    void shouldCreateProductTableWithExpectedColumnsWhenSchemaScriptRuns() {
        String sql = COLUMNS_SQL.formatted("PRODUCT");

        Set<String> columns = queryColumnNames(sql);

        assertThat(columns).containsExactlyInAnyOrder(
                "ID", "BRANCH_ID", "NAME", "STOCK", "VERSION", "CREATED_AT", "UPDATED_AT");
    }

    @Test
    @DisplayName("Optimistic-locking version column exists only in product, not in franchise or branch")
    void shouldDefineVersionColumnOnlyInProductWhenSchemaScriptRuns() {
        String sql = """
                SELECT TABLE_NAME FROM information_schema.columns
                WHERE TABLE_SCHEMA = 'PUBLIC' AND COLUMN_NAME = 'VERSION'
                """;

        Set<String> tablesWithVersion = queryColumnNames(sql, "TABLE_NAME");

        assertThat(tablesWithVersion).containsExactly("PRODUCT");
    }

    @Test
    @DisplayName("Schema script declares branch->franchise and product->branch foreign keys")
    void shouldCreateForeignKeyConstraintsWhenSchemaScriptRuns() {
        String sql = CONSTRAINTS_SQL.formatted("FOREIGN KEY");

        Set<String> foreignKeys = queryColumnNames(sql, "CONSTRAINT_NAME");

        assertThat(foreignKeys).contains("FK_BRANCH_FRANCHISE", "FK_PRODUCT_BRANCH");
    }

    @Test
    @DisplayName("Schema script declares the two unique constraints on names")
    void shouldCreateUniqueConstraintsWhenSchemaScriptRuns() {
        String sql = CONSTRAINTS_SQL.formatted("UNIQUE");

        Set<String> uniqueConstraints = queryColumnNames(sql, "CONSTRAINT_NAME");

        assertThat(uniqueConstraints).contains(
                "UK_FRANCHISE_NAME", "UK_BRANCH_FRANCHISE_NAME", "UK_PRODUCT_BRANCH_NAME");
    }

    @Test
    @DisplayName("Branch foreign key points to franchise via the franchise_id column")
    void shouldReferenceFranchiseIdColumnWhenInspectingBranchForeignKey() {
        String sql = CONSTRAINT_COLUMNS_SQL.formatted("FK_BRANCH_FRANCHISE");

        Set<String> columns = queryColumnNames(sql);

        assertThat(columns).containsExactly("FRANCHISE_ID");
    }

    @Test
    @DisplayName("Unique constraint uk_branch_franchise_name covers franchise_id and name")
    void shouldCoverFranchiseIdAndNameWhenInspectingBranchUniqueConstraintColumns() {
        String sql = CONSTRAINT_COLUMNS_SQL.formatted("UK_BRANCH_FRANCHISE_NAME");

        Set<String> columns = queryColumnNames(sql);

        assertThat(columns).containsExactlyInAnyOrder("FRANCHISE_ID", "NAME");
    }

    @Test
    @DisplayName("Unique constraint uk_product_branch_name covers branch_id and name")
    void shouldCoverBranchIdAndNameWhenInspectingProductUniqueConstraintColumns() {
        String sql = CONSTRAINT_COLUMNS_SQL.formatted("UK_PRODUCT_BRANCH_NAME");

        Set<String> columns = queryColumnNames(sql);

        assertThat(columns).containsExactlyInAnyOrder("BRANCH_ID", "NAME");
    }

    @Test
    @DisplayName("Indexes on branch.franchise_id and product.branch_id exist")
    void shouldCreateIndexesOnForeignKeyColumnsWhenSchemaScriptRuns() {
        Set<String> branchIndexes = queryIndexNames(INDEXES_SQL.formatted("BRANCH"));
        Set<String> productIndexes = queryIndexNames(INDEXES_SQL.formatted("PRODUCT"));

        assertThat(branchIndexes).contains("IDX_BRANCH_FRANCHISE_ID");
        assertThat(productIndexes).contains("IDX_PRODUCT_BRANCH_ID");
    }
}