package in.hotea.gatekeeper.management.service;

import in.hotea.gatekeeper.management.dto.requestDTO.TenantAdminRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.TenantAdminStatusRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.TenantAdminUpdateRequest;
import in.hotea.gatekeeper.management.dto.responseDTO.TenantAdminResponse;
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

    @Transactional(readOnly = true)
    public TenantAdminResponse find(Long organisationId) {
        return TenantAdminResponse.from(getTenantAdmin(organisationId));
    }

    @Transactional
    public TenantAdminResponse create(Long organisationId, TenantAdminRequest request) {
        Organisation organisation = getActiveOrganisation(organisationId);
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

        return TenantAdminResponse.from(managementUserRepository.save(user));
    }

    @Transactional
    public TenantAdminResponse update(Long organisationId, TenantAdminUpdateRequest request) {
        ManagementUser user = getTenantAdmin(organisationId);
        checkUsernameUnique(request.getUsername(), user.getId());

        user.setUsername(request.getUsername());
        if (request.getPassword() != null) {
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
        user.setUpdatedAt(LocalDateTime.now());

        return TenantAdminResponse.from(user);
    }

    @Transactional
    public TenantAdminResponse updateStatus(Long organisationId, TenantAdminStatusRequest request) {
        ManagementUser user = getTenantAdmin(organisationId);

        user.setEnabled(request.getEnabled());
        user.setUpdatedAt(LocalDateTime.now());

        return TenantAdminResponse.from(user);
    }

    /**
     * Hard delete: management users have no soft-delete column.
     */
    @Transactional
    public void delete(Long organisationId) {
        managementUserRepository.delete(getTenantAdmin(organisationId));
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
