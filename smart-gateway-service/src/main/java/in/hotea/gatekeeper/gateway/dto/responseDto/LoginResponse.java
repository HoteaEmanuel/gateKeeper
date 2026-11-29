package in.hotea.gatekeeper.gateway.dto.responseDto;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
public class LoginResponse {

    private String token;
    private String tokenType;
    private Long expiresInSecond;
    private String role;
    private Long organizationId;
}

