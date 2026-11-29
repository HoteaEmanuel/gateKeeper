package in.hotea.gatekeeper.management.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;


@Slf4j
@Component
public class GatewayConfigurationKafkaPublisher {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;


    public GatewayConfigurationKafkaPublisher(
            KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
            @Value("${gateway.kafka.configuration-topic}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(GatewayConfigurationChangeEvent event) {
        String key = event.getOrganisationId() + ":" + (event.getRouteId() == null ? "organization" : event.getRouteId());

        try {

            kafkaTemplate.send(topic, key, objectMapper.writeValueAsString(event)).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("Gateway configuration event {} ({}) was not delivered to topic {}",
                            event.getEventId(), key, topic, error);
                }
            });
        } catch (Exception exception) {

            log.error("Could not publish gateway configuration event {} ({})", event.getEventId(), key, exception);
        }
    }
}
