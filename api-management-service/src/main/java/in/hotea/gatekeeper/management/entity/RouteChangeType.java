package in.hotea.gatekeeper.management.entity;

/** Why a route configuration version was recorded. Stored as text; guarded by a CHECK constraint (V11). */
public enum RouteChangeType {
    CREATED,
    UPDATED,
    /** The change switched the route from inactive to active. */
    ACTIVATED,
    /** The change switched the route from active to inactive. */
    DEACTIVATED,
    DELETED
}
