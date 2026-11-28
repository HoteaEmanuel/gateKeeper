package in.hotea.gatekeeper.management.controller;


import in.hotea.gatekeeper.management.dto.requestDTO.OrganisationRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.OrganisationStatusRequest;
import in.hotea.gatekeeper.management.dto.responseDTO.OrganisationResponse;
import in.hotea.gatekeeper.management.service.OrganisationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/platform/organisations")
@RequiredArgsConstructor
public class PlatformOrganisationController {

    private final OrganisationService organisationService;


    // CRUD FOR MANAGING ORGANISATIONS

    @GetMapping
    public ResponseEntity<List<OrganisationResponse>> getAll() {
        return ResponseEntity.ok(this.organisationService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganisationResponse> getOne(@PathVariable Long id) {
        return ResponseEntity.ok(this.organisationService.findById(id));
    }

    @PostMapping
    public ResponseEntity<OrganisationResponse> create(@Valid @RequestBody OrganisationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED.value()).body(this.organisationService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<OrganisationResponse> update(
            @PathVariable Long id, @Valid @RequestBody OrganisationRequest request) {
        return ResponseEntity.ok(this.organisationService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<OrganisationResponse> updateStatus(
            @PathVariable Long id, @Valid @RequestBody OrganisationStatusRequest request) {
        return ResponseEntity.ok(this.organisationService.updateStatus(id, request));
    }


    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        this.organisationService.delete(id);
        return ResponseEntity.noContent().build();
    }


}
