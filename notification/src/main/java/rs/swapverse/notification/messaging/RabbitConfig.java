package rs.swapverse.notification.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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

    @Bean
    MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
