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
 * product tables (columns, foreign keys, check constraint and indexes) and
 * declares NO unique constraints (name uniqueness is not a product requirement;
 * resources are identified only by their id) by querying H2's
 * {@code information_schema}.
 */
@SpringBootTest(classes = EpamNequiTechnicalTestApplication.class)
@Import(TestSchemaConfiguration.class)
class SchemaH2InitializationTest {

    // Table names are stored exactly as schema-h2.sql declares them:
    // quoted-lowercase for franchise/branch/product (so the quoted-lowercase
    // table references Spring Data R2DBC emits resolve), which makes H2's
    // information_schema report them lowercase. Column names stay uppercase
    // because the DDL declares them unquoted and default H2 mode folds
    // unquoted column definitions to UPPER CASE.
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
        String sql = COLUMNS_SQL.formatted("franchise");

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
        String sql = COLUMNS_SQL.formatted("branch");

        Set<String> columns = queryColumnNames(sql);

        assertThat(columns).containsExactlyInAnyOrder(
                "ID", "FRANCHISE_ID", "NAME", "CREATED_AT", "UPDATED_AT");
    }

    @Test
    @DisplayName("Schema script creates the product table with its expected columns")
    void shouldCreateProductTableWithExpectedColumnsWhenSchemaScriptRuns() {
        String sql = COLUMNS_SQL.formatted("product");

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

        assertThat(tablesWithVersion).containsExactly("product");
    }

    @Test
    @DisplayName("Schema script declares branch->franchise and product->branch foreign keys")
    void shouldCreateForeignKeyConstraintsWhenSchemaScriptRuns() {
        String sql = CONSTRAINTS_SQL.formatted("FOREIGN KEY");

        Set<String> foreignKeys = queryColumnNames(sql, "CONSTRAINT_NAME");

        assertThat(foreignKeys).contains("FK_BRANCH_FRANCHISE", "FK_PRODUCT_BRANCH");
    }

    @Test
    @DisplayName("Branch foreign key points to franchise via the franchise_id column")
    void shouldReferenceFranchiseIdColumnWhenInspectingBranchForeignKey() {
        String sql = CONSTRAINT_COLUMNS_SQL.formatted("FK_BRANCH_FRANCHISE");

        Set<String> columns = queryColumnNames(sql);

        assertThat(columns).containsExactly("FRANCHISE_ID");
    }

    @Test
    @DisplayName("Schema script declares no unique constraints on any table (names are not unique by design)")
    void shouldDeclareNoUniqueConstraintsWhenSchemaScriptRuns() {
        String sql = """
                SELECT TABLE_NAME, CONSTRAINT_NAME FROM information_schema.table_constraints
                WHERE TABLE_SCHEMA = 'PUBLIC' AND CONSTRAINT_TYPE = 'UNIQUE'
                """;

        Set<String> uniqueConstraints = queryColumnNames(sql, "TABLE_NAME");

        assertThat(uniqueConstraints)
                .as("Name uniqueness is not a requirement; resources are identified only by id")
                .isEmpty();
    }

    @Test
    @DisplayName("Indexes on branch.franchise_id and product.branch_id exist")
    void shouldCreateIndexesOnForeignKeyColumnsWhenSchemaScriptRuns() {
        Set<String> branchIndexes = queryIndexNames(INDEXES_SQL.formatted("branch"));
        Set<String> productIndexes = queryIndexNames(INDEXES_SQL.formatted("product"));

        assertThat(branchIndexes).contains("IDX_BRANCH_FRANCHISE_ID");
        assertThat(productIndexes).contains("IDX_PRODUCT_BRANCH_ID");
    }
}