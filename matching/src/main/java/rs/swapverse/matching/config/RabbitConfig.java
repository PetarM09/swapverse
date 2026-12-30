package rs.swapverse.matching.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import rs.swapverse.matching.market.MarketListener;
import rs.swapverse.matching.probe.ProbeListener;
import rs.swapverse.messages.Topology;

@Configuration
class RabbitConfig {
    @Bean
    TopicExchange exchange() {
        return new TopicExchange(Topology.EXCHANGE);
    }

    @Bean
    Queue probes() {
        return new Queue(ProbeListener.QUEUE);
    }

    @Bean
    Binding probesBinding(Queue probes, TopicExchange exchange) {
        return BindingBuilder.bind(probes).to(exchange).with(Topology.PROBE_REQUESTED);
    }

    /** Keeps the changes while this service is down or loads the market. */
    @Bean
    Queue marketChanges() {
        return new Queue(MarketListener.QUEUE);
    }

    @Bean
    Binding marketChangesBinding(Queue marketChanges, TopicExchange exchange) {
        return BindingBuilder.bind(marketChanges).to(exchange).with(Topology.LISTING_CHANGED);
    }

    @Bean
    MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
