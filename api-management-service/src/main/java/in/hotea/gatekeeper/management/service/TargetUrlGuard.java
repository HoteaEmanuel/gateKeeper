package in.hotea.gatekeeper.management.service;

import in.hotea.gatekeeper.management.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * SSRF guard for route targets: a tenant must not be able to point a route at the gateway's own network
 * (localhost, private ranges, the cloud metadata service). The host is resolved and every address it
 * resolves to is checked, because a hostname can point at an internal address.
 * <p>
 * This is a first line of defence only: DNS can change after this check, so the gateway must check the
 * address again when it connects.
 */
@Component
public class TargetUrlGuard {

    private final boolean allowPrivateTargets;

    /** Set gatekeeper.targets.allow-private=true only for local development against local backends. */
    public TargetUrlGuard(@Value("${gatekeeper.targets.allow-private:false}") boolean allowPrivateTargets) {
        this.allowPrivateTargets = allowPrivateTargets;
    }

    public void assertAllowed(String host) {
        if (allowPrivateTargets) {
            return;
        }

        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            // Fail closed: a host that cannot be resolved cannot be verified, and the gateway's connect-time
            // check is not something to rely on for it. Register the route once the target resolves.
            throw new ApiException(HttpStatus.BAD_REQUEST, "targetBaseUrl host cannot be resolved");
        }

        for (InetAddress address : addresses) {
            if (isInternal(address)) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "targetBaseUrl must not point to a loopback, private or link-local address");
            }
        }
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
