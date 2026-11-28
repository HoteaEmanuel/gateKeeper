package in.hotea.gatekeeper.management.dto.requestDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TenantAdminRequest {

    @NotBlank
    @Size(min = 3, max = 100, message = "Username must be within 3-100 characters long")
    private String username;

    @NotBlank
    @Size(min = 8, max = 100, message = "Password must be within 8-100 characters long")
    private String password;


    @NotNull
    private boolean isEnabled;
}
