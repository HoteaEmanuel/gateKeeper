package in.hotea.gatekeeper.management.repository;

import in.hotea.gatekeeper.management.entity.ApiRoute;
import in.hotea.gatekeeper.management.entity.OrganisationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;

public interface ApiRouteRepository extends JpaRepository<ApiRoute, Long> {


    Optional<ApiRoute> findByIdAndOrganisationId(Long id, Long organisationId);

    boolean existsByIdAndOrganisationId(Long id, Long organisationId);

    List<ApiRoute> findAllByOrganisationId(Long organisationId);

    boolean existsByOrganisationIdAndNameIgnoreCase(Long organisationId, String name);

    boolean existsByOrganisationIdAndNameIgnoreCaseAndIdNot(Long organisationId, String name, Long id);

    boolean existsByOrganisationIdAndPathPattern(Long organisationId, String pathPattern);

    boolean existsByOrganisationIdAndPathPatternAndIdNot(Long organisationId, String pathPattern, Long id);

    /** For the gateway: active routes of organisations that are themselves in the given status and not deleted. */
    @EntityGraph(attributePaths = {"organisation", "headerRules"})
    List<ApiRoute> findAllByActiveTrueAndOrganisationStatusAndOrganisationDeletedAtIsNullOrderById(
            OrganisationStatus organisationStatus);
}
