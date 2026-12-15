package ru.igornikitin.studynotes.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Изолированная база данных для интеграционных тестов приложения. */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfig {

    /** Подключает Liquibase и Hibernate к одному временному экземпляру PostgreSQL. */
    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:16-alpine");
    }
}
