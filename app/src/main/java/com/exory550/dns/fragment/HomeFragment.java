package com.exory550.dns.fragment;

import android.content.Intent;
import android.os.Bundle;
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

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_main, container, false);

        ((ImageView) view.findViewById(R.id.imageView_icon)).setImageResource(
                Daedalus.isDarkTheme() ? R.drawable.logo_light : R.drawable.logo_dark);

        view.findViewById(R.id.button_activate).setOnClickListener(v -> {
            if (DaedalusVpnService.isActivated()) {
                Daedalus.deactivateService(getActivity().getApplicationContext());
            } else {
                startActivity(new Intent(getActivity(), MainActivity.class)
                        .putExtra(MainActivity.LAUNCH_ACTION, MainActivity.LAUNCH_ACTION_ACTIVATE));
            }
        });

        view.findViewById(R.id.card_dns).setOnClickListener(v ->
                startActivity(new Intent(getActivity(), MainActivity.class)
                        .putExtra(MainActivity.LAUNCH_FRAGMENT, MainActivity.FRAGMENT_SETTINGS)));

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

        ImageButton button = view.findViewById(R.id.button_activate);
        button.setBackgroundResource(dark ? R.drawable.bg_power_dark : R.drawable.bg_power);
        button.setSelected(active);
        button.setContentDescription(getString(active ? R.string.cd_power_off : R.string.cd_power_on));

        TextView status = view.findViewById(R.id.textView_status);
        status.setText("\u25CF  " + getString(active ? R.string.home_status_on : R.string.home_status_off));
        status.setTextColor(active ? (dark ? 0xFF67E8F9 : 0xFF0E7490) : (dark ? 0xFFE2E8F0 : 0xFF334155));
        status.setBackgroundResource(active
                ? (dark ? R.drawable.bg_chip_on_dark : R.drawable.bg_chip_on)
                : (dark ? R.drawable.bg_chip_off_dark : R.drawable.bg_chip_off));
        ((TextView) view.findViewById(R.id.textView_hint))
                .setText(active ? R.string.home_hint_on : R.string.home_hint_off);

        float elevation = 1.5f * getResources().getDisplayMetrics().density;
        for (int id : new int[]{R.id.card_dns, R.id.card_info}) {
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

        boolean showInfo = active && !Daedalus.getPrefs().getBoolean("settings_use_system_dns", false);
        view.findViewById(R.id.card_info).setVisibility(showInfo ? View.VISIBLE : View.GONE);
        if (showInfo) {
            showInfo(view);
        }
    }

    private void showInfo(View view) {
        int method = ProviderPicker.getDnsQueryMethod();
        String[] names = {"UDP", "TCP", "DoT", "DoH", "DoH"};
        ((TextView) view.findViewById(R.id.textView_protocol)).setText(names[method]);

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
}
