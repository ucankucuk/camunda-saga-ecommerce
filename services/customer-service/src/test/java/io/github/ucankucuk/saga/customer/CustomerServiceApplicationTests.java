package io.github.ucankucuk.saga.customer;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CustomerServiceApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoadsAndFlywayAppliesBaseline() {
        String owner = jdbcTemplate.queryForObject(
                "SELECT value FROM service_metadata WHERE key = 'owner'", String.class);

        assertThat(owner).isEqualTo("customer-service");
    }
}
