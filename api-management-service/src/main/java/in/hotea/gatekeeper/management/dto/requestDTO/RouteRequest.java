package in.hotea.gatekeeper.management.dto.requestDTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
public class RouteRequest {


    private Long id;

    @NotBlank
    @Size(max = 255)
    private String name;
    @NotBlank
    @Size(max = 500)
    @Pattern(regexp = "^/.*", message = "pathPattern must start with /")
    private String pathPattern;
    @NotBlank
    @Size(max = 500)
    @Pattern(regexp = "^https?://.+", message = "targetBaseUrl must start with http:// or https://")
    private String targetBaseUrl;
    @Size(max = 255)
    private String pathPrefix;
    @Positive
    private Integer timeout;
    @Positive
    private Integer requestsPerMinute;
    private Boolean idempotent;

    @NotEmpty
    private Set<@NotBlank String> allowedMethods = new HashSet<>();

    @NotNull
    private List<@Valid HeaderRuleRequest> headerRules = new ArrayList<HeaderRuleRequest>();

    private boolean active;
}
