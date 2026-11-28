package in.hotea.gatekeeper.management.service;

import in.hotea.gatekeeper.management.dto.requestDTO.OrganisationRequest;
import in.hotea.gatekeeper.management.dto.responseDTO.OrganisationResponse;
import in.hotea.gatekeeper.management.dto.requestDTO.OrganisationStatusRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.TenantOrganisationUpdateRequest;
import in.hotea.gatekeeper.management.entity.Organisation;
import in.hotea.gatekeeper.management.entity.OrganisationStatus;
import in.hotea.gatekeeper.management.repository.OrganisationRepository;
import in.hotea.gatekeeper.management.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrganisationService {

    private final OrganisationRepository organisationRepository;
    private final TenantContext tenantService;


    @Transactional
    public OrganisationResponse create(OrganisationRequest request) {
        checkUnique(request.getName(), request.getSlug(), null);
        Organisation organisation = new Organisation();
        organisation.setName(request.getName());
        organisation.setSlug(request.getSlug());
        organisation.setStatus(OrganisationStatus.PENDING);
        organisation.setCreatedAt(LocalDateTime.now());
        organisation.setUpdatedAt(LocalDateTime.now());

        return OrganisationResponse.from(organisationRepository.save(organisation));
    }

    @Transactional(readOnly = true)
    public List<OrganisationResponse> getAll() {
        return organisationRepository.findAllByDeletedAtIsNullAndStatusNot(OrganisationStatus.DELETED).stream()
                .map(OrganisationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OrganisationResponse findById(Long id) {
        return OrganisationResponse.from(getActiveOrganisation(id));
    }

    @Transactional
    public OrganisationResponse update(Long id, OrganisationRequest request) {
        Organisation organisation = getActiveOrganisation(id);

        checkUnique(request.getName(), request.getSlug(), id);
        organisation.setName(request.getName());
        organisation.setSlug(request.getSlug());
        organisation.setUpdatedAt(LocalDateTime.now());

        return OrganisationResponse.from(organisation);
    }


    @Transactional
    public OrganisationResponse updateStatus(Long id, OrganisationStatusRequest request) {
        if (request.getStatus() == OrganisationStatus.DELETED)
            throw new ApiException(HttpStatus.CONFLICT, "Use DELETE for deleting an organisation");
        Organisation organisation = getActiveOrganisation(id);

        organisation.setStatus(request.getStatus());
        organisation.setUpdatedAt(LocalDateTime.now());

        return OrganisationResponse.from(organisation);
    }

    /**
     * Soft delete: the row is kept and hidden from reads.
     */
    @Transactional
    public void delete(Long id) {
        Organisation organisation = getActiveOrganisation(id);

        organisation.setStatus(OrganisationStatus.DELETED);
        organisation.setDeletedAt(LocalDateTime.now());
        organisation.setUpdatedAt(LocalDateTime.now());
    }

    private Organisation getActiveOrganisation(Long id) {
        return organisationRepository.findByIdAndDeletedAtIsNullAndStatusNot(id, OrganisationStatus.DELETED)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organisation not found"));
    }


    private void checkUnique(String name, String slug, Long currentId) {
        boolean nameTaken = currentId == null
                ? organisationRepository.existsByNameIgnoreCase(name)
                : organisationRepository.existsByNameIgnoreCaseAndIdNot(name, currentId);
        if (nameTaken) {
            throw new ApiException(HttpStatus.CONFLICT, "An organisation with this name already exists");
        }

        boolean slugTaken = currentId == null
                ? organisationRepository.existsBySlugIgnoreCase(slug)
                : organisationRepository.existsBySlugIgnoreCaseAndIdNot(slug, currentId);
        if (slugTaken) {
            throw new ApiException(HttpStatus.CONFLICT, "An organisation with this slug already exists");
        }
    }

    // Tenant admin  allowed CRUD
    @Transactional(readOnly = true)
    public OrganisationResponse getOwnOrganisation() {
        return OrganisationResponse.from(this.organisationRepository.findById(this.tenantService.getOwnOrganisation())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Could not get your organisation")));
    }

    /**
     * Tenant self-service rename: only the name changes, and only while the organisation is ACTIVE.
     */
    @Transactional
    public OrganisationResponse updateName(TenantOrganisationUpdateRequest request) {
        Organisation organisation = this.organisationRepository.findById(this.tenantService.getOwnOrganisation())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Could not get your organisation"));


        checkUnique(request.getName(), organisation.getSlug(), organisation.getId());
        organisation.setName(request.getName());
        organisation.setUpdatedAt(LocalDateTime.now());

        return OrganisationResponse.from(organisation);
    }
}
