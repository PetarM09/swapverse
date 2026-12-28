package rs.swapverse.core.messaging;

import org.springframework.amqp.core.AnonymousQueue;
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

    /** Every core instance gets the answers itself, because the one that asked is waiting for them. */
    @Bean
    Queue probeAnswers() {
        return new AnonymousQueue();
    }

    @Bean
    Binding probeAnswersBinding(Queue probeAnswers, TopicExchange exchange) {
        return BindingBuilder.bind(probeAnswers).to(exchange).with(Topology.PROBE_ANSWERED);
    }

    @Bean
    MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
