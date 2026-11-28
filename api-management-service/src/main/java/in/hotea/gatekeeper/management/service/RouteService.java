package in.hotea.gatekeeper.management.service;

import in.hotea.gatekeeper.management.dto.requestDTO.HeaderRuleRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.RoutePatchRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.RouteRequest;
import in.hotea.gatekeeper.management.dto.responseDTO.AuditRecordResponse;
import in.hotea.gatekeeper.management.dto.responseDTO.RouteResponse;
import in.hotea.gatekeeper.management.entity.*;
import in.hotea.gatekeeper.management.event.GatewayConfigurationEventService;
import in.hotea.gatekeeper.management.exception.ApiException;
import in.hotea.gatekeeper.management.repository.ApiRouteRepository;
import in.hotea.gatekeeper.management.repository.ControlPlaneAuditRepository;
import in.hotea.gatekeeper.management.repository.OrganisationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class RouteService {


    private static final int DEFAULT_TIMEOUT_MS = 30000;
    /**
     * The HTTP methods a route may allow. TRACE and CONNECT are deliberately not supported.
     */
    private static final Set<String> SUPPORTED_METHODS =
            Set.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS");
    private static final int MAX_HEADER_RULES = 50;
    /**
     * RFC 7230 token: the characters allowed in a header field name.
     */
    private static final Pattern HEADER_NAME = Pattern.compile("^[!#$%&'*+.^_`|~0-9A-Za-z-]+$");
    /**
     * Control characters (CR, LF, NUL ...) would allow header injection; tab is allowed.
     */
    private static final Pattern HEADER_VALUE_FORBIDDEN = Pattern.compile("[\\x00-\\x08\\x0A-\\x1F\\x7F]");
    /**
     * Headers the proxy itself owns; rewriting them breaks framing or routing.
     */
    private static final Set<String> PROTECTED_HEADERS = Set.of("host", "content-length", "transfer-encoding",
            "connection", "keep-alive", "proxy-authenticate", "proxy-authorization", "te", "trailer", "upgrade");
    /**
     * Characters allowed in a path (RFC 3986 pchar plus the wildcard and template characters * { }).
     */
    private static final Pattern PATH_CHARS = Pattern.compile("^/[A-Za-z0-9._~!$&'()*+,;=:@%{}/-]*$");
    private static final int MAX_AUDIT_PAGE_SIZE = 100;
    private final ControlPlaneAuditRepository controlPlaneAuditRepository;
    private final ApiRouteRepository apiRouteRepository;
    private final OrganisationRepository organisationRepository;
    private final TenantContext tenantContext;
    private final RouteVersionService routeVersionService;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;
    private final TargetUrlGuard targetUrlGuard;
    private final GatewayConfigurationEventService gatewayConfigurationEventService;

    private static AuditAction auditActionFor(RouteChangeType changeType) {
        return switch (changeType) {
            case CREATED -> AuditAction.CREATE;
            case UPDATED -> AuditAction.UPDATE;
            case ACTIVATED -> AuditAction.ACTIVATE;
            case DEACTIVATED -> AuditAction.DEACTIVATE;
            case DELETED -> AuditAction.DELETE;
            case ROLLED_BACK -> AuditAction.ROLLBACK;
        };
    }

    @Transactional(readOnly = true)
    public List<RouteResponse> getAll() {
        Long organisationId = tenantContext.getOwnOrganisationId();
        return apiRouteRepository.findAllByOrganisationId(organisationId).stream().map(RouteResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public RouteResponse findById(Long id) {
        return RouteResponse.from(getRoute(tenantContext.getOwnOrganisationId(), id));
    }

    @Transactional
    public RouteResponse create(RouteRequest request) {
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        try {
            Long organisationId = tenantContext.getOwnOrganisationId();
            organisation = organisationRepository.getReferenceById(organisationId);

            validate(request, organisationId);

            if (request.getId() != null
                    && apiRouteRepository.findByIdAndOrganisationId(request.getId(), organisationId).isPresent()) {
                throw new ApiException(HttpStatus.CONFLICT, "A route with this id already exists");
            }

            LocalDateTime now = LocalDateTime.now();

            ApiRoute route = new ApiRoute();
            route.setOrganisation(organisation);
            route.setName(request.getName());
            route.setPathPattern(request.getPathPattern());
            route.setTargetBaseUrl(request.getTargetBaseUrl());
            route.setPathPrefix(request.getPathPrefix());
            route.setRequestsPerMinute(request.getRequestsPerMinute());
            if (request.getTimeout() != null) {
                route.setTimeout(request.getTimeout());
            }
            if (request.getIdempotent() != null) {
                route.setIdempotent(request.getIdempotent());
            }
            route.setActive(request.isActive());
            route.setVersionId(1L);
            route.setAllowedMethods(new HashSet<>(request.getAllowedMethods()));
            route.setCreatedAt(now);
            route.setUpdatedAt(now);

            replaceHeaderRules(route, request.getHeaderRules(), now);

            ApiRoute saved = apiRouteRepository.save(route);
            routeVersionService.saveVersion(saved, RouteChangeType.CREATED);

            auditService.record(organisation, AuditAction.CREATE, AuditResourceType.ROUTE,
                    String.valueOf(saved.getId()),
                    startedAt, AuditResult.SUCCESS, "name=" + saved.getName() + ", versionId=" + saved.getVersionId());


            gatewayConfigurationEventService.publish("CREATED", organisationId, String.valueOf(route.getId()),
                    route.getVersionId());
            return RouteResponse.from(saved);
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, AuditAction.CREATE, AuditResourceType.ROUTE, null,
                    startedAt, e);
            throw e;
        }

    }

    @Transactional
    public RouteResponse update(Long id, RouteRequest request) {
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        try {
            Long organisationId = tenantContext.getOwnOrganisationId();
            organisation = organisationRepository.getReferenceById(organisationId);
            ApiRoute route = getRoute(organisationId, id);

            if (request.getId() != null && !request.getId().equals(id)) {
                throw badRequest("The id in the body does not match the id in the path");
            }
            validate(request, organisationId, id);

            boolean wasActive = route.isActive();
            LocalDateTime now = LocalDateTime.now();
            applyFullConfiguration(route, request, now);
            touch(route, now);
            RouteChangeType changeType = RouteVersionService.changeTypeForUpdate(wasActive, route.isActive());
            routeVersionService.saveVersion(route, changeType);

            auditService.record(organisation, auditActionFor(changeType), AuditResourceType.ROUTE, String.valueOf(id),
                    startedAt, AuditResult.SUCCESS, "name=" + route.getName() + ", versionId=" + route.getVersionId());
            gatewayConfigurationEventService.publish("UPDATED", organisationId, String.valueOf(route.getId()),
                    route.getVersionId());
            return RouteResponse.from(route);
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, AuditAction.UPDATE, AuditResourceType.ROUTE, String.valueOf(id),
                    startedAt, e);
            throw e;
        }
    }

    /**
     * Partial update: only the fields that are present change, and only those are validated.
     */
    @Transactional
    public RouteResponse patch(Long id, RoutePatchRequest request) {
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        try {
            Long organisationId = tenantContext.getOwnOrganisationId();
            organisation = organisationRepository.getReferenceById(organisationId);
            ApiRoute route = getRoute(organisationId, id);
            boolean wasActive = route.isActive();

            if (request.getName() != null) {
                checkNameUnique(organisationId, request.getName(), id);
                route.setName(request.getName());
            }
            if (request.getPathPattern() != null) {
                validatePathPattern(request.getPathPattern(), route.getOrganisation().getSlug());
                checkPathUnique(organisationId, request.getPathPattern(), id);
                route.setPathPattern(request.getPathPattern());
            }
            if (request.getTargetBaseUrl() != null) {
                validateTargetBaseUrl(request.getTargetBaseUrl());
                route.setTargetBaseUrl(request.getTargetBaseUrl());
            }
            if (request.getPathPrefix() != null) {
                validatePath("pathPrefix", request.getPathPrefix());
                route.setPathPrefix(request.getPathPrefix());
            }
            if (request.getTimeout() != null) {
                route.setTimeout(request.getTimeout());
            }
            if (request.getRequestsPerMinute() != null) {
                route.setRequestsPerMinute(request.getRequestsPerMinute());
            }
            if (request.getIdempotent() != null) {
                route.setIdempotent(request.getIdempotent());
            }
            if (request.getActive() != null) {
                route.setActive(request.getActive());
            }
            touch(route, LocalDateTime.now());
            RouteChangeType changeType = RouteVersionService.changeTypeForUpdate(wasActive, route.isActive());
            routeVersionService.saveVersion(route, changeType);

            auditService.record(organisation, auditActionFor(changeType), AuditResourceType.ROUTE, String.valueOf(id),
                    startedAt, AuditResult.SUCCESS, "name=" + route.getName() + ", versionId=" + route.getVersionId());

            gatewayConfigurationEventService.publish("UPDATED", organisationId, String.valueOf(route.getId()),
                    route.getVersionId());
            return RouteResponse.from(route);
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, AuditAction.UPDATE, AuditResourceType.ROUTE, String.valueOf(id),
                    startedAt, e);
            throw e;
        }
    }

    /**
     * Hard delete: the allowed methods and header rules are removed with the route.
     */
    @Transactional
    public void delete(Long id) {
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        try {
            Long organisationId = tenantContext.getOwnOrganisationId();
            organisation = organisationRepository.getReferenceById(organisationId);
            ApiRoute route = getRoute(organisationId, id);

            // The deletion is a version too, recorded before the route goes away.
            touch(route, LocalDateTime.now());
            routeVersionService.saveVersion(route, RouteChangeType.DELETED);
            apiRouteRepository.delete(route);

            auditService.record(organisation, AuditAction.DELETE, AuditResourceType.ROUTE, String.valueOf(id),
                    startedAt, AuditResult.SUCCESS, "name=" + route.getName() + ", versionId=" + route.getVersionId());

            gatewayConfigurationEventService.publish("DELETED", organisationId, String.valueOf(route.getId()),
                    route.getVersionId());
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, AuditAction.DELETE, AuditResourceType.ROUTE, String.valueOf(id),
                    startedAt, e);
            throw e;
        }
    }

    /**
     * A route that belongs to another organisation is reported as not found.
     */
    private ApiRoute getRoute(Long organisationId, Long id) {
        return apiRouteRepository.findByIdAndOrganisationId(id, organisationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Route not found"));
    }

    private void touch(ApiRoute route, LocalDateTime now) {
        route.setUpdatedAt(now);
        route.setVersionId(route.getVersionId() == null ? 1L : route.getVersionId() + 1);
    }

    private void replaceHeaderRules(ApiRoute route, List<HeaderRuleRequest> rules, LocalDateTime now) {
        route.getHeaderRules().clear();
        for (HeaderRuleRequest ruleRequest : rules) {
            RouteHeaderRule rule = new RouteHeaderRule();
            rule.setRoute(route);
            rule.setDirection(ruleRequest.getDirection());
            rule.setAction(ruleRequest.getAction());
            rule.setHeaderName(ruleRequest.getHeaderName().trim());
            rule.setHeaderValue(ruleRequest.getAction() == HeaderAction.REMOVE ? null : ruleRequest.getHeaderValue());
            rule.setCreatedAt(now);
            rule.setUpdatedAt(now);
            route.getHeaderRules().add(rule);
        }
    }

    /**
     * For create: the name and path pattern must not be used by another route in the organisation.
     */
    private void validate(RouteRequest request, Long organisationId) {
        validate(request, organisationId, null);
    }

    /**
     * Pass the route's own id on update so it does not conflict with itself.
     */
    private void validate(RouteRequest request, Long organisationId, Long currentId) {
        Organisation organisation = organisationRepository.findById(organisationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organisation does not exist"));

        validatePathPattern(request.getPathPattern(), organisation.getSlug());
        validateTargetBaseUrl(request.getTargetBaseUrl());
        validateAllowedMethods(request.getAllowedMethods());
        validateHeaderRules(request.getHeaderRules());
        if (request.getPathPrefix() != null && !request.getPathPrefix().isBlank()) {
            validatePath("pathPrefix", request.getPathPrefix());
        }

        checkNameUnique(organisationId, request.getName(), currentId);
        checkPathUnique(organisationId, request.getPathPattern(), currentId);
    }

    private void checkNameUnique(Long organisationId, String name, Long currentId) {
        boolean taken = currentId == null
                ? apiRouteRepository.existsByOrganisationIdAndNameIgnoreCase(organisationId, name)
                : apiRouteRepository.existsByOrganisationIdAndNameIgnoreCaseAndIdNot(organisationId, name, currentId);
        if (taken) {
            throw new ApiException(HttpStatus.CONFLICT, "A route with this name already exists");
        }
    }

    private void checkPathUnique(Long organisationId, String pathPattern, Long currentId) {
        boolean taken = currentId == null
                ? apiRouteRepository.existsByOrganisationIdAndPathPattern(organisationId, pathPattern)
                : apiRouteRepository.existsByOrganisationIdAndPathPatternAndIdNot(organisationId, pathPattern,
                currentId);
        if (taken) {
            throw new ApiException(HttpStatus.CONFLICT, "A route with this path pattern already exists");
        }
    }

    /**
     * The public path of every route must live under the organisation's slug: /{slug} or /{slug}/...
     */
    private void validatePathPattern(String pathPattern, String slug) {
        validatePath("pathPattern", pathPattern);

        String base = "/" + slug;
        if (!pathPattern.equals(base) && !pathPattern.startsWith(base + "/")) {
            throw badRequest("pathPattern must start with the organisation slug: " + base);
        }
    }

    private void validateAllowedMethods(Set<String> allowedMethods) {
        if (allowedMethods == null || allowedMethods.isEmpty()) {
            throw badRequest("allowedMethods must contain at least one method");
        }
        for (String method : allowedMethods) {
            if (method == null || !SUPPORTED_METHODS.contains(method)) {
                String hint = method != null && SUPPORTED_METHODS.contains(method.toUpperCase(Locale.ROOT))
                        ? " (methods must be uppercase)" : "";
                throw badRequest("Unsupported method '" + method + "'" + hint
                        + ". Allowed methods: " + String.join(", ", new TreeSet<>(SUPPORTED_METHODS)));
            }
        }
    }

    private void validateHeaderRules(List<HeaderRuleRequest> rules) {
        if (rules == null || rules.isEmpty()) {
            return;
        }
        if (rules.size() > MAX_HEADER_RULES) {
            throw badRequest("A route can have at most " + MAX_HEADER_RULES + " header rules");
        }

        Map<String, List<HeaderAction>> actionsByHeader = new HashMap<>();
        for (HeaderRuleRequest rule : rules) {
            String name = rule.getHeaderName().trim();
            if (!HEADER_NAME.matcher(name).matches()) {
                throw badRequest("Invalid header name '" + name + "'");
            }
            if (PROTECTED_HEADERS.contains(name.toLowerCase(Locale.ROOT))) {
                throw badRequest("Header '" + name + "' is managed by the gateway and cannot have a rule");
            }

            String value = rule.getHeaderValue();
            if (rule.getAction() == HeaderAction.REMOVE) {
                if (value != null && !value.isBlank()) {
                    throw badRequest("A REMOVE rule for '" + name + "' must not have a value");
                }
            } else {
                if (value == null || value.isBlank()) {
                    throw badRequest("A " + rule.getAction() + " rule for '" + name + "' requires a value");
                }
                if (HEADER_VALUE_FORBIDDEN.matcher(value).find()) {
                    throw badRequest("The value of header '" + name + "' contains invalid control characters");
                }
            }

            String key = rule.getDirection() + ":" + name.toLowerCase(Locale.ROOT);
            actionsByHeader.computeIfAbsent(key, k -> new ArrayList<>()).add(rule.getAction());
        }

        // Several ADD rules for one header are fine (multi-value); anything else repeated is contradictory.
        for (Map.Entry<String, List<HeaderAction>> entry : actionsByHeader.entrySet()) {
            List<HeaderAction> actions = entry.getValue();
            if (actions.size() > 1 && actions.stream().anyMatch(a -> a != HeaderAction.ADD)) {
                throw badRequest("Conflicting header rules for " + entry.getKey().replace(":", " header '") + "'");
            }
        }
    }

    private void validatePath(String field, String path) {
        if (!PATH_CHARS.matcher(path).matches()) {
            throw badRequest(field + " must start with / and contain only valid path characters");
        }
        if (path.contains("//")) {
            throw badRequest(field + " must not contain empty segments (//)");
        }
        for (String segment : path.split("/")) {
            if (segment.equals(".") || segment.equals("..")) {
                throw badRequest(field + " must not contain . or .. segments");
            }
        }
    }

    private void validateTargetBaseUrl(String targetBaseUrl) {
        URI uri;
        try {
            uri = new URI(targetBaseUrl);
        } catch (URISyntaxException e) {
            throw badRequest("targetBaseUrl is not a valid URL");
        }

        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            throw badRequest("targetBaseUrl must use http or https");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw badRequest("targetBaseUrl must include a host");
        }
        targetUrlGuard.assertAllowed(uri.getHost());
        if (uri.getUserInfo() != null) {
            throw badRequest("targetBaseUrl must not contain credentials");
        }
        if (uri.getQuery() != null || uri.getFragment() != null) {
            throw badRequest("targetBaseUrl must not contain a query string or fragment");
        }
    }

    private ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * Restores a route to the configuration of an earlier version. History is never rewritten: the restored
     * configuration is saved as a new version (type ROLLED_BACK), so the rollback itself can be undone.
     * The old configuration is validated again, because the route may now clash with another route's name or path.
     */
    @Transactional
    public RouteResponse rollback(Long id, Long versionNumber) {
        long startedAt = System.nanoTime();
        Organisation organisation = null;
        try {
            Long organisationId = tenantContext.getOwnOrganisationId();
            organisation = organisationRepository.getReferenceById(organisationId);
            ApiRoute route = getRoute(organisationId, id);

            if (versionNumber.equals(route.getVersionId())) {
                throw new ApiException(HttpStatus.CONFLICT, "Version " + versionNumber + " is already the current one");
            }

            RouteRequest configuration = routeVersionService.getConfiguration(id, organisationId, versionNumber);
            validate(configuration, organisationId, id);

            Long previousVersion = route.getVersionId();
            LocalDateTime now = LocalDateTime.now();
            applyFullConfiguration(route, configuration, now);
            touch(route, now);
            routeVersionService.saveVersion(route, RouteChangeType.ROLLED_BACK);

            auditService.record(organisation, AuditAction.ROLLBACK, AuditResourceType.ROUTE, String.valueOf(id),
                    startedAt, AuditResult.SUCCESS, "restored version " + versionNumber + " (was " + previousVersion
                            + ", now " + route.getVersionId() + ")");


            gatewayConfigurationEventService.publish("ROLLBACK", organisationId, String.valueOf(route.getId()), route.getVersionId());
            return RouteResponse.from(route);
        } catch (RuntimeException e) {
            auditService.recordFailure(organisation, AuditAction.ROLLBACK, AuditResourceType.ROUTE,
                    String.valueOf(id), startedAt, e);
            throw e;
        }
    }

    /**
     * Overwrites every configurable field of the route; shared by a full update and a rollback.
     */
    private void applyFullConfiguration(ApiRoute route, RouteRequest request, LocalDateTime now) {
        route.setName(request.getName());
        route.setPathPattern(request.getPathPattern());
        route.setTargetBaseUrl(request.getTargetBaseUrl());
        route.setPathPrefix(request.getPathPrefix());
        route.setRequestsPerMinute(request.getRequestsPerMinute());
        route.setTimeout(request.getTimeout() != null ? request.getTimeout() : DEFAULT_TIMEOUT_MS);
        route.setIdempotent(Boolean.TRUE.equals(request.getIdempotent()));
        route.setActive(request.isActive());
        route.getAllowedMethods().clear();
        route.getAllowedMethods().addAll(request.getAllowedMethods());
        replaceHeaderRules(route, request.getHeaderRules(), now);
    }

    /**
     * The caller's audit trail, newest first. Paged and capped, because the table only ever grows.
     */
    @Transactional(readOnly = true)
    public List<AuditRecordResponse> getAuditRecords(int page, int size) {
        Long organisationId = this.tenantContext.getOwnOrganisationId();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_AUDIT_PAGE_SIZE));

        return this.controlPlaneAuditRepository.findAllByOrganisationIdOrderByCreatedDesc(organisationId, pageable)
                .stream().map(AuditRecordResponse::from).toList();
    }

    /*  GATEWAY  PART */


    @Transactional(readOnly = true)
    public List<RouteResponse> findAllActiveForGateway() {
        return apiRouteRepository
                .findAllByActiveTrueAndOrganisationStatusAndOrganisationDeletedAtIsNullOrderById(
                        OrganisationStatus.ACTIVE)
                .stream().map(RouteResponse::from).toList();
    }

}
