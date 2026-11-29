package in.hotea.gatekeeper.management.event;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;


@Getter
@AllArgsConstructor
public class GatewayConfigurationChangeEvent {
    private String eventId;
    private Long organisationId;
    private String eventType;
    private String changeType;
    private Long routeId;
    private String routeType;
    private Long configurationVersion;
    private LocalDateTime occurredAt;


}
