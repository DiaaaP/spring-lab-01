package kz.iitu.springlab.performance;

import kz.iitu.springlab.catalog.BookRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.util.stream.Collectors;

@Service
public class Recommendations {
    private static final Logger log = LoggerFactory.getLogger(Recommendations.class);
    private final BookRepository books;
    private final StringRedisTemplate redis;

    public Recommendations(BookRepository books, StringRedisTemplate redis) {
        this.books = books;
        this.redis = redis;
    }

    @Async("recommendationExecutor")
    public void refreshAsync(long id) throws InterruptedException {
        refresh(id);
    }

    public void selfInvocation(long id) throws InterruptedException {
        refreshAsync(id);
    }

    public void refresh(long id) throws InterruptedException {
        log.info("Recommendation refresh book={} thread={}", id, Thread.currentThread().getName());
        Thread.sleep(2000);
        books.findById(id).ifPresent(book -> {
            String ids = books.findAll().stream()
                .filter(other -> other.id() != id && other.author().equals(book.author()))
                .map(other -> other.id().toString()).collect(Collectors.joining(","));
            redis.opsForValue().set("recommendations:" + id, ids, Duration.ofMinutes(10));
        });
    }
}
