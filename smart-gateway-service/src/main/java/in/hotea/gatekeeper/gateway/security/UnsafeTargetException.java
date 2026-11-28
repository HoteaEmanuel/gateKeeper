package in.hotea.gatekeeper.gateway.security;

/** A route target the gateway refuses to connect to. Map to 502 or 403 when proxying; never echo the address. */
public class UnsafeTargetException extends RuntimeException {
    public UnsafeTargetException(String message) {
        super(message);
    }
}
