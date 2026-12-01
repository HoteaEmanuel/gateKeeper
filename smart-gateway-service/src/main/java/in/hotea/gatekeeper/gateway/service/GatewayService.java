package in.hotea.gatekeeper.gateway.service;

import in.hotea.gatekeeper.gateway.model.CompiledRoute;
import in.hotea.gatekeeper.gateway.dto.responseDto.GatewayErrorResponse;
import in.hotea.gatekeeper.gateway.dto.responseDto.GatewayRoute;
import in.hotea.gatekeeper.gateway.model.RateLimitResult;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GatewayService {

    private final RouteRegistry routeRegistry;
    private final ObjectMapper objectMapper;
    private final RateLimitingService rateLimitingService;

    public ResponseEntity<byte[]> handle(HttpServletRequest httpServletRequest) {
        long startedAt = System.nanoTime();

        String correlationId = correlationId(httpServletRequest);
        String outcome = "TARGET_ERROR";

        int statusCode = HttpStatus.INTERNAL_SERVER_ERROR.value();

        boolean rateLimited = false;

        Optional<CompiledRoute> matchingRoute = routeRegistry.find(httpServletRequest.getRequestURI());

        if (matchingRoute.isEmpty()) {
            outcome = "ROUTE_NOT_FOUND";
            statusCode = HttpStatus.NOT_FOUND.value();
            return error(HttpStatus.NOT_FOUND, "No active routes match the requested route", correlationId, null);
        }


        CompiledRoute compiledRoute = matchingRoute.get();

        GatewayRoute gatewayRoute = compiledRoute.getGatewayRoute();

        if (gatewayRoute.getAllowedMethods().contains(httpServletRequest.getMethod())) {
            outcome = "METHOD_NOT_ALLOWED";
            statusCode = HttpStatus.METHOD_NOT_ALLOWED.value();
            HttpHeaders headers = new HttpHeaders();
            headers.set("Allow", String.join(", ", gatewayRoute.getAllowedMethods()));
            return error(HttpStatus.METHOD_NOT_ALLOWED, "HTTP Method is not allowed on this route", correlationId,
                    headers);
        }

        HttpHeaders policyHeaders = new HttpHeaders();

        RateLimitResult rateLimitResult = rateLimitingService.check(gatewayRoute, httpServletRequest.getRemoteAddr());

        policyHeaders = rateLimitHeaders(rateLimitResult);

        if (!rateLimitResult.isAllowed()) {
            rateLimited = true;
            statusCode = HttpStatus.TOO_MANY_REQUESTS.value();
            policyHeaders.set(HttpHeaders.RETRY_AFTER, String.valueOf(rateLimitResult.getRetryAfterSeconds()));
            return error(HttpStatus.TOO_MANY_REQUESTS, "Rate limit exceeded", correlationId, policyHeaders);
        }

        if (gatewayRoute.isIdempotent() && "POST".equals(httpServletRequest.getMethod())) {

        }
        return ResponseEntity.ok(null);
    }

    private ResponseEntity<byte[]> error(
            HttpStatus httpStatus, String message, String correlationId, HttpHeaders additionalHeaders) {
        GatewayErrorResponse response = new GatewayErrorResponse(httpStatus.value(), message, correlationId,
                LocalDateTime.now());


        HttpHeaders httpHeaders = additionalHeaders == null ? new HttpHeaders() : additionalHeaders;

        httpHeaders.setContentType(MediaType.APPLICATION_JSON);

        httpHeaders.set("X-Correlation-ID", correlationId);

        return ResponseEntity.status(httpStatus).headers(httpHeaders)
                .body(objectMapper.writeValueAsString(response).getBytes(
                        StandardCharsets.UTF_8));
    }

    private String correlationId(HttpServletRequest request) {
        String correlationId = request.getHeader("X-Correlation-ID");
        if (correlationId == null || correlationId.trim().isEmpty())
            return UUID.randomUUID().toString();

        return correlationId;
    }

    private HttpHeaders rateLimitHeaders(RateLimitResult result) {
        HttpHeaders headers = new HttpHeaders();
        if (result.getLimit() > 0) {
            headers.set("X-RateLimit-Limit", String.valueOf(result.getLimit()));
            headers.set("X-RateLimit-Remaining", String.valueOf(result.getRemaining()));
        }

        return headers;
    }
}
