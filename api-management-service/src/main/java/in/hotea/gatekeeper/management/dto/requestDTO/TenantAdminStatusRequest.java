package in.hotea.gatekeeper.management.dto.requestDTO;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TenantAdminStatusRequest {

    @NotNull
    private Boolean enabled;
}
