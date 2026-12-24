package com.exory550.dns.util;

/** Maps built-in server ids between providers and between plain (IP) and DoH addresses. */
public final class ServerChoice {
    /** 0 Cloudflare, 1 Google, 2 Quad9, 3 AdGuard */
    public static final int ADGUARD = 3;

    private ServerChoice() {
    }

    /** Provider of a built-in server, or -1 for a custom one. */
    public static int family(int id) {
        if (id >= 0 && id < 8) {
            return id / 2;
        }
        if (id >= 8 && id < 12) {
            return id - 8;
        }
        return id == 12 ? 1 : -1;
    }

    /** The same provider in the requested form; custom servers are left alone. */
    public static int convert(int id, boolean doh, boolean secondary) {
        int family = family(id);
        if (family < 0) {
            return id;
        }
        return doh ? 8 + family : family * 2 + (secondary ? 1 : 0);
    }
}
