package com.exory550.dns.util;

import android.content.Context;
import androidx.appcompat.app.AlertDialog;
import com.exory550.dns.Daedalus;
import com.exory550.dns.R;
import com.exory550.dns.provider.ProviderPicker;
import com.exory550.dns.server.CustomDnsServer;
import com.exory550.dns.server.DnsServerHelper;

import java.util.ArrayList;
import java.util.List;

/** One choice per provider; the backup server follows from it. */
public final class ServerDialog {
    private ServerDialog() {
    }

    public static void show(Context context, Runnable onChanged) {
        boolean doh = HomeSettings.method() >= ProviderPicker.DNS_QUERY_METHOD_HTTPS_IETF;
        int current = Integer.parseInt(DnsServerHelper.getPrimary());
        int[] plainNames = {R.string.provider_cloudflare, R.string.provider_google,
                R.string.provider_quad9, R.string.provider_adguard};

        List<Integer> ids = new ArrayList<>();
        List<String> names = new ArrayList<>();
        int checked = -1;
        for (int family = 0; family <= ServerChoice.ADGUARD; family++) {
            int id = ServerChoice.convert(family * 2, doh, false);
            ids.add(id);
            names.add(doh ? DnsServerHelper.getDescription(String.valueOf(id), context)
                    : context.getString(plainNames[family]));
            if (ServerChoice.family(current) == family) {
                checked = family;
            }
        }
        for (CustomDnsServer server : Daedalus.configurations.getCustomDNSServers()) {
            if (server.getAddress().contains("/") == doh) {
                if (server.getId().equals(String.valueOf(current))) {
                    checked = ids.size();
                }
                ids.add(Integer.parseInt(server.getId()));
                names.add(server.getName());
            }
        }

        new AlertDialog.Builder(context)
                .setTitle(R.string.settings_server_choice)
                .setSingleChoiceItems(names.toArray(new String[0]), checked, (dialog, which) -> {
                    int id = ids.get(which);
                    int family = ServerChoice.family(id);
                    if (family == ServerChoice.ADGUARD && !HomeSettings.isAdBlocking()) {
                        HomeSettings.setAdBlocking(true);
                    } else {
                        HomeSettings.setServers(id,
                                family < 0 ? id : ServerChoice.convert(family * 2 + 1, doh, true));
                    }
                    dialog.dismiss();
                    onChanged.run();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
