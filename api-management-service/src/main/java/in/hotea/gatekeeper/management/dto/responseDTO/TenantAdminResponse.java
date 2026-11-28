package in.hotea.gatekeeper.management.dto.responseDTO;

import in.hotea.gatekeeper.management.entity.ManagementUser;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class TenantAdminResponse {
    private Long id;
    private Long organisationId;
    private String username;
    private boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static TenantAdminResponse from(ManagementUser user) {
        return new TenantAdminResponse(user.getId(), user.getOrganisation().getId(), user.getUsername(),
                user.isEnabled(), user.getCreatedAt(), user.getUpdatedAt());
    }
}
