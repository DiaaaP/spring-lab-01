package kz.iitu.springlab.performance;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
record ExpiredTokens(JdbcTemplate jdbc) {
    private static final Logger log = LoggerFactory.getLogger(ExpiredTokens.class);

    @Scheduled(fixedDelay = 60_000)
    void purge() {
        int removed = jdbc.update("DELETE FROM issued_token WHERE expires_at <= CURRENT_TIMESTAMP");
        log.info("Expired token purge: removed={} thread={}", removed, Thread.currentThread().getName());
    }
}
