package com.example.epamnequitechnicaltest.shared.config;

import com.example.epamnequitechnicaltest.EpamNequiTechnicalTestApplication;
import io.r2dbc.spi.ConnectionFactory;
import io.r2dbc.spi.ConnectionFactoryMetadata;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Characterization test that locks the test datasource contract declared in
 * {@code src/test/resources/application.yaml}: every {@code @SpringBootTest}
 * in this module must run against the in-memory H2 database with
 * {@code DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE},
 * so the schema executed by
 * {@link TestSchemaConfiguration} and the data written by tests survive across
 * connections and never depend on the JVM-exit lifecycle.
 */
@SpringBootTest(classes = EpamNequiTechnicalTestApplication.class)
class TestDatasourceConfigurationTest {

    private static final String R2DBC_URL_PROPERTY = "spring.r2dbc.url";

    private static final String EXPECTED_H2_URL =
            "r2dbc:h2:mem:///franquicias_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE";

    @Autowired
    private ConnectionFactory connectionFactory;

    @Autowired
    private Environment environment;

    @Test
    @DisplayName("Injected connection factory metadata reports an H2 product name")
    void shouldReportH2DatabaseProductNameWhenAskingConnectionFactoryMetadata() {
        ConnectionFactoryMetadata metadata = connectionFactory.getMetadata();

        assertThat(metadata).isNotNull();
        assertThat(metadata.getName()).isNotBlank().contains("H2");
    }

    @Test
    @DisplayName("Resolved spring.r2dbc.url is the in-memory H2 URL with DB_CLOSE_DELAY=-1")
    void shouldResolveInMemoryH2UrlWithDbCloseDelayWhenReadingR2dbcUrlProperty() {
        String url = environment.getRequiredProperty(R2DBC_URL_PROPERTY);

        assertThat(url).isEqualTo(EXPECTED_H2_URL);
        assertThat(url).contains("DB_CLOSE_DELAY=-1");
    }

    @Test
    @DisplayName("Resolved spring.r2dbc.url disables H2 close-on-exit behavior")
    void shouldResolveInMemoryH2UrlWithDbCloseOnExitFalseWhenReadingR2dbcUrlProperty() {
        String url = environment.getRequiredProperty(R2DBC_URL_PROPERTY);

        assertThat(url).contains("DB_CLOSE_ON_EXIT=FALSE");
    }

    @Test
    @DisplayName("Connection factory opens a live connection to the in-memory H2 database")
    void shouldOpenConnectionToH2InMemoryDatabaseWhenCreatingConnectionFromFactory() {
        StepVerifier.create(Mono.from(connectionFactory.create())
                        .flatMapMany(connection -> Flux.from(
                                        connection.createStatement("SELECT 1").execute())
                                .flatMap(result -> Flux.from(result.map(
                                                row -> row.get(0, Integer.class))))
                                .doFinally(signal -> Mono.from(connection.close()).subscribe())))
                .expectNext(1)
                .verifyComplete();
    }
}