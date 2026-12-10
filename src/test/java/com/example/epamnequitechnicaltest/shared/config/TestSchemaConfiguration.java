package com.example.epamnequitechnicaltest.shared.config;

import io.r2dbc.spi.ConnectionFactory;
import org.springframework.boot.sql.autoconfigure.init.SqlInitializationProperties;
import org.springframework.boot.sql.init.DatabaseInitializationMode;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.r2dbc.autoconfigure.ApplicationR2dbcScriptDatabaseInitializer;

import java.util.List;

/**
 * Test-only wiring that runs {@code schema-h2.sql} against the in-memory H2
 * datasource before any test uses the connection factory.
 *
 * <p>Spring Boot 4 no longer ships the former {@code ConnectionFactoryInitializer}
 * (which wrapped a blocking {@code ResourceDatabasePopulator}). The non-deprecated
 * reactive equivalent available in this version is
 * {@link ApplicationR2dbcScriptDatabaseInitializer} (from spring-boot-r2dbc 4.2.0),
 * which executes the script through a reactive connection.
 */
@Configuration(proxyBeanMethods = false)
class TestSchemaConfiguration {

    @Bean
    ApplicationR2dbcScriptDatabaseInitializer testSchemaInitializer(ConnectionFactory connectionFactory) {
        SqlInitializationProperties properties = new SqlInitializationProperties();
        properties.setSchemaLocations(List.of("classpath:schema-h2.sql"));
        properties.setMode(DatabaseInitializationMode.ALWAYS);
        return new ApplicationR2dbcScriptDatabaseInitializer(connectionFactory, properties);
    }
}