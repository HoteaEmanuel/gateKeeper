package in.hotea.gatekeeper.management.entity;

/**
 * The operation performed on a resource. Stored as text in control_plane_audit_records.action.
 * Only add constants: renaming or removing one would make existing audit rows unreadable.
 */
public enum AuditAction {
    CREATE,
    UPDATE,
    DELETE,
    ROLLBACK,
    ACTIVATE,
    DEACTIVATE,
    SUSPEND,
    APPROVE
}
