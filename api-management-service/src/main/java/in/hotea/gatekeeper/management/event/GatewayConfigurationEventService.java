package in.hotea.gatekeeper.management.event;


import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GatewayConfigurationEventService {
    private final ApplicationEventPublisher eventPublisher;


    public void publish(String changeType, Long organisationId, String routeId, Long configurationVersion) {
        eventPublisher.publishEvent(
                new GatewayConfigurationChangeEvent(UUID.randomUUID().toString(), organisationId,
                        "GATEWAY_CONFIGURATION_CHANGE_EVENT",
                        changeType,
                        routeId,
                        configurationVersion,
                        LocalDateTime.now()));
    }
}
