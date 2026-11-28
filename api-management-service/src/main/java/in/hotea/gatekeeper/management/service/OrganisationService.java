package in.hotea.gatekeeper.management.service;

import in.hotea.gatekeeper.management.dto.requestDTO.OrganisationRequest;
import in.hotea.gatekeeper.management.dto.responseDTO.OrganisationResponse;
import in.hotea.gatekeeper.management.dto.requestDTO.OrganisationStatusRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.TenantOrganisationUpdateRequest;
import in.hotea.gatekeeper.management.entity.AuditAction;
import in.hotea.gatekeeper.management.entity.AuditResourceType;
import in.hotea.gatekeeper.management.entity.AuditResult;
import in.hotea.gatekeeper.management.entity.Organisation;
import in.hotea.gatekeeper.management.entity.OrganisationStatus;
import in.hotea.gatekeeper.management.event.GatewayConfigurationEventService;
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
    private final AuditService auditService;
    private final GatewayConfigurationEventService eventService;


    @Transactional
    public OrganisationResponse create(OrganisationRequest request) {
        long startedAt = System.nanoTime();
        try {
            checkUnique(request.getName(), request.getSlug(), null);
            Organisation organisation = new Organisation();
            organisation.setName(request.getName());
            organisation.setSlug(request.getSlug());
            organisation.setStatus(OrganisationStatus.PENDING);
            organisation.setCreatedAt(LocalDateTime.now());
            organisation.setUpdatedAt(LocalDateTime.now());

            Organisation saved = organisationRepository.save(organisation);
            auditService.record(saved, AuditAction.CREATE, AuditResourceType.ORGANISATION, String.valueOf(saved.getId()),
                    startedAt, AuditResult.SUCCESS, "name=" + saved.getName() + ", slug=" + saved.getSlug());

            return OrganisationResponse.from(saved);
        } catch (RuntimeException e) {
            auditService.recordFailure(null, AuditAction.CREATE, AuditResourceType.ORGANISATION, null,
                    startedAt, e);
            throw e;
        }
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
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        try {
            organisation = getActiveOrganisation(id);

            checkUnique(request.getName(), request.getSlug(), id);
            organisation.setName(request.getName());
            organisation.setSlug(request.getSlug());
            organisation.setUpdatedAt(LocalDateTime.now());

            auditService.record(organisation, AuditAction.UPDATE, AuditResourceType.ORGANISATION, String.valueOf(id),
                    startedAt, AuditResult.SUCCESS, "name=" + organisation.getName() + ", slug=" + organisation.getSlug());

            return OrganisationResponse.from(organisation);
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, AuditAction.UPDATE, AuditResourceType.ORGANISATION, String.valueOf(id),
                    startedAt, e);
            throw e;
        }
    }


    @Transactional
    public OrganisationResponse updateStatus(Long id, OrganisationStatusRequest request) {
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        try {
            if (request.getStatus() == OrganisationStatus.DELETED)
                throw new ApiException(HttpStatus.CONFLICT, "Use DELETE for deleting an organisation");
            organisation = getActiveOrganisation(id);

            OrganisationStatus previousStatus = organisation.getStatus();
            organisation.setStatus(request.getStatus());
            organisation.setUpdatedAt(LocalDateTime.now());

            auditService.record(organisation, actionForStatusChange(previousStatus, request.getStatus()),
                    AuditResourceType.ORGANISATION, String.valueOf(id), startedAt, AuditResult.SUCCESS,
                    "status: " + previousStatus + " -> " + request.getStatus());


            if (previousStatus != request.getStatus()) {
                eventService.publish("ORGANISATION_STATUS_CHANGED", id, null, null);
            }

            return OrganisationResponse.from(organisation);
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, AuditAction.UPDATE, AuditResourceType.ORGANISATION, String.valueOf(id),
                    startedAt, e);
            throw e;
        }
    }

    private static AuditAction actionForStatusChange(OrganisationStatus from, OrganisationStatus to) {
        if (to == OrganisationStatus.ACTIVE) {
            return from == OrganisationStatus.PENDING ? AuditAction.APPROVE : AuditAction.ACTIVATE;
        }
        if (to == OrganisationStatus.SUSPENDED) {
            return AuditAction.SUSPEND;
        }
        return AuditAction.UPDATE;
    }

    /**
     * Soft delete: the row is kept and hidden from reads.
     */
    @Transactional
    public void delete(Long id) {
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        try {
            organisation = getActiveOrganisation(id);

            organisation.setStatus(OrganisationStatus.DELETED);
            organisation.setDeletedAt(LocalDateTime.now());
            organisation.setUpdatedAt(LocalDateTime.now());

            auditService.record(organisation, AuditAction.DELETE, AuditResourceType.ORGANISATION, String.valueOf(id),
                    startedAt, AuditResult.SUCCESS, "slug=" + organisation.getSlug());

            eventService.publish("ORGANISATION_DELETED", id, null, null);
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, AuditAction.DELETE, AuditResourceType.ORGANISATION, String.valueOf(id),
                    startedAt, e);
            throw e;
        }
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
        return OrganisationResponse.from(this.organisationRepository.findById(this.tenantService.getOwnOrganisationId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Could not get your organisation")));
    }

    /**
     * Tenant self-service rename: only the name changes, and only while the organisation is ACTIVE.
     */
    @Transactional
    public OrganisationResponse updateName(TenantOrganisationUpdateRequest request) {
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        String resourceId = null;
        try {
            organisation = this.organisationRepository.findById(this.tenantService.getOwnOrganisationId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Could not get your organisation"));


            resourceId = String.valueOf(organisation.getId());
            checkUnique(request.getName(), organisation.getSlug(), organisation.getId());
            String previousName = organisation.getName();
            organisation.setName(request.getName());
            organisation.setUpdatedAt(LocalDateTime.now());

            auditService.record(organisation, AuditAction.UPDATE, AuditResourceType.ORGANISATION, resourceId,
                    startedAt, AuditResult.SUCCESS, "name: " + previousName + " -> " + organisation.getName());

            return OrganisationResponse.from(organisation);
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, AuditAction.UPDATE, AuditResourceType.ORGANISATION, resourceId,
                    startedAt, e);
            throw e;
        }
    }
}
