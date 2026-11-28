package in.hotea.gatekeeper.management.dto.requestDTO;

import in.hotea.gatekeeper.management.entity.OrganisationStatus;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class OrganisationStatusRequest {
    @NotNull
    private OrganisationStatus status;
}
