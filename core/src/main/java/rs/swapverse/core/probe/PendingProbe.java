package rs.swapverse.core.probe;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import rs.swapverse.core.probe.web.ProbeResponse;

/** One probe that waits for the answers of the given services. */
final class PendingProbe {
    private final Set<String> services;
    private final long startedAt = System.nanoTime();
    private final Map<String, Long> answers = new ConcurrentHashMap<>();
    private final CountDownLatch missing;

    PendingProbe(Set<String> services) {
        this.services = services;
        this.missing = new CountDownLatch(services.size());
    }

    void answered(String service) {
        long millis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
        if (services.contains(service) && answers.putIfAbsent(service, millis) == null) {
            missing.countDown();
        }
    }

    ProbeResponse await(Duration timeout) throws InterruptedException {
        boolean complete = missing.await(timeout.toMillis(), TimeUnit.MILLISECONDS);
        return new ProbeResponse(complete, new TreeMap<>(answers));
    }
}
