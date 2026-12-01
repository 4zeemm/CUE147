package service;

/**
 * Decides whether a computer is inside the club, from the address the database server sees for it
 * (no Swing, no database, so it is easy to test).
 *
 * How the club is set up (see README, "Using CUE 147 from home"):
 *   - the database runs on a computer AT the club;
 *   - club computers connect over the club's own network: addresses like 192.168.1.25 (private addresses);
 *   - the owner and partners connect from home through Tailscale: addresses 100.64.x.x to 100.127.x.x
 *     (IPv6: fd7a:115c:a1e0:...).
 * So: private address or the server itself = at the club. Tailscale or internet address = not at the club.
 */
public final class ClubNetwork {
    private ClubNetwork() { }

    public static boolean isClubAddress(String host) {
        if (host == null || host.isBlank()) return false;
        String h = host.trim().toLowerCase();
        if (h.startsWith("[") && h.endsWith("]")) h = h.substring(1, h.length() - 1);
        if (h.equals("localhost") || h.equals("::1")) return true;        // the club server itself
        if (h.startsWith("::ffff:")) h = h.substring(7);                   // an IPv4 address written as IPv6

        int[] ip = ipv4(h);
        if (ip != null) {
            if (ip[0] == 127) return true;                                  // the server itself
            if (ip[0] == 10) return true;                                   // 10.x.x.x
            if (ip[0] == 172 && ip[1] >= 16 && ip[1] <= 31) return true;    // 172.16.x.x - 172.31.x.x
            if (ip[0] == 192 && ip[1] == 168) return true;                  // 192.168.x.x (most club routers)
            if (ip[0] == 169 && ip[1] == 254) return true;                  // a direct cable between two computers
            return false;                                                   // Tailscale (100.64-127.x.x) or the internet
        }
        if (h.contains(":")) {                                              // IPv6
            if (h.startsWith("fd7a:115c:a1e0")) return false;               // Tailscale
            return h.startsWith("fe80") || h.startsWith("fc") || h.startsWith("fd");   // the club's own network
        }
        // a computer name (MySQL looked up the name): Tailscale names end with .ts.net
        return !h.endsWith(".ts.net") && !h.contains(".ts.net.");
    }

    /** The four numbers of an IPv4 address like 192.168.1.25, or null if it is not one. */
    private static int[] ipv4(String text) {
        String[] parts = text.split("\\.");
        if (parts.length != 4) return null;
        int[] ip = new int[4];
        try {
            for (int i = 0; i < 4; i++) {
                ip[i] = Integer.parseInt(parts[i]);
                if (ip[i] < 0 || ip[i] > 255) return null;
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return ip;
    }
}
