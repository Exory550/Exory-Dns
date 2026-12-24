package com.exory550.dns.fragment;

import android.content.Intent;
import android.text.InputType;
import android.widget.Toast;
import java.text.NumberFormat;
import android.os.Bundle;
import androidx.preference.*;
import com.exory550.dns.Daedalus;
import com.exory550.dns.R;
import com.exory550.dns.activity.AppFilterActivity;
import com.exory550.dns.activity.MainActivity;
import com.exory550.dns.server.DnsServerHelper;

import java.util.ArrayList;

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
 */
public class GlobalConfigFragment extends PreferenceFragmentCompat {

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        Daedalus.getPrefs().edit()
                .putString("primary_server", DnsServerHelper.getPrimary())
                .putString("secondary_server", DnsServerHelper.getSecondary())
                .apply();

        addPreferencesFromResource(R.xml.perf_settings);

        Preference server = findPreference("settings_server_choice");
        server.setSummary(DnsServerHelper.getDescription(DnsServerHelper.getPrimary(), getActivity()));
        server.setOnPreferenceClickListener(preference -> {
            com.exory550.dns.util.ServerDialog.show(getActivity(), () -> preference.setSummary(
                    DnsServerHelper.getDescription(DnsServerHelper.getPrimary(), getActivity())));
            return true;
        });

        findPreference("dns_test_servers").setSummary(R.string.settings_dns_test_servers_summary);

        EditTextPreference logSize = findPreference("settings_log_size");
        logSize.setSummary(lines(logSize.getText()));
        logSize.setOnBindEditTextListener(input -> input.setInputType(InputType.TYPE_CLASS_NUMBER));
        logSize.setOnPreferenceChangeListener((preference, newValue) -> {
            preference.setSummary(lines((String) newValue));
            return true;
        });

        ListPreference queryMethod = findPreference("settings_dns_query_method");
        queryMethod.setOnPreferenceChangeListener((preference, value) -> {
            if (!com.exory550.dns.util.HomeSettings.setMethod(Integer.parseInt((String) value))) {
                Toast.makeText(getActivity(), R.string.protocol_custom_server, Toast.LENGTH_LONG).show();
                return false;
            }
            preference.setSummary(queryMethod.getEntries()[Integer.parseInt((String) value)]);
            return true;
        });

        ListPreference language = findPreference("settings_language");
        language.setSummary(language.getEntry() != null ? language.getEntry() : getString(R.string.language_system));
        language.setOnPreferenceChangeListener((preference, value) -> {
            Daedalus.getPrefs().edit().putString("settings_language", (String) value).commit();
            com.exory550.dns.util.Locales.update(Daedalus.getInstance());
            getActivity().startActivity(new Intent(Daedalus.getInstance(), MainActivity.class)
                    .putExtra(MainActivity.LAUNCH_FRAGMENT, MainActivity.FRAGMENT_SETTINGS)
                    .putExtra(MainActivity.LAUNCH_NEED_RECREATE, true));
            return true;
        });

        SwitchPreference darkTheme = findPreference("settings_dark_theme");
        darkTheme.setOnPreferenceChangeListener((preference, o) -> {
            getActivity().startActivity(new Intent(Daedalus.getInstance(), MainActivity.class)
                    .putExtra(MainActivity.LAUNCH_FRAGMENT, MainActivity.FRAGMENT_SETTINGS)
                    .putExtra(MainActivity.LAUNCH_NEED_RECREATE, true));
            return true;
        });

        SwitchPreference advanced = findPreference("settings_advanced_switch");
        advanced.setOnPreferenceChangeListener((preference, newValue) -> {
            updateOptions((boolean) newValue, "settings_advanced");
            if (!(boolean) newValue && com.exory550.dns.util.HomeSettings.setMethod(0)) {
                ((ListPreference) findPreference("settings_dns_query_method")).setValue("0");
            }
            showQueryMethod((boolean) newValue);
            return true;
        });

        SwitchPreference appFilter = findPreference("settings_app_filter_switch");
        appFilter.setOnPreferenceChangeListener((p, w) -> {
            updateOptions((boolean) w, "settings_app_filter");
            return true;
        });

        findPreference("settings_app_filter_list").setOnPreferenceClickListener(preference -> {
            startActivity(new Intent(getActivity(), AppFilterActivity.class));
            return false;
        });

        findPreference("settings_check_update").setOnPreferenceClickListener(preference -> {
            Daedalus.openUri("https://github.com/Exory550/Exory-Dns/releases");
            return false;
        });

        findPreference("settings_issue_tracker").setOnPreferenceClickListener(preference -> {
            Daedalus.openUri("https://github.com/Exory550/Exory-Dns/issues");
            return false;
        });

        findPreference("settings_manual").setOnPreferenceClickListener(preference -> {
            Daedalus.openUri("https://github.com/Exory550/Exory-Dns#readme");
            return false;
        });

        findPreference("settings_privacy_policy").setOnPreferenceClickListener(preference -> {
            Daedalus.openUri("https://github.com/Exory550/Exory-Dns#readme");
            return false;
        });

        updateOptions(advanced.isChecked(), "settings_advanced");
        updateOptions(appFilter.isChecked(), "settings_app_filter");
        showQueryMethod(advanced.isChecked());
    }

    private String lines(String value) {
        try {
            value = NumberFormat.getIntegerInstance(getResources().getConfiguration().locale)
                    .format(Long.parseLong(value));
        } catch (Exception ignored) {
        }
        return getString(R.string.log_size_lines, value);
    }

    private void showQueryMethod(boolean advanced) {
        ListPreference method = findPreference("settings_dns_query_method");
        if (advanced && method.getEntry() != null) {
            method.setSummary(method.getEntry());
        } else {
            method.setSummary(R.string.query_method_auto);
        }
    }

    private void updateOptions(boolean checked, String pref) {
        PreferenceCategory category = findPreference(pref);
        for (int i = 1; i < category.getPreferenceCount(); i++) {
            Preference preference = category.getPreference(i);
            if (checked) {
                preference.setEnabled(true);
            } else {
                preference.setEnabled(false);
                if (preference instanceof SwitchPreference) {
                    ((SwitchPreference) preference).setChecked(false);
                }
            }
        }
    }
}
