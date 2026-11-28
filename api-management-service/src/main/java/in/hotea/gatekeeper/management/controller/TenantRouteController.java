package in.hotea.gatekeeper.management.controller;

import in.hotea.gatekeeper.management.dto.requestDTO.RoutePatchRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.RouteRequest;
import in.hotea.gatekeeper.management.dto.responseDTO.AuditRecordResponse;
import in.hotea.gatekeeper.management.dto.responseDTO.RouteResponse;
import in.hotea.gatekeeper.management.service.RouteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tenant/routes")
@RequiredArgsConstructor
public class TenantRouteController {

    private final RouteService routeService;

    @GetMapping
    public ResponseEntity<List<RouteResponse>> getAll() {
        return ResponseEntity.ok(routeService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RouteResponse> getOne(@PathVariable Long id) {
        return ResponseEntity.ok(routeService.findById(id));
    }

    @PostMapping
    public ResponseEntity<RouteResponse> create(@Valid @RequestBody RouteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(routeService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RouteResponse> update(@PathVariable Long id, @Valid @RequestBody RouteRequest request) {
        return ResponseEntity.ok(routeService.update(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<RouteResponse> patch(@PathVariable Long id, @Valid @RequestBody RoutePatchRequest request) {
        return ResponseEntity.ok(routeService.patch(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        routeService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Restores the route to the configuration of an earlier version, saved as a new version. */
    @PostMapping("/{id}/rollback/{versionNumber}")
    public ResponseEntity<RouteResponse> rollback(@PathVariable Long id, @PathVariable Long versionNumber) {
        return ResponseEntity.ok(routeService.rollback(id, versionNumber));
    }

    @GetMapping("/audit-record")
    public ResponseEntity<List<AuditRecordResponse>> getAuditRecords(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(this.routeService.getAuditRecords(page, size));
    }
}
