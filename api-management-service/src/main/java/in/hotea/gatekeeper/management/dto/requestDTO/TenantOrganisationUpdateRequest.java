package in.hotea.gatekeeper.management.dto.requestDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TenantOrganisationUpdateRequest {

    @NotBlank
    @Size(max = 100, min = 3, message = "Name must be within 3-100 characters long")
    private String name;
}
