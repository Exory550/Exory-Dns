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
import com.exory550.dns.server.DnsServerHelper;
import com.exory550.dns.service.DaedalusVpnService;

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
                Daedalus.isDarkTheme() ? R.drawable.logo_dark : R.drawable.logo_light);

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
        toolbar.setTitle(R.string.action_home);
        showState(DaedalusVpnService.isActivated());
    }

    public void showState(boolean active) {
        View view = getView();
        if (view == null) {
            return;
        }
        ImageButton button = view.findViewById(R.id.button_activate);
        button.setSelected(active);
        button.setContentDescription(getString(active
                ? R.string.button_text_deactivate : R.string.button_text_activate));

        TextView status = view.findViewById(R.id.textView_status);
        status.setText(active ? R.string.home_status_on : R.string.home_status_off);
        status.setTextColor(active ? 0xFF0EA5C6 : 0xFF8A90A6);
        ((TextView) view.findViewById(R.id.textView_hint))
                .setText(active ? R.string.home_hint_on : R.string.home_hint_off);

        ((TextView) view.findViewById(R.id.textView_primary)).setText(
                DnsServerHelper.getDescription(DnsServerHelper.getPrimary(), getContext()));
        ((TextView) view.findViewById(R.id.textView_secondary)).setText(
                DnsServerHelper.getDescription(DnsServerHelper.getSecondary(), getContext()));
    }
}
