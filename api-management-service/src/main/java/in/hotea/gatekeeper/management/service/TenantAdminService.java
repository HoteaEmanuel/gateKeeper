package in.hotea.gatekeeper.management.service;

import in.hotea.gatekeeper.management.dto.requestDTO.TenantAdminRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.TenantAdminStatusRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.TenantAdminUpdateRequest;
import in.hotea.gatekeeper.management.dto.responseDTO.TenantAdminResponse;
import in.hotea.gatekeeper.management.entity.AuditAction;
import in.hotea.gatekeeper.management.entity.AuditResourceType;
import in.hotea.gatekeeper.management.entity.AuditResult;
import in.hotea.gatekeeper.management.entity.ManagementUser;
import in.hotea.gatekeeper.management.entity.Organisation;
import in.hotea.gatekeeper.management.entity.OrganisationStatus;
import in.hotea.gatekeeper.management.entity.Role;
import in.hotea.gatekeeper.management.exception.ApiException;
import in.hotea.gatekeeper.management.repository.ManagementUserRepository;
import in.hotea.gatekeeper.management.repository.OrganisationRepository;
import in.hotea.gatekeeper.management.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class TenantAdminService {

    private static final String TENANT_ADMIN = "TENANT_ADMIN";

    private final ManagementUserRepository managementUserRepository;
    private final OrganisationRepository organisationRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public TenantAdminResponse find(Long organisationId) {
        return TenantAdminResponse.from(getTenantAdmin(organisationId));
    }

    @Transactional
    public TenantAdminResponse create(Long organisationId, TenantAdminRequest request) {
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        String resourceId = null;
        try {
            organisation = getActiveOrganisation(organisationId);
            if (managementUserRepository.existsByOrganisationIdAndRoleName(organisationId, TENANT_ADMIN)) {
                throw new ApiException(HttpStatus.CONFLICT, "This organisation already has a tenant admin");
            }
            checkUsernameUnique(request.getUsername(), null);

            Role role = roleRepository.findByName(TENANT_ADMIN)
                    .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "TENANT_ADMIN role is missing"));

            ManagementUser user = new ManagementUser();
            user.setOrganisation(organisation);
            user.setRole(role);
            user.setUsername(request.getUsername());
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
            user.setEnabled(request.isEnabled());
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());

            ManagementUser saved = managementUserRepository.save(user);
            auditService.record(organisation, AuditAction.CREATE, AuditResourceType.TENANT_ADMIN,
                    String.valueOf(saved.getId()), startedAt, AuditResult.SUCCESS, "username=" + saved.getUsername());

            return TenantAdminResponse.from(saved);
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, AuditAction.CREATE, AuditResourceType.TENANT_ADMIN, resourceId,
                    startedAt, e);
            throw e;
        }
    }

    @Transactional
    public TenantAdminResponse update(Long organisationId, TenantAdminUpdateRequest request) {
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        String resourceId = null;
        try {
            ManagementUser user = getTenantAdmin(organisationId);
            organisation = user.getOrganisation();
            resourceId = String.valueOf(user.getId());
            checkUsernameUnique(request.getUsername(), user.getId());

            String previousUsername = user.getUsername();
            user.setUsername(request.getUsername());
            boolean passwordChanged = request.getPassword() != null;
            if (passwordChanged) {
                user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
            }
            user.setUpdatedAt(LocalDateTime.now());

            // Never put the password (or its hash) in the audit details, only the fact that it changed.
            auditService.record(organisation, AuditAction.UPDATE, AuditResourceType.TENANT_ADMIN, resourceId,
                    startedAt, AuditResult.SUCCESS, "username: " + previousUsername + " -> " + user.getUsername()
                            + ", passwordChanged=" + passwordChanged);

            return TenantAdminResponse.from(user);
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, AuditAction.UPDATE, AuditResourceType.TENANT_ADMIN, resourceId,
                    startedAt, e);
            throw e;
        }
    }

    @Transactional
    public TenantAdminResponse updateStatus(Long organisationId, TenantAdminStatusRequest request) {
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        String resourceId = null;
        AuditAction action = Boolean.TRUE.equals(request.getEnabled()) ? AuditAction.ACTIVATE : AuditAction.DEACTIVATE;
        try {
            ManagementUser user = getTenantAdmin(organisationId);
            organisation = user.getOrganisation();
            resourceId = String.valueOf(user.getId());

            user.setEnabled(request.getEnabled());
            user.setUpdatedAt(LocalDateTime.now());

            auditService.record(organisation, action, AuditResourceType.TENANT_ADMIN, resourceId, startedAt,
                    AuditResult.SUCCESS, "enabled=" + request.getEnabled());

            return TenantAdminResponse.from(user);
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, action, AuditResourceType.TENANT_ADMIN, resourceId,
                    startedAt, e);
            throw e;
        }
    }

    /**
     * Hard delete: management users have no soft-delete column.
     */
    @Transactional
    public void delete(Long organisationId) {
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        String resourceId = null;
        try {
            ManagementUser user = getTenantAdmin(organisationId);
            organisation = user.getOrganisation();
            resourceId = String.valueOf(user.getId());
            managementUserRepository.delete(user);

            auditService.record(organisation, AuditAction.DELETE, AuditResourceType.TENANT_ADMIN, resourceId,
                    startedAt, AuditResult.SUCCESS, "username=" + user.getUsername());
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, AuditAction.DELETE, AuditResourceType.TENANT_ADMIN, resourceId,
                    startedAt, e);
            throw e;
        }
    }

    private Organisation getActiveOrganisation(Long organisationId) {
        return organisationRepository
                .findByIdAndDeletedAtIsNullAndStatusNot(organisationId, OrganisationStatus.DELETED)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organisation not found"));
    }

    private ManagementUser getTenantAdmin(Long organisationId) {
        getActiveOrganisation(organisationId);
        return managementUserRepository.findByOrganisationIdAndRoleName(organisationId, TENANT_ADMIN)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Tenant admin not found"));
    }

    private void checkUsernameUnique(String username, Long currentId) {
        boolean taken = currentId == null
                ? managementUserRepository.existsByUsernameIgnoreCase(username)
                : managementUserRepository.existsByUsernameIgnoreCaseAndIdNot(username, currentId);
        if (taken) {
            throw new ApiException(HttpStatus.CONFLICT, "A user with this username already exists");
        }
    }
}
