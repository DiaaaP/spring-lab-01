package kz.iitu.springlab.performance;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@Profile("perf")
class SlowController {
    @GetMapping("/api/slow")
    Map<String, Object> slow() throws InterruptedException {
        Thread.sleep(250);
        return Map.of("ok", true, "thread", Thread.currentThread().toString());
    }
}
