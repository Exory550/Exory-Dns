package com.exory550.dns.util;

import android.content.Context;
import android.content.SharedPreferences;
import com.exory550.dns.Daedalus;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Today's request and blocked counts. Only numbers are kept, and only on the device. */
public final class Stats {
    private static String day;
    private static long queries;
    private static long blocked;
    private static long lastSave;

    private Stats() {
    }

    private static SharedPreferences store() {
        return Daedalus.getInstance().getSharedPreferences("stats", Context.MODE_PRIVATE);
    }

    private static void refresh() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        if (day == null) {
            SharedPreferences store = store();
            day = store.getString("day", today);
            queries = store.getLong("queries", 0);
            blocked = store.getLong("blocked", 0);
        }
        if (!day.equals(today)) {
            day = today;
            queries = 0;
            blocked = 0;
        }
    }

    public static synchronized void countQuery() {
        refresh();
        queries++;
        // Not on every request, to spare the storage
        if (System.currentTimeMillis() - lastSave >= 5000) {
            flush();
        }
    }

    public static synchronized void countBlocked() {
        refresh();
        blocked++;
    }

    public static synchronized void flush() {
        if (day == null) {
            return;
        }
        lastSave = System.currentTimeMillis();
        store().edit()
                .putString("day", day)
                .putLong("queries", queries)
                .putLong("blocked", blocked)
                .apply();
    }

    public static synchronized long getQueries() {
        refresh();
        return queries;
    }

    public static synchronized long getBlocked() {
        refresh();
        return blocked;
    }
}
