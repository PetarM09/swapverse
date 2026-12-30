package rs.swapverse.core.probe;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import rs.swapverse.core.probe.web.ProbeResponse;
import rs.swapverse.messages.ProbeAnswered;
import rs.swapverse.messages.ProbeRequested;
import rs.swapverse.messages.Topology;

/** Sends a message to the other services and waits for their answers, to check the whole way there and back. */
@Service
@RequiredArgsConstructor
public class ProbeService {
    private static final Set<String> SERVICES = Set.of("matching", "notification");

    private final RabbitTemplate rabbit;
    private final Map<UUID, PendingProbe> pending = new ConcurrentHashMap<>();

    public ProbeResponse run(Duration timeout) throws InterruptedException {
        UUID id = UUID.randomUUID();
        PendingProbe probe = new PendingProbe(SERVICES);
        pending.put(id, probe);
        try {
            rabbit.convertAndSend(Topology.EXCHANGE, Topology.PROBE_REQUESTED, new ProbeRequested(id));
            return probe.await(timeout);
        } finally {
            pending.remove(id);
        }
    }

    @RabbitListener(queues = "#{probeAnswers.name}")
    void answered(ProbeAnswered answer) {
        PendingProbe probe = pending.get(answer.probeId());
        if (probe != null) {
            probe.answered(answer.service());
        }
    }
}
