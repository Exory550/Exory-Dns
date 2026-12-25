package com.exory550.dns.util;

import java.util.Locale;

/** Picks entries out of the log text by kind and by a search term. */
public final class LogFilter {
    public static final int ALL = 0;
    public static final int BLOCKED = 1;
    public static final int ERROR = 2;

    private LogFilter() {
    }

    public static String apply(String log, int kind, String search) {
        String term = search.trim().toLowerCase(Locale.ROOT);
        if (kind == ALL && term.isEmpty()) {
            return log;
        }
        StringBuilder out = new StringBuilder();
        // An entry may span several lines; each one starts with its date
        for (String entry : log.split("(?m)^(?=\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2} \\[)")) {
            if (entry.isEmpty()) {
                continue;
            }
            // Only the tag right after the date counts, not the same text inside a message
            if (kind == BLOCKED && !entry.startsWith("[BLOCKED]", 20)) {
                continue;
            }
            if (kind == ERROR && !entry.startsWith("[ERROR]", 20)) {
                continue;
            }
            if (entry.toLowerCase(Locale.ROOT).contains(term)) {
                out.append(entry);
            }
        }
        return out.toString();
    }
}
