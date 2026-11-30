# Lab 13 — Asynchrony, scheduling and caching

Dias Mukhametsabyr · IT1-2403IS · RWPSF 3305 · Variant 2 (register position 1 modulo 12, plus 1).

## Load test

Pre-run prediction: 20 platform threads / 0.250 s = 80 requests/s. With 200 clients and no thread-pool bottleneck the delay-only ceiling is 800 requests/s. Windows, Temurin 21.0.13.1, 12 logical processors visible to the JVM, Boot 4.1.1, loopback HTTP, oha 1.17.0. Each endpoint received 500 warm-up requests at concurrency 50, then 2,000 measured requests at concurrency 200. Warm-up results are excluded.

| Configuration | Concurrency | req/s | p50 (ms) | p99 (ms) | Errors |
|---|---:|---:|---:|---:|---:|
| MVC, 20 platform threads | 200 | 77.50 | 3063.503 | 3899.875 | 0 |
| MVC, virtual threads | 200 | 697.18 | 261.164 | 763.516 | 0 |
| WebFlux, Mono.delay | 200 | 753.26 | 259.624 | 275.120 | 0 |
| WebFlux, sleep on event loop | 200 | 46.57 | 4098.942 | 20859.188 | 0 |
| WebFlux, sleep on boundedElastic | 200 | 339.84 | 267.247 | 1781.061 | 0 |

At concurrency 200, Tomcat reached 77.50 requests/s, about 97% of the predicted 80, with the remaining time spent on work around the sleep and on scheduling. Virtual threads released their carriers during sleep, raising throughput to 697.18 requests/s at concurrency 200 against the 800 requests/s delay-only ceiling. Mono.delay scheduled a timer and freed the Netty loop, reaching 753.26 requests/s at the same concurrency. A thread dump showed 12 reactor-http-nio threads, so holding each for 250 ms predicts 48 requests/s, close to the measured 46.57 at concurrency 200. Moving sleep to boundedElastic restored 339.84 requests/s at concurrency 200, but its bounded worker pool (default cap of 10 × 12) and uneven queuing left the p99 at 1.78 seconds.

## Cache, async and scheduling

The HTTP controller reads a serializable Book DTO through BookService.byId. Redis caches successful lookups for ten minutes. Save evicts the returned ID, and delete evicts the requested ID. The SQL trace for cold read, repeat read and read after PUT contained 1, 0 and 1 catalogue SELECT respectively. Redis reported books::4 with TTL 600; EXISTS returned 0 after both PUT and DELETE.

A recommendation refresh takes a book ID, queries other books by the same author and stores their IDs in Redis. curl returned HTTP 202 in 2.035680 s for sync, 0.005834 s for async and 2.030033 s for self. The async worker ran on async-1, while self-invocation bypassed the Spring proxy and ran on the caller. The executor has 4 core threads, 8 maximum and a queue of 50.

The login endpoint records the JWT ID and expiry; the scheduled job removes expired metadata using the database clock. JWT expiry validation remains independent. Two consecutive runs started at 18:58:28.834 and 18:59:28.848 on sched-1. Neither found expired tokens. ExpiredTokensTest separately checks that an expired row is removed and an active row survives.

## Reproduce

Use Java 21 and Maven Wrapper from the root. Start a local Redis server on 6379 (for example, redis:7-alpine bound to 127.0.0.1). The recorded run used Redis 5.0.14.1 for Windows on loopback port 16379 with --spring.data.redis.port=16379. The catalogue uses its default temporary H2 database for these runs. Docker is required for the inherited PostgreSQL integration test.

```sh
./mvnw clean verify
./mvnw -f reactive-demo/pom.xml package
java -jar reactive-demo/target/reactive-demo-1.0.jar
# In another terminal, launch the catalogue. Restart with the last option for the VT run.
java -jar target/spring-lab-01-0.0.1-SNAPSHOT.jar --spring.profiles.active=perf
# --spring.threads.virtual.enabled=true
```

Set URL to each endpoint in turn: http://127.0.0.1:8080/api/slow (platform, then virtual), http://127.0.0.1:8081/slow, /blocking and /fixed on 8081. Capture one response to verify the thread, then warm up and measure one configuration at a time:

```sh
curl "$URL"
oha -n 500 -c 50 "$URL"
oha -n 2000 -c 200 --output-format json "$URL"
```

For cache and async checks, POST the seeded lab admin credentials as JSON to /auth/login, then send the access_token as a Bearer token on /api/books requests. Create a book, read its returned ID twice, PUT an updated title and read again. Compare SQL in the running catalogue log and inspect the key with redis-cli KEYS 'books*', TTL books::<id> and EXISTS books::<id>. POST /api/books/{id}/recommendations?mode=sync, async or self and use curl -w '%{http_code} %{time_total}' for timing. Refreshing a book by Joshua Bloch returned recommendation ID 1. Inspect the scheduler log twice at least 60 seconds apart. The temporary public MVC endpoint is enabled only in the loopback perf profile.

## Defence notes

- Multiple Caffeine instances can serve different values until eviction or expiry. This variant shares Redis between instances.
- Pass a book ID across the async boundary so the worker loads current state without relying on a request-scoped persistence context.
- With 55 simultaneous two-second tasks and no completions, four workers start, 50 tasks queue and the 55th starts a fifth worker. With eight active and 50 queued, further submissions can be rejected.
- Virtual threads still share CPU, memory and downstream resources. For database work, available JDBC connections and query latency can dominate.
- Keep MVC for this catalogue. Reactive I/O helps with many simultaneous waits, but JPA uses blocking JDBC and a second programming model would complicate transaction handling. Use Redis for repeated reads and virtual threads for independent blocking waits.

