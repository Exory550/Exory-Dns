package com.exory550.dns.fragment;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import androidx.appcompat.app.AlertDialog;
import com.exory550.dns.service.DaedalusVpnService;
import com.exory550.dns.util.Backup;
import com.exory550.dns.util.Logger;
import java.io.InputStream;
import java.io.OutputStream;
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
    private static final int REQUEST_BACKUP = 10;
    private static final int REQUEST_RESTORE = 11;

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

        ListPreference autoNetwork = findPreference(DaedalusVpnService.PREF_AUTO_NETWORK);
        autoNetwork.setSummary(autoNetwork.getEntry());
        autoNetwork.setOnPreferenceChangeListener((preference, value) -> {
            Daedalus.getPrefs().edit().putString(DaedalusVpnService.PREF_AUTO_NETWORK, (String) value).commit();
            preference.setSummary(autoNetwork.getEntries()[autoNetwork.findIndexOfValue((String) value)]);
            if (DaedalusVpnService.isActivated() || DaedalusVpnService.isStandby()) {
                Daedalus.activateService(Daedalus.getInstance());
            }
            return true;
        });

        findPreference("settings_backup_save").setOnPreferenceClickListener(preference -> {
            pickFile(new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .setType("application/json")
                    .putExtra(Intent.EXTRA_TITLE, "exory-dns-backup.json"), REQUEST_BACKUP);
            return true;
        });
        findPreference("settings_backup_restore").setOnPreferenceClickListener(preference -> {
            pickFile(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"), REQUEST_RESTORE);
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

    private void pickFile(Intent intent, int request) {
        try {
            startActivityForResult(intent.addCategory(Intent.CATEGORY_OPENABLE), request);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(getActivity(), R.string.backup_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (request == REQUEST_BACKUP) {
            try (OutputStream out = getActivity().getContentResolver().openOutputStream(uri, "wt")) {
                Backup.write(out);
                Toast.makeText(getActivity(), R.string.backup_saved, Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Logger.logException(e);
                Toast.makeText(getActivity(), R.string.backup_failed, Toast.LENGTH_LONG).show();
            }
        } else if (request == REQUEST_RESTORE) {
            new AlertDialog.Builder(getActivity())
                    .setTitle(R.string.settings_backup_restore)
                    .setMessage(R.string.restore_confirm)
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> restore(uri))
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        }
    }

    private void restore(Uri uri) {
        if (getActivity() == null) {
            return;
        }
        try (InputStream in = getActivity().getContentResolver().openInputStream(uri)) {
            Backup.restore(in);
        } catch (Exception e) {
            Logger.logException(e);
            Toast.makeText(getActivity(), R.string.restore_failed, Toast.LENGTH_LONG).show();
            return;
        }
        if (DaedalusVpnService.isActivated() || DaedalusVpnService.isStandby()
                || DaedalusVpnService.getPausedUntil() != 0) {
            Daedalus.deactivateService(Daedalus.getInstance());
        }
        Toast.makeText(getActivity(), R.string.restore_done, Toast.LENGTH_LONG).show();
        com.exory550.dns.util.Locales.update(Daedalus.getInstance());
        getActivity().startActivity(new Intent(Daedalus.getInstance(), MainActivity.class)
                .putExtra(MainActivity.LAUNCH_FRAGMENT, MainActivity.FRAGMENT_SETTINGS)
                .putExtra(MainActivity.LAUNCH_NEED_RECREATE, true));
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
