package in.hotea.gatekeeper.management.service;

import in.hotea.gatekeeper.management.dto.responseDTO.OrganisationResponse;
import in.hotea.gatekeeper.management.entity.Organisation;
import in.hotea.gatekeeper.management.entity.OrganisationStatus;
import in.hotea.gatekeeper.management.exception.ApiException;
import in.hotea.gatekeeper.management.repository.OrganisationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TenantContext {

    private final OrganisationRepository organisationRepository;


    @Transactional
    public Long getOwnOrganisationId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken))
            throw new ApiException(HttpStatus.FORBIDDEN, "Tenant identity is missing");
        Long organisationId = ((JwtAuthenticationToken) authentication).getToken().getClaim("organizationId");

        if (organisationId == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Token is not bound to an organisation");
        }


        Organisation organisation = this.organisationRepository.findById(organisationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organisation does not exist"));

        if (organisation.getStatus() != OrganisationStatus.ACTIVE || organisation.getDeletedAt()!=null)
            throw new ApiException(HttpStatus.FORBIDDEN, "The organisation is not active");

        return organisationId;

    }

}
