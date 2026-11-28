package in.hotea.gatekeeper.management.controller;

import in.hotea.gatekeeper.management.dto.responseDTO.RouteResponse;
import in.hotea.gatekeeper.management.service.RouteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/gateway/routes")
@RequiredArgsConstructor
public class GatewayConfigController {

    private final RouteService routeService;

    @GetMapping
    public ResponseEntity<List<RouteResponse>> getActiveRoutes() {
        return ResponseEntity.ok(this.routeService.findAllActiveForGateway());
    }
}
