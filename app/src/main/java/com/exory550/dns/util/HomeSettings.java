package com.exory550.dns.util;

import android.content.SharedPreferences;
import com.exory550.dns.Daedalus;
import com.exory550.dns.provider.ProviderPicker;
import com.exory550.dns.server.DnsServerHelper;

/** The preference changes made from the home screen. */
public final class HomeSettings {
    private HomeSettings() {
    }

    /** The query method only takes effect in advanced mode; otherwise Android sends plain DNS. */
    public static int method() {
        return Daedalus.getPrefs().getBoolean("settings_advanced_switch", false)
                ? ProviderPicker.getDnsQueryMethod() : ProviderPicker.DNS_QUERY_METHOD_UDP;
    }

    private static int primary() {
        return Integer.parseInt(DnsServerHelper.getPrimary());
    }

    private static int secondary() {
        return Integer.parseInt(DnsServerHelper.getSecondary());
    }

    public static void setServers(int primary, int secondary) {
        Daedalus.getPrefs().edit()
                .putString("primary_server", String.valueOf(primary))
                .putString("secondary_server", String.valueOf(secondary))
                .apply();
    }

    private static boolean matches(int id, boolean doh) {
        return DnsServerHelper.getServerById(String.valueOf(id)).getAddress().contains("/") == doh;
    }

    /** Returns false if a custom server cannot be used with this protocol. */
    public static boolean setMethod(int method) {
        boolean doh = method >= ProviderPicker.DNS_QUERY_METHOD_HTTPS_IETF;
        int primary = ServerChoice.convert(primary(), doh, false);
        int secondary = ServerChoice.convert(secondary(), doh, true);
        if (!matches(primary, doh) || !matches(secondary, doh)) {
            return false;
        }
        SharedPreferences.Editor editor = Daedalus.getPrefs().edit()
                .putString("settings_dns_query_method", String.valueOf(method));
        if (method != ProviderPicker.DNS_QUERY_METHOD_UDP) {
            editor.putBoolean("settings_advanced_switch", true);
        }
        editor.apply();
        setServers(primary, secondary);
        return true;
    }

    public static boolean isAdBlocking() {
        return ServerChoice.family(primary()) == ServerChoice.ADGUARD;
    }

    public static void setAdBlocking(boolean on) {
        boolean doh = method() >= ProviderPicker.DNS_QUERY_METHOD_HTTPS_IETF;
        int primary;
        int secondary;
        if (on) {
            Daedalus.getPrefs().edit()
                    .putInt("adblock_previous_primary", primary())
                    .putInt("adblock_previous_secondary", secondary())
                    .apply();
            primary = ServerChoice.ADGUARD * 2;
            secondary = primary + 1;
        } else {
            primary = Daedalus.getPrefs().getInt("adblock_previous_primary", 0);
            secondary = Daedalus.getPrefs().getInt("adblock_previous_secondary", 1);
        }
        primary = ServerChoice.convert(primary, doh, false);
        secondary = ServerChoice.convert(secondary, doh, true);
        // A saved custom server may no longer fit the current protocol
        if (!matches(primary, doh) || !matches(secondary, doh)) {
            primary = ServerChoice.convert(0, doh, false);
            secondary = ServerChoice.convert(1, doh, true);
        }
        setServers(primary, secondary);
    }
}
