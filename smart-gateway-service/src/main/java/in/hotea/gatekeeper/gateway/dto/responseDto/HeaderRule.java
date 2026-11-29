package in.hotea.gatekeeper.gateway.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Mirrors the management API's HeaderRuleResponse. Field names must match its JSON. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HeaderRule {
    private Long id;
    private Long routeId;
    private HeaderDirection direction;
    private HeaderAction action;
    private String headerName;
    private String headerValue;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
