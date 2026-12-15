package br.com.maispapel.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Teste de contexto com Postgres real via Testcontainers.
 * O Flyway aplica as migrations no container e o Hibernate valida o schema.
 */
@SpringBootTest(properties = {"app.seed-demo-data=false", "app.rate-limit.enabled=false"})
@Testcontainers
class MaisPapelApplicationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Test
    void contextLoads() {
    }
}
