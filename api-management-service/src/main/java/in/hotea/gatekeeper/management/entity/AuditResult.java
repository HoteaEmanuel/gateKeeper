package in.hotea.gatekeeper.management.entity;

/**
 * Outcome of an audited operation. Stored as text in control_plane_audit_records.result.
 * Only add constants: renaming or removing one would make existing audit rows unreadable.
 */
public enum AuditResult {
    SUCCESS,
    FAILURE,
    DENIED
}
