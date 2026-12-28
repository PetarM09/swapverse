package rs.swapverse.core.probe;

import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ProbeController {
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final ProbeService probes;

    ProbeController(ProbeService probes) {
        this.probes = probes;
    }

    /** 200 if every service answered, 503 with the ones that did if not. */
    @PostMapping("/internal/probe")
    ResponseEntity<ProbeResult> probe() throws InterruptedException {
        ProbeResult result = probes.run(TIMEOUT);
        return ResponseEntity.status(result.complete() ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(result);
    }
}
