package lt.concertsafe;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

/**
 * Common setup for all integration tests: the full Spring application, a real PostgreSQL in Docker
 * (Testcontainers) and clean demo data before every test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Sql("/reset-data.sql")
public abstract class IntegrationTest {
}
