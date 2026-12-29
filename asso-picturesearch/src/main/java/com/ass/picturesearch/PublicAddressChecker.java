package com.ass.picturesearch;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import org.springframework.stereotype.Component;

/**
 * Tells the internet from the arcade's own network. The addresses of pictures come from strangers' web pages: without
 * this, one could make the server call the router, the database or another device in the house.
 */
@Component
public class PublicAddressChecker {

    /**
     * Whether this is a web address whose host is on the internet. A host with several addresses needs all of them to be.
     * Java remembers the lookup for 30 seconds, so the request right after this goes to an address that was checked.
     */
    public boolean isPublic(URI uri) {
        if (uri.getHost() == null || !("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))) {
            return false;
        }
        try {
            for (InetAddress inetAddress : InetAddress.getAllByName(uri.getHost())) {
                if (!isPublic(inetAddress)) {
                    return false;
                }
            }
            return true;
        } catch (UnknownHostException e) {
            return false;
        }
    }

    private static boolean isPublic(InetAddress inetAddress) {
        byte[] bytes = inetAddress.getAddress();
        int first = bytes[0] & 0xFF;
        int second = bytes[1] & 0xFF;
        // Java has no name for these: fc00::/7 is IPv6's home network, 100.64.0.0/10 is shared by providers and VPNs,
        // and 0.0.0.0/8 means "this computer".
        boolean otherPrivate = inetAddress instanceof Inet6Address
                ? (first & 0xFE) == 0xFC
                : first == 0 || (first == 100 && (second & 0xC0) == 64);
        return !(otherPrivate
                || inetAddress.isAnyLocalAddress()
                || inetAddress.isLoopbackAddress()
                || inetAddress.isLinkLocalAddress()
                || inetAddress.isSiteLocalAddress()
                || inetAddress.isMulticastAddress());
    }
}
