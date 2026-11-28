package in.hotea.gatekeeper.management.repository;

import in.hotea.gatekeeper.management.entity.RouteConfigurationVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RouteConfigurationVersionRepository extends JpaRepository<RouteConfigurationVersion, Long> {

    /** A route's history, newest first, scoped to the organisation. */
    List<RouteConfigurationVersion> findAllByRouteIdAndOrganisationIdOrderByVersionNumberDesc(
            Long routeId, Long organisationId);

    Optional<RouteConfigurationVersion> findByRouteIdAndOrganisationIdAndVersionNumber(
            Long routeId, Long organisationId, Long versionNumber);
}
