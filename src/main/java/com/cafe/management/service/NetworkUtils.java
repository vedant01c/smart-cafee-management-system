package com.cafe.management.service;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;

public class NetworkUtils {

    private static String cachedIp = null;

    /**
     * Always returns the real LAN Wi-Fi/Ethernet IP of this machine,
     * ignoring loopback, APIPA (169.254.x.x), and virtual adapters.
     */
    public static String getLocalHostIp() {
        if (cachedIp != null) return cachedIp;

        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp() || iface.isVirtual()) continue;

                String ifaceName = iface.getDisplayName().toLowerCase();
                if (ifaceName.contains("virtual") || ifaceName.contains("vmware")
                        || ifaceName.contains("vethernet") || ifaceName.contains("bluetooth")
                        || ifaceName.contains("tunnel") || ifaceName.contains("loopback")) {
                    continue;
                }

                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        String ip = addr.getHostAddress();
                        if (!ip.startsWith("169.254") && !ip.startsWith("192.168.137")) {
                            cachedIp = ip;
                            System.out.println(">>> NetworkUtils: Resolved LAN IP = " + ip
                                    + " on interface: " + iface.getDisplayName());
                            return ip;
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println(">>> NetworkUtils: IP resolution failed: " + e.getMessage());
        }

        cachedIp = "127.0.0.1";
        return cachedIp;
    }

    public static String resolveBaseUrl(String scheme, String hostHeader, int serverPort) {
        return resolveBaseUrl(scheme, hostHeader, serverPort, "");
    }

    /**
     * Builds the base URL using the real LAN IP and Tomcat context path,
     * so QR codes always work on mobile devices on the local network.
     */
    public static String resolveBaseUrl(String scheme, String hostHeader, int serverPort, String contextPath) {
        String ip = getLocalHostIp();
        String ctx = (contextPath == null) ? "" : contextPath;
        return scheme + "://" + ip + ":" + serverPort + ctx;
    }
}
