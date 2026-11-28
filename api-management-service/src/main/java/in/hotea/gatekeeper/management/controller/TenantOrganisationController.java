package in.hotea.gatekeeper.management.controller;

import in.hotea.gatekeeper.management.dto.requestDTO.TenantOrganisationUpdateRequest;
import in.hotea.gatekeeper.management.dto.responseDTO.OrganisationResponse;
import in.hotea.gatekeeper.management.exception.ApiException;
import in.hotea.gatekeeper.management.service.OrganisationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tenant/organisation")
public class TenantOrganisationController {
    private final OrganisationService organisationService;


    @GetMapping
    public ResponseEntity<OrganisationResponse> getOrganisation() {
        return ResponseEntity.ok(this.organisationService.getOwnOrganisation());
    }

    @PutMapping
    public ResponseEntity<OrganisationResponse> updateName(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TenantOrganisationUpdateRequest request) {
        return ResponseEntity.ok(organisationService.updateName(request));
    }


}
