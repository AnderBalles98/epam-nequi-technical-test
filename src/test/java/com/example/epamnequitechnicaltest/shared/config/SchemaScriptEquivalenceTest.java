package com.example.epamnequitechnicaltest.shared.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves, without a PostgreSQL server, that the deployment PostgreSQL script
 * ({@code docker/postgres/conf/init-postgresql.sql}) is structurally
 * equivalent to {@code schema-h2.sql}: same tables, same columns
 * (with the same type family), same unique constraints, same foreign keys,
 * the same stock check constraint and the same supporting indexes.
 *
 * <p>The scripts are parsed with a small deterministic parser (no external SQL
 * parser dependency): comments are stripped, statements are split on {@code ;},
 * and each {@code CREATE TABLE} / {@code CREATE INDEX} statement is decoded
 * into records that can be compared with AssertJ. Column types are reduced to
 * a family (BIGINT, VARCHAR, TIMESTAMP, ...) so dialect differences in length
 * or precision do not matter, while real type mismatches do.
 */
class SchemaScriptEquivalenceTest {

    private static final String H2_SCRIPT_LOCATION = "classpath:schema-h2.sql";
    // Deployment configuration folder, read from disk relative to the project
    // root (the same style RuntimeDataSourceConfigurationTest uses for
    // src/main/resources/application.yaml); the H2 script stays on the classpath.
    private static final String POSTGRESQL_SCRIPT_LOCATION =
            Path.of("docker", "postgres", "conf", "init-postgresql.sql").toString();

    private static final String TABLE_FRANCHISE = "franchise";
    private static final String TABLE_BRANCH = "branch";
    private static final String TABLE_PRODUCT = "product";
    private static final Set<String> EXPECTED_TABLES = Set.of(TABLE_FRANCHISE, TABLE_BRANCH, TABLE_PRODUCT);

    private static final String COLUMN_ID = "id";
    private static final String COLUMN_NAME = "name";
    private static final String COLUMN_VERSION = "version";
    private static final String COLUMN_CREATED_AT = "created_at";
    private static final String COLUMN_UPDATED_AT = "updated_at";
    private static final String COLUMN_FRANCHISE_ID = "franchise_id";
    private static final String COLUMN_BRANCH_ID = "branch_id";
    private static final String COLUMN_STOCK = "stock";

    private static final String UK_FRANCHISE_NAME = "uk_franchise_name";
    private static final String UK_BRANCH_FRANCHISE_NAME = "uk_branch_franchise_name";
    private static final String UK_PRODUCT_BRANCH_NAME = "uk_product_branch_name";
    private static final String FK_BRANCH_FRANCHISE = "fk_branch_franchise";
    private static final String FK_PRODUCT_BRANCH = "fk_product_branch";

    private static final String INDEX_BRANCH_FRANCHISE_ID = "idx_branch_franchise_id";
    private static final String INDEX_PRODUCT_BRANCH_ID = "idx_product_branch_id";

    // No trailing \b: a word boundary does not exist between "(" and ")", so it
    // would break the parameterized alternatives such as VARCHAR(n).
    private static final Pattern TYPE_FAMILY = Pattern.compile(
            "^(BIGINT\\b|INTEGER\\b|SMALLINT\\b|SERIAL\\b|BOOLEAN\\b|TEXT\\b"
                    + "|VARCHAR\\s*\\(\\s*\\d+\\s*\\)"
                    + "|CHAR\\s*\\(\\s*\\d+\\s*\\)"
                    + "|NUMERIC\\s*\\(\\s*\\d+\\s*(,\\s*\\d+\\s*)?\\)"
                    + "|TIMESTAMP(\\s+WITH\\s+TIME\\s+ZONE)?)");

    private static final Pattern CREATE_TABLE = Pattern.compile(
            "^CREATE\\s+TABLE\\s+(\\w+)\\s*\\((.*)\\)\\s*$", Pattern.DOTALL);

    private static final Pattern CREATE_INDEX = Pattern.compile(
            "^CREATE\\s+INDEX\\s+(\\w+)\\s+ON\\s+(\\w+)\\s*\\(([^)]+)\\)\\s*$");

