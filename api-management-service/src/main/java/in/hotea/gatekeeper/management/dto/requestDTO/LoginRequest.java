package in.hotea.gatekeeper.management.dto.requestDTO;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.bind.annotation.RequestBody;


@Getter
@Setter
public class LoginRequest {

    @NotEmpty
    @Size(min = 3, message = "Username must be at least 3 characters long")
    private String username;

    @NotEmpty
    @Size(min = 6, message = "Password needs to be at least 6 characters long")
    private String password;

}
