package in.hotea.gatekeeper.management.entity;

/**
 * What a header rule does. The Postgres enum header_action also still contains SET,
 * but the API does not accept it.
 */
public enum HeaderAction {
    ADD,
    REMOVE
}
