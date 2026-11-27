package in.hotea.gatekeeper.analytics.controller;


import in.hotea.gatekeeper.analytics.dto.responseDto.HealthResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/health")
public class HealthController {

    private final String serverName;
    private final String serverDescription;

    public HealthController(
            @Value("${info.app.name}") String serverName,
            @Value("${info.app.description}") String serverDescription
    ) {
        this.serverName = serverName;
        this.serverDescription = serverDescription;
    }

    @GetMapping
    public ResponseEntity<HealthResponse> getHealthCheck(

    ) {
        return ResponseEntity.ok(new HealthResponse(serverName, serverDescription, "UP"));
    }
}
