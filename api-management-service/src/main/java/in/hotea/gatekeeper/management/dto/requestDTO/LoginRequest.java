package in.hotea.gatekeeper.management.dto.requestDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;


@Getter
@Setter
public class LoginRequest {

    @NotBlank
    @Size(min = 3, max = 100, message = "Username must be at least 3 characters long")
    private String username;

    @NotBlank
    @Size(min = 6, max = 100, message = "Password needs to be at least 6 characters long")
    private String password;

}
