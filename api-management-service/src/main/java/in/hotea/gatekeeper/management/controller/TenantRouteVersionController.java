package in.hotea.gatekeeper.management.controller;

import in.hotea.gatekeeper.management.dto.responseDTO.RouteVersionResponse;
import in.hotea.gatekeeper.management.service.RouteVersionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tenant/route-versions")
@RequiredArgsConstructor
public class TenantRouteVersionController {

    private final RouteVersionService routeVersionService;

    @GetMapping("/{routeId}")
    public ResponseEntity<List<RouteVersionResponse>> getHistory(@PathVariable Long routeId) {
        return ResponseEntity.ok(routeVersionService.getHistory(routeId));
    }
}
