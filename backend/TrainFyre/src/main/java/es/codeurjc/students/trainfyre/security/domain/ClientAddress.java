package es.codeurjc.students.trainfyre.security.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.HexFormat;

/**
 * The network that a request comes from. For IPv6 it is its first 64 bits, the part that a provider gives to each
 * customer, who can change the rest at will.
 *
 * @param network what tells this network from others
 * @param identifiable whether the address tells who asks. The ones that are not public, such as those of the internal
 *         network of the containers, can hide any number of clients.
 */
@ValueObject
public record ClientAddress(String network, boolean identifiable) {

    private static final int NETWORK_BYTES = 8;
    /** The first seven bits of the private addresses of IPv6, fc00::/7, which Java does not recognise. */
    private static final int UNIQUE_LOCAL_MASK = 0xfe;
    private static final int UNIQUE_LOCAL = 0xfc;

    /**
     * @throws IllegalArgumentException if {@code address} is not an IP address
     */
    public static ClientAddress of(String address) {
        InetAddress ip = InetAddress.ofLiteral(address);

        return new ClientAddress(networkOf(ip), isPublic(ip));
    }

    private static String networkOf(InetAddress ip) {
        if (!(ip instanceof Inet6Address)) return ip.getHostAddress();

        return HexFormat.of().formatHex(Arrays.copyOf(ip.getAddress(), NETWORK_BYTES));
    }

    private static boolean isPublic(InetAddress ip) {
        boolean uniqueLocal = ip instanceof Inet6Address && (ip.getAddress()[0] & UNIQUE_LOCAL_MASK) == UNIQUE_LOCAL;

        return !uniqueLocal && !ip.isSiteLocalAddress() && !ip.isLoopbackAddress() && !ip.isLinkLocalAddress();
    }
}
