package rs.swapverse.core.probe;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.probe.web.ProbeResponse;

@RestController
@RequiredArgsConstructor
public class ProbeController {
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final ProbeService probes;

    /** 200 if every service answered, 503 with the ones that did if not. */
    @PostMapping("/internal/probe")
    public ResponseEntity<ProbeResponse> probe() throws InterruptedException {
        ProbeResponse result = probes.run(TIMEOUT);
        return ResponseEntity.status(result.complete() ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(result);
    }
}
