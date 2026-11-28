package in.hotea.gatekeeper.management.repository;

import in.hotea.gatekeeper.management.entity.ManagementUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository

public interface ManagementUserRepository extends JpaRepository<ManagementUser, Long> {

    Optional<ManagementUser> findUserByUsername(String username);

    Optional<ManagementUser> findByOrganisationIdAndRoleName(Long organisationId, String roleName);

    boolean existsByOrganisationIdAndRoleName(Long organisationId, String roleName);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);
}
