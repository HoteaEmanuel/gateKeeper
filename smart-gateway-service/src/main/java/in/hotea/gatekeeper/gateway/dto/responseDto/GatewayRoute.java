package in.hotea.gatekeeper.gateway.dto.responseDto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class GatewayRoute {
    private Long id;
    private Long organisationId;
    private String name;
    private String pathPattern;
    private String targetBaseUrl;
    private String pathPrefix;
    private Integer timeout;
    private Integer requestsPerMinute;
    private Set<String> allowedMethods;
    private List<HeaderRule> headerRule = new ArrayList<>();
    private boolean idempotent;
    private boolean active;
    private Long versionId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
