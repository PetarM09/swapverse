package rs.swapverse.messages;

/** The RabbitMQ names all services agree on. Every service declares its own queues. */
public final class Topology {
    /** Topic exchange for all messages; the routing key says what happened. */
    public static final String EXCHANGE = "swapverse";

    public static final String PROBE_REQUESTED = "probe.requested";
    public static final String PROBE_ANSWERED = "probe.answered";

    private Topology() {}
}
