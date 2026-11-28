package in.hotea.gatekeeper.management.dto.responseDTO;


import in.hotea.gatekeeper.management.entity.Organisation;
import in.hotea.gatekeeper.management.entity.OrganisationStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@RequiredArgsConstructor
@AllArgsConstructor
public class OrganisationResponse {
    private Long id;
    private String name;
    private String slug;
    private OrganisationStatus organisationStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;


    public static OrganisationResponse from(Organisation organisation) {
        return new OrganisationResponse(organisation.getId(), organisation.getName(), organisation.getSlug(),
                organisation.getStatus(), organisation.getCreatedAt(), organisation.getUpdatedAt());
    }

}
