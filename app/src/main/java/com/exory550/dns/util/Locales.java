package com.exory550.dns.util;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import androidx.preference.PreferenceManager;

import java.util.Locale;

/** In-app language choice; an empty value follows the system. */
public final class Locales {
    private Locales() {
    }

    private static Configuration configuration(Context context) {
        String language = PreferenceManager.getDefaultSharedPreferences(context).getString("settings_language", "");
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(language.isEmpty()
                ? Resources.getSystem().getConfiguration().locale : new Locale(language));
        return config;
    }

    public static Context wrap(Context base) {
        return base.createConfigurationContext(configuration(base));
    }

    /** Refreshes an already created context, such as the application. */
    @SuppressWarnings("deprecation")
    public static void update(Context context) {
        Resources res = context.getResources();
        res.updateConfiguration(configuration(context), res.getDisplayMetrics());
    }
}
