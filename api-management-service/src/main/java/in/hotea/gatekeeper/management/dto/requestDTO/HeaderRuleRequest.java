package in.hotea.gatekeeper.management.dto.requestDTO;

import in.hotea.gatekeeper.management.entity.HeaderAction;
import in.hotea.gatekeeper.management.entity.HeaderDirection;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class HeaderRuleRequest {

    @NotNull
    private HeaderDirection direction;

    @NotNull
    private HeaderAction action;

    @NotBlank
    @Size(max = 255)
    private String headerName;

    /** Required for ADD, must be absent for REMOVE. */
    @Size(max = 1000)
    private String headerValue;
}