    private static final Pattern UNIQUE_CONSTRAINT = Pattern.compile(
            "^CONSTRAINT\\s+(\\w+)\\s+UNIQUE\\s*\\(([^)]+)\\)");

    private static final Pattern FOREIGN_KEY_CONSTRAINT = Pattern.compile(
            "^CONSTRAINT\\s+(\\w+)\\s+FOREIGN\\s+KEY\\s*\\(([^)]+)\\)\\s*"
                    + "REFERENCES\\s+(\\w+)\\s*\\(([^)]+)\\)"
                    + "(\\s+ON\\s+DELETE\\s+CASCADE)?");

    private static final Pattern CHECK_CONSTRAINT = Pattern.compile("CHECK\\s*\\((.+)\\)\\s*$");

    record Table(String name,
                 Map<String, String> columns,
                 Set<String> uniqueConstraints,
                 Set<String> foreignKeys,
                 Set<String> checkExpressions,
                 Set<String> indexes) {
    }

    record SchemaScript(Map<String, Table> tables) {

        Set<String> tableNames() {
            return tables.keySet();
        }
    }

    @Test
    @DisplayName("Both scripts define the same set of tables")
    void shouldDefineSameTablesWhenBothScriptsAreParsed() {
        SchemaScript h2 = parseScript(H2_SCRIPT_LOCATION);
        SchemaScript postgresql = parseScript(POSTGRESQL_SCRIPT_LOCATION);

        assertThat(h2.tableNames()).containsExactlyInAnyOrderElementsOf(EXPECTED_TABLES);
        assertThat(postgresql.tableNames())
                .as("Table sets of %s and %s must match", H2_SCRIPT_LOCATION, POSTGRESQL_SCRIPT_LOCATION)
                .containsExactlyInAnyOrderElementsOf(h2.tableNames());
    }

    @Test
    @DisplayName("Both scripts define the same columns with the same type families per table")
    void shouldDefineSameColumnsWithSameTypeFamiliesWhenBothScriptsAreParsed() {
        SchemaScript h2 = parseScript(H2_SCRIPT_LOCATION);
        SchemaScript postgresql = parseScript(POSTGRESQL_SCRIPT_LOCATION);

        for (String tableName : h2.tableNames()) {
            assertThat(postgresql.tables().get(tableName))
                    .as("Table %s must exist in %s", tableName, POSTGRESQL_SCRIPT_LOCATION)
                    .isNotNull();
            assertThat(postgresql.tables().get(tableName).columns())
                    .as("Columns of table %s must match between %s and %s",
                            tableName, H2_SCRIPT_LOCATION, POSTGRESQL_SCRIPT_LOCATION)
                    .containsExactlyEntriesOf(h2.tables().get(tableName).columns());
        }
    }

    @Test
    @DisplayName("Both scripts define the optimistic-locking version column only on the product table")
    void shouldDefineVersionColumnOnlyInProductWhenBothScriptsAreParsed() {
        SchemaScript h2 = parseScript(H2_SCRIPT_LOCATION);
        SchemaScript postgresql = parseScript(POSTGRESQL_SCRIPT_LOCATION);

        assertThat(h2.tables().get(TABLE_PRODUCT).columns()).containsKey(COLUMN_VERSION);
        assertThat(h2.tables().get(TABLE_FRANCHISE).columns()).doesNotContainKey(COLUMN_VERSION);
        assertThat(h2.tables().get(TABLE_BRANCH).columns()).doesNotContainKey(COLUMN_VERSION);

        assertThat(postgresql.tables().get(TABLE_PRODUCT).columns())
                .as("Product version column must exist in %s", POSTGRESQL_SCRIPT_LOCATION)
                .containsKey(COLUMN_VERSION);
        assertThat(postgresql.tables().get(TABLE_FRANCHISE).columns())
                .as("Franchise must not define a version column in %s", POSTGRESQL_SCRIPT_LOCATION)
                .doesNotContainKey(COLUMN_VERSION);
        assertThat(postgresql.tables().get(TABLE_BRANCH).columns())
                .as("Branch must not define a version column in %s", POSTGRESQL_SCRIPT_LOCATION)
                .doesNotContainKey(COLUMN_VERSION);
    }

