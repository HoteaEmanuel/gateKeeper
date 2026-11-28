package in.hotea.gatekeeper.management.dto.responseDTO;

import in.hotea.gatekeeper.management.entity.HeaderAction;
import in.hotea.gatekeeper.management.entity.HeaderDirection;
import in.hotea.gatekeeper.management.entity.RouteHeaderRule;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class HeaderRuleResponse {
    private Long id;
    private Long routeId;
    private HeaderDirection direction;
    private HeaderAction action;
    private String headerName;
    private String headerValue;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static HeaderRuleResponse from(RouteHeaderRule rule) {
        return new HeaderRuleResponse(rule.getId(), rule.getRoute().getId(), rule.getDirection(),
                rule.getAction(), rule.getHeaderName(), rule.getHeaderValue(), rule.getCreatedAt(),
                rule.getUpdatedAt());
    }
}
