package in.hotea.gatekeeper.management.dto.requestDTO;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Getter
@Setter
@NoArgsConstructor
public class RoutePatchRequest {

    @Size(min = 1, max = 255)
    @Pattern(regexp = ".*\\S.*", message = "name must not be blank")
    private String name;

    @Size(max = 500)
    @Pattern(regexp = "^/.*", message = "pathPattern must start with /")
    private String pathPattern;

    @Size(max = 500)
    @Pattern(regexp = "^https?://.+", message = "targetBaseUrl must start with http:// or https://")
    private String targetBaseUrl;

    @Size(max = 255)
    private String pathPrefix;

    /** Null leaves the flag unchanged. */
    private Boolean active;

    /** Milliseconds. */
    @Positive
    private Integer timeout;

    @Positive
    private Integer requestsPerMinute;

    private Boolean idempotent;


}
