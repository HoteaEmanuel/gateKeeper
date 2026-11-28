package in.hotea.gatekeeper.management.entity;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "control_plane_audit_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ControlPlaneAuditRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organisation_id")
    private Organisation organisation;


    private String actor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditAction action;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false)
    private AuditResourceType resourceType;

    private String resourceId;
    private String correlationId;
    private Long durationMs;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditResult result;

    private String details;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime created;


}
