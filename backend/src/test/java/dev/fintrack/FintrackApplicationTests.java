package dev.fintrack;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@AutoConfigureRestTestClient
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FintrackApplicationTests {

	@Autowired
	private RestTestClient restTestClient;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void applicationStartsAndExposesDatabaseAwareHealthWithoutDetails() {
		assertThat(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).isEqualTo(1);

		restTestClient.get()
				.uri("/actuator/health")
				.exchange()
				.expectStatus()
				.isOk()
				.expectBody(String.class)
				.value(body -> {
					assertThat(body).contains("\"status\":\"UP\"");
					assertThat(body).doesNotContain("\"components\"", "\"details\"");
				});
	}
}
