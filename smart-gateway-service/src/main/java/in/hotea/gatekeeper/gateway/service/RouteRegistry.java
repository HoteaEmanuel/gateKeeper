package in.hotea.gatekeeper.gateway.service;

import in.hotea.gatekeeper.gateway.model.CompiledRoute;
import in.hotea.gatekeeper.gateway.dto.responseDto.GatewayRoute;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Service;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;


@Service
public class RouteRegistry {

    private final PathPatternParser parser = new PathPatternParser();

    private AtomicReference<List<CompiledRoute>> routes = new AtomicReference<>(Collections.emptyList());

    public void replaceAll(List<GatewayRoute> routes) {
        if (routes == null) return;
        List<CompiledRoute> compiledRoutes = new ArrayList<>();
        routes.forEach(route -> {
            PathPattern p = parser.parse(route.getPathPattern());

            compiledRoutes.add(new CompiledRoute(route, p, sourcePrefix(route.getPathPrefix())));
        });

        Collections.sort(compiledRoutes, new Comparator<CompiledRoute>() {
            @Override
            public int compare(CompiledRoute compiledRoute, CompiledRoute t1) {
                return PathPattern.SPECIFICITY_COMPARATOR.compare(compiledRoute.getPathPattern(), t1.getPathPattern());

            }
        });

        this.routes.set(Collections.unmodifiableList(compiledRoutes));

    }

    public Optional<CompiledRoute> find(String requestPath) {
        PathContainer pathContainer = PathContainer.parsePath(requestPath);
        for (CompiledRoute route : this.routes.get()) {
            if (route.getPathPattern().matches(pathContainer))
                return Optional.of(route);
        }
        return Optional.empty();
    }

    private String sourcePrefix(String pathPrefix) {
        if (pathPrefix.endsWith("/**")) return pathPrefix.substring(0, pathPrefix.length() - 3);
        return pathPrefix;
    }
}