    @Test
    @DisplayName("Both scripts declare the same named unique constraints with the same columns")
    void shouldDeclareSameUniqueConstraintsWhenBothScriptsAreParsed() {
        SchemaScript h2 = parseScript(H2_SCRIPT_LOCATION);
        SchemaScript postgresql = parseScript(POSTGRESQL_SCRIPT_LOCATION);

        assertThat(h2.tables().get(TABLE_FRANCHISE).uniqueConstraints())
                .containsExactly(UK_FRANCHISE_NAME + ": " + List.of(COLUMN_NAME));
        assertThat(h2.tables().get(TABLE_BRANCH).uniqueConstraints())
                .containsExactly(UK_BRANCH_FRANCHISE_NAME + ": "
                        + List.of(COLUMN_FRANCHISE_ID, COLUMN_NAME));
        assertThat(h2.tables().get(TABLE_PRODUCT).uniqueConstraints())
                .containsExactly(UK_PRODUCT_BRANCH_NAME + ": "
                        + List.of(COLUMN_BRANCH_ID, COLUMN_NAME));

        for (String tableName : h2.tableNames()) {
            assertThat(postgresql.tables().get(tableName).uniqueConstraints())
                    .as("Unique constraints of table %s must match between %s and %s",
                            tableName, H2_SCRIPT_LOCATION, POSTGRESQL_SCRIPT_LOCATION)
                    .containsExactlyInAnyOrderElementsOf(h2.tables().get(tableName).uniqueConstraints());
        }
    }

    @Test
    @DisplayName("Both scripts declare the same foreign keys including column mapping and ON DELETE CASCADE")
    void shouldDeclareSameForeignKeysWhenBothScriptsAreParsed() {
        SchemaScript h2 = parseScript(H2_SCRIPT_LOCATION);
        SchemaScript postgresql = parseScript(POSTGRESQL_SCRIPT_LOCATION);

        assertThat(h2.tables().get(TABLE_BRANCH).foreignKeys())
                .containsExactly(FK_BRANCH_FRANCHISE + ":(" + COLUMN_FRANCHISE_ID + ") -> "
                        + TABLE_FRANCHISE + "(" + COLUMN_ID + ") ON DELETE CASCADE");
        assertThat(h2.tables().get(TABLE_PRODUCT).foreignKeys())
                .containsExactly(FK_PRODUCT_BRANCH + ":(" + COLUMN_BRANCH_ID + ") -> "
                        + TABLE_BRANCH + "(" + COLUMN_ID + ") ON DELETE CASCADE");

        for (String tableName : h2.tableNames()) {
            assertThat(postgresql.tables().get(tableName).foreignKeys())
                    .as("Foreign keys of table %s must match between %s and %s",
                            tableName, H2_SCRIPT_LOCATION, POSTGRESQL_SCRIPT_LOCATION)
                    .containsExactlyInAnyOrderElementsOf(h2.tables().get(tableName).foreignKeys());
        }
    }

    @Test
    @DisplayName("Both scripts declare the non-negative stock check constraint on the product table")
    void shouldDeclareStockCheckConstraintWhenBothScriptsAreParsed() {
        SchemaScript h2 = parseScript(H2_SCRIPT_LOCATION);
        SchemaScript postgresql = parseScript(POSTGRESQL_SCRIPT_LOCATION);

        String expectedStockCheck = COLUMN_STOCK + " >= 0";
        assertThat(h2.tables().get(TABLE_PRODUCT).checkExpressions())
                .contains(expectedStockCheck);
        assertThat(postgresql.tables().get(TABLE_PRODUCT).checkExpressions())
                .as("Product stock check must exist in %s like it does in %s",
                        POSTGRESQL_SCRIPT_LOCATION, H2_SCRIPT_LOCATION)
                .contains(expectedStockCheck);
    }

