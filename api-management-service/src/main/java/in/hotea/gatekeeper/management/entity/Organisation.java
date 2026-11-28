package in.hotea.gatekeeper.management.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Table(name="organisations")
public class Organisation {
    @Id
    private Long id;

    private String name;
    private String slug;

    @Enumerated(EnumType.STRING)
    private OrganisationStatus status;
}
