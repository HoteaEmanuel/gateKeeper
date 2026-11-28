package in.hotea.gatekeeper.management.controller;

import in.hotea.gatekeeper.management.dto.requestDTO.TenantAdminRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.TenantAdminStatusRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.TenantAdminUpdateRequest;
import in.hotea.gatekeeper.management.dto.responseDTO.TenantAdminResponse;
import in.hotea.gatekeeper.management.service.TenantAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Each organisation has at most one tenant admin, so this is a singular sub-resource of the organisation. */
@RestController
@RequestMapping("/api/platform/organisations/{organisationId}/tenant-admin")
@RequiredArgsConstructor
public class TenantAdminController {

    private final TenantAdminService tenantAdminService;

    @GetMapping
    public ResponseEntity<TenantAdminResponse> get(@PathVariable Long organisationId) {
        return ResponseEntity.ok(tenantAdminService.find(organisationId));
    }

    @PostMapping
    public ResponseEntity<TenantAdminResponse> create(
            @PathVariable Long organisationId, @Valid @RequestBody TenantAdminRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tenantAdminService.create(organisationId, request));
    }

    @PutMapping
    public ResponseEntity<TenantAdminResponse> update(
            @PathVariable Long organisationId, @Valid @RequestBody TenantAdminUpdateRequest request) {
        return ResponseEntity.ok(tenantAdminService.update(organisationId, request));
    }

    @PatchMapping("/status")
    public ResponseEntity<TenantAdminResponse> updateStatus(
            @PathVariable Long organisationId, @Valid @RequestBody TenantAdminStatusRequest request) {
        return ResponseEntity.ok(tenantAdminService.updateStatus(organisationId, request));
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(@PathVariable Long organisationId) {
        tenantAdminService.delete(organisationId);
        return ResponseEntity.noContent().build();
    }
}
