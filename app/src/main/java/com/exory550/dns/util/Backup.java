package com.exory550.dns.util;

import android.content.SharedPreferences;
import com.exory550.dns.Daedalus;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Settings, custom servers, the rule list and the app filter in one JSON file. */
public final class Backup {
    private static final String APP = "exory-dns";
    private static final int LIMIT = 1024 * 1024;

    private Backup() {
    }

    public static void write(OutputStream out) throws IOException {
        JsonObject preferences = new JsonObject();
        for (Map.Entry<String, ?> entry : Daedalus.getPrefs().getAll().entrySet()) {
            Object value = entry.getValue();
            JsonObject item = new JsonObject();
            if (value instanceof Boolean) {
                item.addProperty("boolean", (Boolean) value);
            } else if (value instanceof String) {
                item.addProperty("string", (String) value);
            } else if (value instanceof Integer) {
                item.addProperty("int", (Integer) value);
            } else if (value instanceof Long) {
                item.addProperty("long", (Long) value);
            } else if (value instanceof Float) {
                item.addProperty("float", (Float) value);
            } else if (value instanceof Set) {
                JsonArray array = new JsonArray();
                for (Object element : (Set<?>) value) {
                    array.add(String.valueOf(element));
                }
                item.add("set", array);
            } else {
                continue;
            }
            preferences.add(entry.getKey(), item);
        }

        JsonObject root = new JsonObject();
        root.addProperty("app", APP);
        root.addProperty("format", 1);
        root.add("preferences", preferences);
        root.add("config", new Gson().toJsonTree(Daedalus.configurations));
        out.write(root.toString().getBytes("UTF-8"));
    }

    /** Throws without changing anything if the file is not a usable backup. */
    public static void restore(InputStream in) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        int length;
        while ((length = in.read(chunk)) > 0) {
            bytes.write(chunk, 0, length);
            if (bytes.size() > LIMIT) {
                throw new IOException("File too large");
            }
        }

        JsonObject root = JsonParser.parseString(bytes.toString("UTF-8")).getAsJsonObject();
        if (!APP.equals(root.get("app").getAsString()) || root.get("format").getAsInt() != 1) {
            throw new IOException("Not an Exory DNS backup");
        }
        Configurations config = new Gson().fromJson(root.get("config"), Configurations.class);
        if (config == null) {
            throw new IOException("No configuration in backup");
        }
        // A rule file name must stay inside the rules directory
        for (java.util.List<Rule> rules : java.util.Arrays.asList(config.getHostsRules(), config.getDnsmasqRules())) {
            for (java.util.Iterator<Rule> iterator = rules.iterator(); iterator.hasNext(); ) {
                String name = iterator.next().getFileName();
                if (name == null || name.contains("/") || name.contains("..")) {
                    iterator.remove();
                }
            }
        }

        SharedPreferences.Editor editor = Daedalus.getPrefs().edit().clear();
        for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("preferences").entrySet()) {
            String key = entry.getKey();
            for (Map.Entry<String, JsonElement> item : entry.getValue().getAsJsonObject().entrySet()) {
                JsonElement value = item.getValue();
                switch (item.getKey()) {
                    case "boolean":
                        editor.putBoolean(key, value.getAsBoolean());
                        break;
                    case "string":
                        editor.putString(key, value.getAsString());
                        break;
                    case "int":
                        editor.putInt(key, value.getAsInt());
                        break;
                    case "long":
                        editor.putLong(key, value.getAsLong());
                        break;
                    case "float":
                        editor.putFloat(key, value.getAsFloat());
                        break;
                    case "set":
                        Set<String> set = new HashSet<>();
                        for (JsonElement element : value.getAsJsonArray()) {
                            set.add(element.getAsString());
                        }
                        editor.putStringSet(key, set);
                        break;
                }
            }
        }
        editor.commit();
        Daedalus.configurations = config;
        config.save();
    }
}
