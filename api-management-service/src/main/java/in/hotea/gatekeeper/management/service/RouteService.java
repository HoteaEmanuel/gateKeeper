package in.hotea.gatekeeper.management.service;

import in.hotea.gatekeeper.management.dto.requestDTO.RoutePatchRequest;
import in.hotea.gatekeeper.management.dto.requestDTO.RouteRequest;
import in.hotea.gatekeeper.management.dto.responseDTO.RouteResponse;
import in.hotea.gatekeeper.management.entity.Organisation;
import in.hotea.gatekeeper.management.exception.ApiException;
import in.hotea.gatekeeper.management.repository.ApiRouteRepository;
import in.hotea.gatekeeper.management.repository.OrganisationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class RouteService {


    private final ApiRouteRepository apiRouteRepository;
    private final OrganisationRepository organisationRepository;
    private final TenantContext tenantContext;
    private final ObjectMapper objectMapper;

    @Transactional
    public List<RouteResponse> getAll() {
        throw notImplemented();
    }

    @Transactional
    public RouteResponse findById(Long id) {
        throw notImplemented();
    }


    @Transactional
    public RouteResponse create(RouteRequest request) {

        Long organisationId = tenantContext.getOwnOrganisation();

        validate(request,organisationId);

        if (request.getId() != null
                && apiRouteRepository.findByIdAndOrganisationId(request.getId(), organisationId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "A route with this id already exists");
        }
        throw notImplemented();
    }

    @Transactional
    public RouteResponse update(Long id, RouteRequest request) {
        throw notImplemented();
    }

    @Transactional
    public RouteResponse patch(Long id, RoutePatchRequest request) {
        throw notImplemented();
    }

    public void delete(Long id) {
        throw notImplemented();
    }

    /** For create: the name and path pattern must not be used by another route in the organisation. */
    private void validate(RouteRequest request, Long organisationId) {
        validate(request, organisationId, null);
    }

    /** Pass the route's own id on update so it does not conflict with itself. */
    private void validate(RouteRequest request, Long organisationId, Long currentId) {
        Organisation organisation = organisationRepository.findById(organisationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organisation does not exist"));

        validatePathPattern(request.getPathPattern(), organisation.getSlug());
        validateTargetBaseUrl(request.getTargetBaseUrl());
        validateAllowedMethods(request.getAllowedMethods());
        if (request.getPathPrefix() != null && !request.getPathPrefix().isBlank()) {
            validatePath("pathPrefix", request.getPathPrefix());
        }

        boolean nameTaken = currentId == null
                ? apiRouteRepository.existsByOrganisationIdAndNameIgnoreCase(organisationId, request.getName())
                : apiRouteRepository.existsByOrganisationIdAndNameIgnoreCaseAndIdNot(organisationId,
                        request.getName(), currentId);
        if (nameTaken) {
            throw new ApiException(HttpStatus.CONFLICT, "A route with this name already exists");
        }

        boolean pathTaken = currentId == null
                ? apiRouteRepository.existsByOrganisationIdAndPathPattern(organisationId, request.getPathPattern())
                : apiRouteRepository.existsByOrganisationIdAndPathPatternAndIdNot(organisationId,
                        request.getPathPattern(), currentId);
        if (pathTaken) {
            throw new ApiException(HttpStatus.CONFLICT, "A route with this path pattern already exists");
        }
    }

    /** The public path of every route must live under the organisation's slug: /{slug} or /{slug}/... */
    private void validatePathPattern(String pathPattern, String slug) {
        validatePath("pathPattern", pathPattern);

        String base = "/" + slug;
        if (!pathPattern.equals(base) && !pathPattern.startsWith(base + "/")) {
            throw badRequest("pathPattern must start with the organisation slug: " + base);
        }
    }

    /** The HTTP methods a route may allow. TRACE and CONNECT are deliberately not supported. */
    private static final Set<String> SUPPORTED_METHODS =
            Set.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS");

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

    /** Characters allowed in a path (RFC 3986 pchar plus the wildcard and template characters * { }). */
    private static final Pattern PATH_CHARS = Pattern.compile("^/[A-Za-z0-9._~!$&'()*+,;=:@%{}/-]*$");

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

    private ApiException notImplemented() {
        return new ApiException(HttpStatus.NOT_IMPLEMENTED, "Not implemented yet");
    }
}
