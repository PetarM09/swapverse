package rs.swapverse.notification.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import rs.swapverse.messages.ProbeAnswered;
import rs.swapverse.messages.ProbeRequested;
import rs.swapverse.messages.Topology;

/** Answers the check that all services are connected. */
@Component
class ProbeListener {
    static final String QUEUE = "notification.probes";

    private final RabbitTemplate rabbit;

    ProbeListener(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @RabbitListener(queues = QUEUE)
    void answer(ProbeRequested probe) {
        rabbit.convertAndSend(Topology.EXCHANGE, Topology.PROBE_ANSWERED, new ProbeAnswered(probe.probeId(), "notification"));
    }
}
