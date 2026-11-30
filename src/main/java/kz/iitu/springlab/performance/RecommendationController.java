package kz.iitu.springlab.performance;

import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/books/{id}/recommendations")
record RecommendationController(Recommendations recommendations) {
    enum Mode { sync, async, self }

    @PostMapping
    ResponseEntity<Void> refresh(@PathVariable long id, @RequestParam(defaultValue="async") Mode mode)
            throws InterruptedException {
        LoggerFactory.getLogger(getClass()).info("Refresh request mode={} thread={}", mode, Thread.currentThread().getName());
        switch (mode) {
            case sync -> recommendations.refresh(id);
            case async -> recommendations.refreshAsync(id);
            case self -> recommendations.selfInvocation(id);
        }
        return ResponseEntity.accepted().build();
    }
}
