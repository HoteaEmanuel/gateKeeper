package in.hotea.gatekeeper.gateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * SSRF guard for the connection the gateway makes to a route's target. Call {@link #resolveSafe} for every
 * outgoing request and connect to the returned address, not to the host name: resolving once and connecting
 * to that same address closes the DNS-rebinding gap between "check" and "connect". Do not follow redirects
 * without running the redirect target through this guard as well.
 */
@Component
public class TargetAddressGuard {

    private final boolean allowPrivateTargets;

    /** Set gateway.targets.allow-private=true only for local development against local backends. */
    public TargetAddressGuard(@Value("${gateway.targets.allow-private:false}") boolean allowPrivateTargets) {
        this.allowPrivateTargets = allowPrivateTargets;
    }

    /**
     * Resolves the host and returns the address to connect to.
     *
     * @throws UnsafeTargetException if the host cannot be resolved or any address it resolves to is internal
     */
    public InetAddress resolveSafe(String host) {
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            throw new UnsafeTargetException("Target host cannot be resolved");
        }

        if (!allowPrivateTargets) {
            for (InetAddress address : addresses) {
                if (isInternal(address)) {
                    throw new UnsafeTargetException("Target resolves to a loopback, private or link-local address");
                }
            }
        }
        return addresses[0];
    }

    /**
     * True for every address a tenant must never be able to reach through the gateway: loopback, private
     * (RFC 1918), link-local (this includes the cloud metadata address 169.254.169.254), carrier-grade NAT,
     * unique-local IPv6, multicast, "this network" and reserved ranges.
     */
    static boolean isInternal(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return true;
        }
        byte[] b = address.getAddress();
        if (b.length == 4) {
            int first = b[0] & 0xff;
            int second = b[1] & 0xff;
            return first == 0                                        // 0.0.0.0/8
                    || (first == 100 && second >= 64 && second <= 127) // 100.64.0.0/10 carrier-grade NAT
                    || (first == 192 && second == 0 && (b[2] & 0xff) == 0) // 192.0.0.0/24
                    || first >= 240;                                  // reserved and broadcast
        }
        return (b[0] & 0xfe) == 0xfc;                                  // fc00::/7 unique-local IPv6
    }
}
