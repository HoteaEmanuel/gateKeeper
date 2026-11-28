package in.hotea.gatekeeper.management.service;

import in.hotea.gatekeeper.management.dto.requestDTO.RouteRequest;
import in.hotea.gatekeeper.management.dto.responseDTO.RouteVersionResponse;
import in.hotea.gatekeeper.management.entity.ApiRoute;
import in.hotea.gatekeeper.management.entity.RouteChangeType;
import in.hotea.gatekeeper.management.entity.RouteConfigurationVersion;
import in.hotea.gatekeeper.management.entity.RouteHeaderRule;
import in.hotea.gatekeeper.management.exception.ApiException;
import in.hotea.gatekeeper.management.repository.ApiRouteRepository;
import in.hotea.gatekeeper.management.repository.RouteConfigurationVersionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Records the history of route configurations. */
@Service
@RequiredArgsConstructor
public class RouteVersionService {

    private final RouteConfigurationVersionRepository versionRepository;
    private final ApiRouteRepository apiRouteRepository;
    private final TenantContext tenantContext;
    private final ObjectMapper objectMapper;


    @Transactional(propagation = Propagation.MANDATORY)
    public void saveVersion(ApiRoute route, RouteChangeType changeType) {
        if (route.getVersionId() == null) {
            throw new IllegalStateException("Route " + route.getId() + " has no versionId to record");
        }

        RouteConfigurationVersion version = new RouteConfigurationVersion();
        version.setOrganisationId(route.getOrganisation().getId());
        version.setRouteId(route.getId());
        version.setVersionNumber(route.getVersionId());
        version.setChangeType(changeType);
        version.setConfigurationSnapshot(toSnapshot(route));
        version.setCreatedAt(LocalDateTime.now());
        versionRepository.save(version);
    }

    /**
     * A route's history, newest first. Scoped to the caller's organisation, so another tenant's route id
     * is "not found". A deleted route keeps its history, which stays readable.
     */
    @Transactional(readOnly = true)
    public List<RouteVersionResponse> getHistory(Long routeId) {
        Long organisationId = tenantContext.getOwnOrganisationId();

        List<RouteConfigurationVersion> versions = versionRepository
                .findAllByRouteIdAndOrganisationIdOrderByVersionNumberDesc(routeId, organisationId);

        // No history is fine for a route that exists (it predates versioning); unknown or foreign ids are 404.
        if (versions.isEmpty() && !apiRouteRepository.existsByIdAndOrganisationId(routeId, organisationId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Route not found");
        }

        return versions.stream().map(this::toResponse).toList();
    }

    /**
     * The configuration a route had at the given version, as a request, so it can be validated and applied
     * like any other update. Scoped to the organisation, so another tenant's route is "not found".
     */
    @Transactional(readOnly = true)
    public RouteRequest getConfiguration(Long routeId, Long organisationId, Long versionNumber) {
        RouteConfigurationVersion version = versionRepository
                .findByRouteIdAndOrganisationIdAndVersionNumber(routeId, organisationId, versionNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Route version not found"));

        JsonNode snapshot = objectMapper.readTree(version.getConfigurationSnapshot());
        if (snapshot instanceof ObjectNode object) {
            // Bookkeeping fields of the snapshot that are not part of a route request.
            object.remove(List.of("organisationId", "versionId"));
        }
        return objectMapper.treeToValue(snapshot, RouteRequest.class);
    }

    private RouteVersionResponse toResponse(RouteConfigurationVersion version) {
        return RouteVersionResponse.from(version, objectMapper.readTree(version.getConfigurationSnapshot()));
    }

    /** An update that flips the active flag is recorded as an activation or deactivation. */
    public static RouteChangeType changeTypeForUpdate(boolean wasActive, boolean isActive) {
        if (!wasActive && isActive) {
            return RouteChangeType.ACTIVATED;
        }
        if (wasActive && !isActive) {
            return RouteChangeType.DEACTIVATED;
        }
        return RouteChangeType.UPDATED;
    }


    private String toSnapshot(ApiRoute route) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("id", route.getId());
        snapshot.put("organisationId", route.getOrganisation().getId());
        snapshot.put("name", route.getName());
        snapshot.put("pathPattern", route.getPathPattern());
        snapshot.put("targetBaseUrl", route.getTargetBaseUrl());
        snapshot.put("pathPrefix", route.getPathPrefix());
        snapshot.put("timeout", route.getTimeout());
        snapshot.put("requestsPerMinute", route.getRequestsPerMinute());
        snapshot.put("idempotent", route.isIdempotent());
        snapshot.put("active", route.isActive());
        snapshot.put("versionId", route.getVersionId());
        snapshot.put("allowedMethods", route.getAllowedMethods().stream().sorted().toList());

        List<Map<String, Object>> rules = new ArrayList<>();
        for (RouteHeaderRule rule : route.getHeaderRules()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("direction", rule.getDirection());
            r.put("action", rule.getAction());
            r.put("headerName", rule.getHeaderName());
            r.put("headerValue", rule.getHeaderValue());
            rules.add(r);
        }
        snapshot.put("headerRules", rules);

        return objectMapper.writeValueAsString(snapshot);
    }
}
