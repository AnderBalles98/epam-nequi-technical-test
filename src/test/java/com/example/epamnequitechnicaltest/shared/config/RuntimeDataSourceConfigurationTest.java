package com.example.epamnequitechnicaltest.shared.config;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Locks the PRODUCTION datasource contract declared in
 * {@code src/main/resources/application.yaml} without booting a Spring context
 * (so the H2 overrides in {@code src/test/resources/application.yaml} never
 * interfere) and without any database connection: the YAML file is parsed
 * directly with SnakeYAML and every assertion is a plain string check.
 *
 * <p>Contract encoded here:
 * <ul>
 *   <li>{@code spring.r2dbc.url} targets PostgreSQL via env-var placeholders
 *       ({@code ${DB_HOST:localhost}}, {@code ${DB_PORT:5432}},
 *       {@code ${DB_NAME:franquicias}}) so the same artifact runs in any
 *       deployment without editing the file.</li>
 *   <li>{@code spring.r2dbc.username} / {@code spring.r2dbc.password} are
 *       env-var placeholders, never literal secrets committed to source.</li>
 *   <li>{@code spring.sql.init.mode} is {@code never}: the PostgreSQL DDL
 *       ({@code docker/postgres/conf/init-postgresql.sql}) is applied by the deployment
 *       (container {@code docker-entrypoint-initdb.d}), not by the app.</li>
 *   <li>Production config declares no H2 console settings.</li>
 *   <li>No H2 R2DBC URL leaks into the production config (guard against
 *       copy-paste from the test config).</li>
 * </ul>
 */
class RuntimeDataSourceConfigurationTest {

    private static final Path PRODUCTION_CONFIG =
            Path.of("src", "main", "resources", "application.yaml");

    private static final String DB_HOST_PLACEHOLDER = "${DB_HOST:localhost}";
    private static final String DB_PORT_PLACEHOLDER = "${DB_PORT:5432}";
    private static final String DB_NAME_PLACEHOLDER = "${DB_NAME:franquicias}";
    private static final String DB_USER_PLACEHOLDER = "${DB_USER:postgres}";
    private static final String DB_PASSWORD_PLACEHOLDER = "${DB_PASSWORD:postgres}";

    private static Map<String, Object> springRoot;

    @BeforeAll
    static void loadProductionConfig() {
        try (InputStream in = Files.newInputStream(PRODUCTION_CONFIG)) {
            springRoot = new Yaml().load(in);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + PRODUCTION_CONFIG, e);
        }
    }

    @Test
    @DisplayName("spring.r2dbc.url is a PostgreSQL R2DBC URL parameterized by env vars")
    void shouldDeclarePostgreSqlUrlWithEnvPlaceholdersWhenReadingSpringR2dbcUrl() {
        String url = r2dbcString("url");

        assertThat(url).startsWith("r2dbc:postgresql://");
        assertThat(url).contains(DB_HOST_PLACEHOLDER);
        assertThat(url).contains(DB_PORT_PLACEHOLDER);
        assertThat(url).contains(DB_NAME_PLACEHOLDER);
    }

    @Test
    @DisplayName("spring.r2dbc.username is an env-var placeholder, not a literal secret")
    void shouldDeclareEnvVarPlaceholderForR2dbcUsernameWhenReadingSpringR2dbcCredentials() {
        assertThat(r2dbcString("username")).isEqualTo(DB_USER_PLACEHOLDER);
    }

    @Test
    @DisplayName("spring.r2dbc.password is an env-var placeholder, not a literal secret")
    void shouldDeclareEnvVarPlaceholderForR2dbcPasswordWhenReadingSpringR2dbcCredentials() {
        assertThat(r2dbcString("password")).isEqualTo(DB_PASSWORD_PLACEHOLDER);
    }

    @Test
    @DisplayName("spring.sql.init.mode is never because the deployment applies the PostgreSQL DDL")
    void shouldDisableSqlInitializationWhenReadingSqlInitMode() {
        String initMode = string("spring", "sql", "init", "mode");

        assertThat(initMode).isEqualTo("never");
    }

    @Test
    @DisplayName("Production config declares no H2 console settings")
    void shouldDeclareNoH2SettingsWhenReadingProductionConfig() {
        @SuppressWarnings("unchecked")
        Map<String, Object> spring = (Map<String, Object>) springRoot.get("spring");

        assertThat(spring).doesNotContainKey("h2");
    }

    @Test
    @DisplayName("Production config never references an H2 R2DBC URL")
    void shouldNotReferenceH2UrlWhenReadingProductionConfig() {
        String url = r2dbcString("url");

        assertThat(url).doesNotContain("r2dbc:h2");
    }

    private static String r2dbcString(String key) {
        return string("spring", "r2dbc", key);
    }

    @SuppressWarnings("unchecked")
    private static String string(String... path) {
        Object node = springRoot;
        for (String segment : path) {
            assertThat(node).as("YAML section '%s'", segment).isInstanceOf(Map.class);
            node = ((Map<String, Object>) node).get(segment);
            assertThat(node)
                    .as("Property '%s' missing in %s", String.join(".", path), PRODUCTION_CONFIG)
                    .isNotNull();
        }
        return node.toString();
    }
}