    @Test
    @DisplayName("Both scripts create the same indexes on the same columns")
    void shouldCreateSameIndexesWhenBothScriptsAreParsed() {
        SchemaScript h2 = parseScript(H2_SCRIPT_LOCATION);
        SchemaScript postgresql = parseScript(POSTGRESQL_SCRIPT_LOCATION);

        assertThat(h2.tables().get(TABLE_BRANCH).indexes())
                .containsExactly(INDEX_BRANCH_FRANCHISE_ID + ": (" + COLUMN_FRANCHISE_ID + ")");
        assertThat(h2.tables().get(TABLE_PRODUCT).indexes())
                .containsExactly(INDEX_PRODUCT_BRANCH_ID + ": (" + COLUMN_BRANCH_ID + ")");

        for (String tableName : h2.tableNames()) {
            assertThat(postgresql.tables().get(tableName).indexes())
                    .as("Indexes of table %s must match between %s and %s",
                            tableName, H2_SCRIPT_LOCATION, POSTGRESQL_SCRIPT_LOCATION)
                    .containsExactlyInAnyOrderElementsOf(h2.tables().get(tableName).indexes());
        }
    }

    // ---------------------------------------------------------------------
    // Deterministic script parsing (no external SQL parser dependency).
    // ---------------------------------------------------------------------

    private SchemaScript parseScript(String classpathLocation) {
        String sql = readScript(classpathLocation);
        Map<String, Table> tables = new LinkedHashMap<>();
        for (String statement : splitStatements(sql)) {
            if (statement.isEmpty()) {
                continue;
            }
            Matcher createTable = CREATE_TABLE.matcher(statement);
            Matcher createIndex = CREATE_INDEX.matcher(statement);
            if (createTable.matches()) {
                String tableName = createTable.group(1).toLowerCase(Locale.ROOT);
                tables.put(tableName, parseTable(createTable.group(1).toLowerCase(Locale.ROOT), createTable.group(2)));
            } else if (createIndex.matches()) {
                String indexName = createIndex.group(1).toLowerCase(Locale.ROOT);
                String tableName = createIndex.group(2).toLowerCase(Locale.ROOT);
                List<String> columns = columnList(createIndex.group(3));
                Table existing = requireTable(tables, tableName, classpathLocation);
                Set<String> indexes = new java.util.LinkedHashSet<>(existing.indexes());
                indexes.add(indexName + ": (" + String.join(", ", columns) + ")");
                tables.put(tableName, withIndexes(existing, indexes));
            }
        }
        return new SchemaScript(tables);
    }

    private String readScript(String classpathLocation) {
        if (classpathLocation.startsWith("classpath:")) {
            String resourcePath = classpathLocation.substring("classpath:".length());
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
                assertThat(in)
                        .as("Script %s must exist on the test classpath (resource %s)", classpathLocation, resourcePath)
                        .isNotNull();
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new UncheckedIOException("Could not read script " + classpathLocation, e);
            }
        }
        // File-system location: resolved relative to the project root, which is
        // Maven's working directory when tests run (same convention as the
        // Path.of("src", "main", "resources", ...) lookup in
        // RuntimeDataSourceConfigurationTest).
        Path scriptPath = Path.of(classpathLocation);
        try {
            assertThat(scriptPath)
                    .as("Script %s must exist relative to the project root", scriptPath)
                    .exists();
            return Files.readString(scriptPath, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read script " + scriptPath, e);
        }
    }

    private List<String> splitStatements(String sql) {
        String withoutComments = sql.lines()
                .map(line -> line.contains("--") ? line.substring(0, line.indexOf("--")) : line)
                .collect(Collectors.joining("\n"))
                .toUpperCase(Locale.ROOT);
        List<String> statements = new ArrayList<>();
        for (String candidate : withoutComments.split(";")) {
            String trimmed = candidate.trim();
            if (!trimmed.isEmpty()) {
                statements.add(trimmed);
            }
        }
        return statements;
    }

