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
     * IPv6 outside global unicast (including NAT64 and 6to4), multicast, "this network" and reserved ranges.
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
        // IPv6: allow only global unicast (2000::/3). That rejects unique-local (fc00::/7), NAT64 (64:ff9b::/96),
        // IPv4-compatible (::/96) and every other prefix that can carry an internal IPv4 address.
        boolean globalUnicast = (b[0] & 0xe0) == 0x20;
        boolean sixToFour = b[0] == 0x20 && b[1] == 0x02;                          // 2002::/16 embeds an IPv4 address
        boolean teredo = b[0] == 0x20 && b[1] == 0x01 && b[2] == 0 && b[3] == 0;   // 2001::/32 tunnelled IPv4
        boolean documentation = b[0] == 0x20 && b[1] == 0x01 && b[2] == 0x0d && (b[3] & 0xff) == 0xb8; // 2001:db8::/32
        return !globalUnicast || sixToFour || teredo || documentation;
    }
}
