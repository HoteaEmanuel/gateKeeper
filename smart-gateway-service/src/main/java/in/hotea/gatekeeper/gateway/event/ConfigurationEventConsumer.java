package in.hotea.gatekeeper.gateway.event;


import in.hotea.gatekeeper.gateway.service.GatewayConfigurationLoader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Listens for configuration change events published by the api-management-service and reloads the routes.
 * The event is only a signal: the gateway always re-reads the full set of active routes from the management API.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConfigurationEventConsumer {

    private final GatewayConfigurationLoader gatewayConfigurationLoader;

    @KafkaListener(topics = "${gateway.kafka.configuration-topic}", groupId = "${gateway.kafka.configuration-group}")
    public void configurationChanged(String event) {
        log.info("Gateway configuration change received: {}", event);
        gatewayConfigurationLoader.refresh();
    }
}
