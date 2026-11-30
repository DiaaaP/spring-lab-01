package kz.iitu.springlab.performance;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Timestamp;
import java.time.Instant;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class ExpiredTokensTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired ExpiredTokens tokens;

    @Test void removesExpiredTokensAndKeepsActiveOnes() {
        var now = Instant.now();
        jdbc.update("INSERT INTO issued_token VALUES (?,?)", "expired-test", Timestamp.from(now.minusSeconds(60)));
        jdbc.update("INSERT INTO issued_token VALUES (?,?)", "active-test", Timestamp.from(now.plusSeconds(600)));
        tokens.purge();
        assertThat(jdbc.queryForList("SELECT token_id FROM issued_token WHERE token_id IN ('expired-test','active-test')", String.class))
                .containsExactly("active-test");
    }
}
