package in.hotea.gatekeeper.management.dto.responseDTO;

import in.hotea.gatekeeper.management.entity.AuditAction;
import in.hotea.gatekeeper.management.entity.AuditResourceType;
import in.hotea.gatekeeper.management.entity.AuditResult;
import in.hotea.gatekeeper.management.entity.ControlPlaneAuditRecord;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class AuditRecordResponse {
    private Long id;
    /** Null for platform-level actions that belong to no organisation. */
    private Long organisationId;
    private String actor;
    private AuditAction action;
    private AuditResourceType resourceType;
    private String resourceId;
    private String correlationId;
    private Long durationMs;
    private AuditResult result;
    private String details;
    private LocalDateTime created;

    public static AuditRecordResponse from(ControlPlaneAuditRecord record) {
        // getId() on the lazy organisation proxy does not load the organisation.
        Long organisationId = record.getOrganisation() == null ? null : record.getOrganisation().getId();

        return new AuditRecordResponse(record.getId(), organisationId, record.getActor(), record.getAction(),
                record.getResourceType(), record.getResourceId(), record.getCorrelationId(), record.getDurationMs(),
                record.getResult(), record.getDetails(), record.getCreated());
    }
}
