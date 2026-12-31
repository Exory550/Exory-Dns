package com.exory550.dns.fragment;

import android.content.Context;
import android.content.Intent;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import android.widget.Toast;
import com.exory550.dns.util.HomeSettings;
import com.exory550.dns.util.ServerChoice;
import com.exory550.dns.util.ServerDialog;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import com.exory550.dns.util.Stats;
import java.text.DateFormat;
import java.util.Date;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import com.exory550.dns.Daedalus;
import com.exory550.dns.R;
import com.exory550.dns.activity.MainActivity;
import com.exory550.dns.provider.ProviderPicker;
import com.exory550.dns.server.AbstractDnsServer;
import com.exory550.dns.server.DnsServerHelper;
import com.exory550.dns.service.DaedalusVpnService;
import com.exory550.dns.util.Latency;

/**
 * Daedalus Project
 *
 * @author iTX Technologies
 * @link https://itxtech.org
 * <p>
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * <p>
 * Modified for Exory-Dns, 2026.
 */
public class HomeFragment extends ToolbarFragment {

    private final Handler ticker = new Handler(Looper.getMainLooper());
    private boolean shownActive;
    private long shownPause;
    private boolean shownStandby;

    /** Keeps the counters current and notices a pause starting or ending. */
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            View view = getView();
            if (view == null) {
                return;
            }
            if (shownActive != DaedalusVpnService.isActivated()
                    || shownPause != DaedalusVpnService.getPausedUntil()
                    || shownStandby != DaedalusVpnService.isStandby()) {
                showState(DaedalusVpnService.isActivated());
            } else {
                showStats(view);
            }
            ticker.postDelayed(this, 1000);
        }
    };

    @Override
    public void onResume() {
        super.onResume();
        showState(DaedalusVpnService.isActivated());
        ticker.postDelayed(tick, 1000);
    }

    @Override
    public void onPause() {
        super.onPause();
        ticker.removeCallbacks(tick);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_main, container, false);

        ((ImageView) view.findViewById(R.id.imageView_icon)).setImageResource(
                Daedalus.isDarkTheme() ? R.drawable.logo_light : R.drawable.logo_dark);

        view.findViewById(R.id.button_activate).setOnClickListener(v -> {
            if (DaedalusVpnService.isActivated() || DaedalusVpnService.isStandby()) {
                Daedalus.deactivateService(getActivity().getApplicationContext());
                showState(false);
            } else {
                startActivity(new Intent(getActivity(), MainActivity.class)
                        .putExtra(MainActivity.LAUNCH_ACTION, MainActivity.LAUNCH_ACTION_ACTIVATE));
            }
        });

        view.findViewById(R.id.button_pause).setOnClickListener(v -> {
            if (DaedalusVpnService.isActivated()) {
                choosePause();
            } else {
                Daedalus.deactivateService(getActivity().getApplicationContext());
            }
        });

        view.findViewById(R.id.card_dns).setOnClickListener(v -> {
            if (Daedalus.getPrefs().getBoolean("settings_use_system_dns", false)) {
                startActivity(new Intent(getActivity(), MainActivity.class)
                        .putExtra(MainActivity.LAUNCH_FRAGMENT, MainActivity.FRAGMENT_SETTINGS));
            } else {
                ServerDialog.show(getActivity(), this::applyChange);
            }
        });
        view.findViewById(R.id.cell_protocol).setOnClickListener(v -> chooseProtocol());
        view.findViewById(R.id.button_fastest).setOnClickListener(v -> findFastest());
        view.findViewById(R.id.switch_adblock).setOnClickListener(v -> {
            HomeSettings.setAdBlocking(((SwitchCompat) v).isChecked());
            applyChange();
        });

        return view;
    }

    @Override
    public void checkStatus() {
        menu.findItem(R.id.nav_home).setChecked(true);
        toolbar.setTitle(R.string.app_name);
        showState(DaedalusVpnService.isActivated());
    }

    public void showState(boolean active) {
        View view = getView();
        if (view == null) {
            return;
        }
        boolean dark = Daedalus.isDarkTheme();
        long pausedUntil = active ? 0 : DaedalusVpnService.getPausedUntil();
        shownActive = DaedalusVpnService.isActivated();
        shownPause = DaedalusVpnService.getPausedUntil();
        shownStandby = DaedalusVpnService.isStandby();
        boolean waiting = !active && shownStandby;

        ImageButton button = view.findViewById(R.id.button_activate);
        button.setBackgroundResource(dark ? R.drawable.bg_power_dark : R.drawable.bg_power);
        button.setSelected(active);
        button.setContentDescription(getString(active ? R.string.cd_power_off : R.string.cd_power_on));

        TextView status = view.findViewById(R.id.textView_status);
        String label = pausedUntil != 0
                ? getString(R.string.home_status_paused,
                        DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(pausedUntil)))
                : getString(active ? R.string.home_status_on
                        : waiting ? R.string.home_status_standby : R.string.home_status_off);
        status.setText("\u25CF  " + label);
        status.setTextColor(active ? (dark ? 0xFF67E8F9 : 0xFF0E7490) : (dark ? 0xFFE2E8F0 : 0xFF334155));
        status.setBackgroundResource(active
                ? (dark ? R.drawable.bg_chip_on_dark : R.drawable.bg_chip_on)
                : (dark ? R.drawable.bg_chip_off_dark : R.drawable.bg_chip_off));
        ((TextView) view.findViewById(R.id.textView_hint))
                .setText(active ? R.string.home_hint_on
                        : pausedUntil != 0 ? R.string.home_hint_paused
                        : waiting ? R.string.home_hint_on : R.string.home_hint_off);

        Button pause = view.findViewById(R.id.button_pause);
        pause.setVisibility(active || pausedUntil != 0 ? View.VISIBLE : View.GONE);
        pause.setText(active ? R.string.button_pause : R.string.button_text_deactivate);

        float elevation = 1.5f * getResources().getDisplayMetrics().density;
        for (int id : new int[]{R.id.card_dns, R.id.card_info, R.id.card_stats, R.id.card_tools}) {
            View card = view.findViewById(id);
            int padding = card.getPaddingLeft();
            card.setBackgroundResource(dark ? R.drawable.bg_card_dark : R.drawable.bg_card);
            card.setPadding(padding, padding, padding, padding);
            card.setElevation(elevation);
        }

        ((TextView) view.findViewById(R.id.textView_primary)).setText(
                DnsServerHelper.getDescription(DnsServerHelper.getPrimary(), getContext()));
        ((TextView) view.findViewById(R.id.textView_secondary)).setText(
                DnsServerHelper.getDescription(DnsServerHelper.getSecondary(), getContext()));

        boolean systemDns = Daedalus.getPrefs().getBoolean("settings_use_system_dns", false);
        view.findViewById(R.id.card_info).setVisibility(systemDns ? View.GONE : View.VISIBLE);
        view.findViewById(R.id.card_tools).setVisibility(systemDns ? View.GONE : View.VISIBLE);
        ((SwitchCompat) view.findViewById(R.id.switch_adblock)).setChecked(HomeSettings.isAdBlocking());
        if (!systemDns) {
            showInfo(view);
        }
        showStats(view);
    }

    private void showStats(View view) {
        ((TextView) view.findViewById(R.id.textView_stats))
                .setText(getString(R.string.stats_value, Stats.getQueries(), Stats.getBlocked()));
        view.findViewById(R.id.textView_stats_hint).setVisibility(
                Daedalus.getPrefs().getBoolean("settings_advanced_switch", false) ? View.GONE : View.VISIBLE);
    }

    private void choosePause() {
        int[] minutes = {5, 15};
        String[] labels = {getString(R.string.pause_minutes, 5), getString(R.string.pause_minutes, 15)};
        new AlertDialog.Builder(getActivity())
                .setTitle(R.string.button_pause)
                .setItems(labels, (dialog, which) -> {
                    if (getActivity() != null) {
                        Daedalus.pauseService(getActivity().getApplicationContext(), minutes[which]);
                    }
                })
                .show();
    }

    private void showInfo(View view) {
        int method = HomeSettings.method();
        String[] names = {"UDP", "TCP", "DoT", "DoH", "DoH"};
        ((TextView) view.findViewById(R.id.textView_protocol)).setText(names[method] + "  \u25BE");

        TextView latency = view.findViewById(R.id.textView_latency);
        latency.setText("\u2026");
        AbstractDnsServer server = DnsServerHelper.getServerById(DnsServerHelper.getPrimary());
        String address = server.getAddress();
        int port = server.getPort();
        new Thread(() -> {
            long millis = Latency.measure(method, address, port);
            latency.post(() -> latency.setText(millis < 0 ? "\u2013" : millis + " ms"));
        }).start();
    }

    /** Shows the new settings, restarting the service first if it is running. */
    private void applyChange() {
        View view = getView();
        if (view == null) {
            return;
        }
        if (!DaedalusVpnService.isActivated()) {
            showState(false);
            return;
        }
        Context context = view.getContext().getApplicationContext();
        Daedalus.deactivateService(context);
        view.postDelayed(() -> {
            Daedalus.activateService(context);
            showState(true);
        }, 600);
    }

    private void chooseProtocol() {
        int[] methods = {ProviderPicker.DNS_QUERY_METHOD_UDP, ProviderPicker.DNS_QUERY_METHOD_TCP,
                ProviderPicker.DNS_QUERY_METHOD_TLS, ProviderPicker.DNS_QUERY_METHOD_HTTPS_IETF};
        String[] labels = {getString(R.string.protocol_udp), getString(R.string.protocol_tcp),
                getString(R.string.protocol_dot), getString(R.string.protocol_doh)};
        new AlertDialog.Builder(getActivity())
                .setTitle(R.string.home_protocol)
                .setSingleChoiceItems(labels, Math.min(HomeSettings.method(), 3), (dialog, which) -> {
                    dialog.dismiss();
                    if (HomeSettings.setMethod(methods[which])) {
                        applyChange();
                    } else {
                        Toast.makeText(getContext(), R.string.protocol_custom_server, Toast.LENGTH_LONG).show();
                    }
                })
                .show();
    }

    private void findFastest() {
        if (HomeSettings.isAdBlocking()) {
            Toast.makeText(getContext(), R.string.fastest_adblock, Toast.LENGTH_LONG).show();
            return;
        }
        View view = getView();
        int method = HomeSettings.method();
        boolean doh = method >= ProviderPicker.DNS_QUERY_METHOD_HTTPS_IETF;

        // Cloudflare, Google and Quad9; AdGuard filters content, so it is never picked here
        List<Integer> ids = new ArrayList<>();
        for (int family = 0; family < ServerChoice.ADGUARD; family++) {
            ids.add(ServerChoice.convert(family * 2, doh, false));
            if (!doh) {
                ids.add(family * 2 + 1);
            }
        }

        View button = view.findViewById(R.id.button_fastest);
        button.setEnabled(false);
        ((TextView) button).setText(R.string.fastest_testing);

        new Thread(() -> {
            List<long[]> results = Collections.synchronizedList(new ArrayList<>());
            List<Thread> threads = new ArrayList<>();
            for (int id : ids) {
                AbstractDnsServer server = DnsServerHelper.getServerById(String.valueOf(id));
                Thread thread = new Thread(() -> {
                    long best = -1;
                    for (int i = 0; i < 3; i++) {
                        long millis = Latency.measure(method, server.getAddress(), server.getPort());
                        if (millis >= 0 && (best < 0 || millis < best)) {
                            best = millis;
                        }
                    }
                    if (best >= 0) {
                        results.add(new long[]{best, id});
                    }
                });
                threads.add(thread);
                thread.start();
            }
            try {
                for (Thread thread : threads) {
                    thread.join();
                }
            } catch (InterruptedException e) {
                return;
            }
            Collections.sort(results, (a, b) -> Long.compare(a[0], b[0]));
            view.post(() -> showFastest(results, doh));
        }).start();
    }

    private void showFastest(List<long[]> results, boolean doh) {
        View view = getView();
        if (view == null || !isAdded()) {
            return;
        }
        TextView button = view.findViewById(R.id.button_fastest);
        button.setEnabled(true);
        button.setText(R.string.fastest_find);
        if (results.isEmpty()) {
            Toast.makeText(getContext(), R.string.fastest_failed, Toast.LENGTH_LONG).show();
            return;
        }

        StringBuilder message = new StringBuilder();
        for (long[] result : results) {
            message.append(result[0]).append(" ms   ")
                    .append(DnsServerHelper.getDescription(String.valueOf(result[1]), getContext()))
                    .append('\n');
        }
        int best = (int) results.get(0)[1];
        // IP servers come in pairs; for DoH the runner-up is the backup
        int backup = doh ? (int) results.get(results.size() > 1 ? 1 : 0)[1] : best ^ 1;
        new AlertDialog.Builder(getActivity())
                .setTitle(R.string.fastest_result)
                .setMessage(message.toString().trim())
                .setPositiveButton(R.string.fastest_use, (dialog, which) -> {
                    HomeSettings.setServers(best, backup);
                    applyChange();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
