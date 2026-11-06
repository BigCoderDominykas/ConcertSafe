package lt.concertsafe;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ConcertSafeApplicationTests {

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void flywayCreatesSchemaAndSeedsBothTenants() {
		assertThat(count("SELECT count(*) FROM tenants")).isEqualTo(2);
		assertThat(count("SELECT count(*) FROM seats WHERE concert_id = 'concert-101' AND tenant_id = 'tenant-a'"))
				.isEqualTo(10);
		assertThat(count("SELECT count(*) FROM seats WHERE concert_id = 'concert-201' AND tenant_id = 'tenant-b'"))
				.isEqualTo(5);
		assertThat(count("SELECT count(*) FROM seats WHERE status <> 'AVAILABLE'")).isZero();
	}

	private Integer count(String sql) {
		return jdbc.queryForObject(sql, Integer.class);
	}

}