    private Table parseTable(String tableName, String body) {
        Map<String, String> columns = new LinkedHashMap<>();
        Set<String> uniqueConstraints = new java.util.LinkedHashSet<>();
        Set<String> foreignKeys = new java.util.LinkedHashSet<>();
        Set<String> checkExpressions = new java.util.LinkedHashSet<>();

        for (String definition : splitTopLevel(body)) {
            if (definition.startsWith("CONSTRAINT")) {
                Matcher unique = UNIQUE_CONSTRAINT.matcher(definition);
                Matcher foreignKey = FOREIGN_KEY_CONSTRAINT.matcher(definition);
                if (unique.find()) {
                    uniqueConstraints.add(unique.group(1).toLowerCase(Locale.ROOT) + ": "
                            + columnList(unique.group(2)));
                } else if (foreignKey.matches()) {
                    String cascade = foreignKey.group(5) == null ? "" : " ON DELETE CASCADE";
                    // Groups come from a statement that was uppercased for splitting;
                    // identifiers are normalized back to lower case before recording.
                    foreignKeys.add(foreignKey.group(1).toLowerCase(Locale.ROOT) + ":("
                            + foreignKey.group(2).toLowerCase(Locale.ROOT).replace(" ", "") + ")"
                            + " -> " + foreignKey.group(3).toLowerCase(Locale.ROOT) + "("
                            + foreignKey.group(4).toLowerCase(Locale.ROOT).replace(" ", "") + ")" + cascade);
                } else {
                    throw new IllegalStateException("Unrecognized table constraint: " + definition);
                }
            } else {
                String[] tokens = definition.split("\\s+");
                String columnName = tokens[0].toLowerCase(Locale.ROOT);
                // The type may be one or two tokens wide (e.g. "VARCHAR(120)",
                // "TIMESTAMP WITH TIME ZONE"), so try successively longer spans.
                String typeFamilyText = null;
                for (int typeTokenCount = 1; typeTokenCount <= Math.min(4, tokens.length); typeTokenCount++) {
                    Matcher typeFamily = TYPE_FAMILY.matcher(joinTokens(tokens, 1, typeTokenCount));
                    if (typeFamily.lookingAt()) {
                        typeFamilyText = typeFamily.group(1);
                        break;
                    }
                }
                if (typeFamilyText == null) {
                    throw new IllegalStateException(
                            "Unrecognized type family for column " + columnName + ": " + definition);
                }
                columns.put(columnName, normalizeTypeFamily(typeFamilyText));
                Matcher check = CHECK_CONSTRAINT.matcher(definition);
                if (check.find()) {
                    checkExpressions.add(check.group(1).replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        return new Table(tableName, columns, uniqueConstraints, foreignKeys, checkExpressions, Set.of());
    }

    private String joinTokens(String[] tokens, int fromInclusive, int toExclusive) {
        return String.join(" ", java.util.Arrays.copyOfRange(tokens, fromInclusive, toExclusive));
    }

    private String normalizeTypeFamily(String family) {
        return family.replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    private List<String> columnList(String rawColumns) {
        List<String> columns = new ArrayList<>();
        for (String column : rawColumns.split(",")) {
            columns.add(column.trim().toLowerCase(Locale.ROOT));
        }
        return columns;
    }

    private List<String> splitTopLevel(String body) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        StringBuilder current = new StringBuilder();
        for (char c : body.toCharArray()) {
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
            }
            if (c == ',' && depth == 0) {
                parts.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (!current.isEmpty()) {
            parts.add(current.toString().trim());
        }
        return parts;
    }

    private Table requireTable(Map<String, Table> tables, String tableName, String classpathLocation) {
        Table table = tables.get(tableName);
        assertThat(table)
                .as("Index in %s references unknown table %s", classpathLocation, tableName)
                .isNotNull();
        return table;
    }

    private Table withIndexes(Table table, Set<String> indexes) {
        return new Table(table.name(), table.columns(), table.uniqueConstraints(),
                table.foreignKeys(), table.checkExpressions(), indexes);
    }
}