package in.hotea.gatekeeper.management.dto.responseDTO;

import in.hotea.gatekeeper.management.entity.RouteChangeType;
import in.hotea.gatekeeper.management.entity.RouteConfigurationVersion;
import lombok.AllArgsConstructor;
import lombok.Getter;
import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class RouteVersionResponse {
    private Long id;
    private Long routeId;
    private Long versionNumber;
    private RouteChangeType changeType;
    private LocalDateTime createdAt;
    /** The route as it was at this version, as structured JSON (stored as a string). */
    private JsonNode configuration;

    /** The snapshot is parsed by the caller, because that needs an ObjectMapper. */
    public static RouteVersionResponse from(RouteConfigurationVersion version, JsonNode configuration) {
        return new RouteVersionResponse(version.getId(), version.getRouteId(), version.getVersionNumber(),
                version.getChangeType(), version.getCreatedAt(), configuration);
    }
}
