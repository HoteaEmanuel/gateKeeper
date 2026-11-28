package in.hotea.gatekeeper.management.entity;

/**
 * The kind of resource a control plane audit record refers to. Stored as text in
 * control_plane_audit_records.resource_type. Only add constants: renaming or removing one
 * would make existing audit rows unreadable.
 */
public enum AuditResourceType {
    ORGANISATION,
    TENANT_ADMIN,
    ROUTE,
    ROUTE_VERSION,
    HEADER_RULE
}
