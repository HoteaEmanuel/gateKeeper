package in.hotea.gatekeeper.gateway.security;

import org.junit.jupiter.api.Test;

import java.net.InetAddress;

import static org.junit.jupiter.api.Assertions.*;

class TargetAddressGuardTest {

    private static InetAddress ip(String literal) throws Exception {
        return InetAddress.getByName(literal);
    }

    @Test
    void internalAddressesAreBlocked() throws Exception {
        for (String literal : new String[]{"127.0.0.1", "127.1.2.3", "0.0.0.0", "10.0.0.1", "172.16.0.1",
                "172.31.255.255", "192.168.1.1", "169.254.169.254", "100.64.0.1", "224.0.0.1", "255.255.255.255",
                "::1", "::", "fe80::1", "fc00::1", "fd12:3456::1", "::ffff:127.0.0.1", "::ffff:10.0.0.1",
                "64:ff9b::a00:1", "::7f00:1", "2002:7f00:1::", "2001::1", "2001:db8::1"}) {
            assertTrue(TargetAddressGuard.isInternal(ip(literal)), literal + " should be blocked");
        }
    }

    @Test
    void publicAddressesAreAllowed() throws Exception {
        for (String literal : new String[]{"8.8.8.8", "1.1.1.1", "93.184.216.34", "172.32.0.1", "100.128.0.1",
                "2606:4700:4700::1111", "2a00:1450:4001::1"}) {
            assertFalse(TargetAddressGuard.isInternal(ip(literal)), literal + " should be allowed");
        }
    }

    @Test
    void resolveSafeRejectsInternalHostsUnlessPrivateTargetsAreAllowed() {
        TargetAddressGuard strict = new TargetAddressGuard(false);
        for (String host : new String[]{"localhost", "127.0.0.1", "169.254.169.254", "[::1]", "10.1.2.3"}) {
            assertThrows(UnsafeTargetException.class, () -> strict.resolveSafe(host), host);
        }
        assertEquals("8.8.8.8", strict.resolveSafe("8.8.8.8").getHostAddress());
        assertDoesNotThrow(() -> new TargetAddressGuard(true).resolveSafe("localhost"));
    }
}
