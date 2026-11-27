package in.hotea.gatekeeper.analytics.dto.responseDto;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
public class HealthResponse {

    private String serverName;
    private String serverDescription;
    private String status;
}
