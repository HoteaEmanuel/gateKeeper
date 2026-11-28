package in.hotea.gatekeeper.management.dto.responseDTO;

import in.hotea.gatekeeper.management.entity.ApiRoute;
import in.hotea.gatekeeper.management.entity.RouteHeaderRule;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Getter
@AllArgsConstructor
public class RouteResponse {
    private Long id;
    private Long organisationId;
    private String name;
    private String pathPattern;
    private String targetBaseUrl;
    private String pathPrefix;
    private Integer timeout;
    private Integer requestsPerMinute;
    private Set<String> allowedMethods;
    private List<HeaderRuleResponse> headerRule;
    private boolean idempotent;
    private boolean active;
    private Long versionId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static RouteResponse from(ApiRoute route) {

        List<HeaderRuleResponse> rules = new ArrayList<HeaderRuleResponse>();
        for(RouteHeaderRule r:route.getHeaderRules())
            rules.add(HeaderRuleResponse.from(r));
        return new RouteResponse(route.getId(), route.getOrganisation().getId(), route.getName(),
                route.getPathPattern(), route.getTargetBaseUrl(), route.getPathPrefix(), route.getTimeout(),
                route.getRequestsPerMinute(), route.getAllowedMethods(), rules, route.isIdempotent(),
                route.isActive(), route.getVersionId(),
                route.getCreatedAt(), route.getUpdatedAt());
    }
}
