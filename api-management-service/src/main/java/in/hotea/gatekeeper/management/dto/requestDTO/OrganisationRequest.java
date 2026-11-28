package in.hotea.gatekeeper.management.dto.requestDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrganisationRequest {

    @NotBlank
    @Size(max = 100, min = 3, message = "Name must be within 3-100 characters long")
    private String name;


    @NotBlank
    @Size(max = 100, min = 3, message = "slug must be within 3-100 characters long")
    @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "slug must contain lowercase letters, numbers and single hyphens")
    private String slug;


}
