package kz.iitu.reactive;

import java.time.Duration;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@SpringBootApplication
@RestController
public class ReactiveDemo {
    public static void main(String[] args) {
        SpringApplication.run(ReactiveDemo.class, args);
    }

    private Map<String, Object> result() {
        return Map.of("ok", true, "thread", Thread.currentThread().getName());
    }

    @GetMapping("/slow")
    Mono<Map<String, Object>> slow() {
        return Mono.delay(Duration.ofMillis(250)).map(tick -> result());
    }

    @GetMapping("/blocking")
    Mono<Map<String, Object>> blocking() throws InterruptedException {
        Thread.sleep(250);
        return Mono.just(result());
    }

    @GetMapping("/fixed")
    Mono<Map<String, Object>> fixed() {
        return Mono.fromCallable(() -> {
            Thread.sleep(250);
            return result();
        }).subscribeOn(Schedulers.boundedElastic());
    }
}
