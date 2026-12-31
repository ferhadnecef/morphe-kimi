/*
 * Copyright © 2026 ferhadnecef
 * https://github.com/ferhadnecef/morphe-deepseek
 * SPDX-License-Identifier: GPL-3.0-only
 */
package app.hxreborn.extension.kimi.settings;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.json.JSONException;
import org.json.JSONObject;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.LinearLayout;
import android.widget.Toast;

import app.hxreborn.extension.kimi.PatchSettings;
import app.hxreborn.extension.shared.patchesmenu.MenuStrings;
import app.hxreborn.extension.shared.patchesmenu.PatchesMenuScreen;
import app.hxreborn.extension.shared.patchesmenu.storage.DocumentRequest;

final class SettingsBackup {

    private static final String EXPORT_ICON = "hx_deepseek_ic_backup";

    private static final String IMPORT_ICON = "hx_deepseek_ic_storage";

    private static final String JSON_MIME = "application/json";

    private static final String ANY_MIME = "*/*";

    private static final int MAX_IMPORT_BYTES = 1024 * 1024;

    private static final Set<String> EXCLUDED_KEYS = new HashSet<>(Arrays.asList(
            PatchSettings.CACHE_LAST_CLEANUP,
            PatchSettings.LOCAL_API_OWNED_SESSIONS,
            PatchSettings.LOCAL_API_CAPTCHA_PENDING));

    private SettingsBackup() {
    }

    static void addRows(LinearLayout card, PatchesMenuScreen menu) {
        Activity activity = menu.activity();
        menu.rows().actionRow(
                card,
                EXPORT_ICON,
                MenuStrings.text(activity, "hx_deepseek_settings_backup_export", "Export patch settings"),
                MenuStrings.text(activity, "hx_deepseek_settings_backup_export_summary",
                        "Saves patch switches, sliders and text options to a JSON file"),
                () -> pickExportDestination(activity));
        menu.rows().actionRow(
                card,
                IMPORT_ICON,
                MenuStrings.text(activity, "hx_deepseek_settings_backup_import", "Import patch settings"),
                MenuStrings.text(activity, "hx_deepseek_settings_backup_import_summary",
                        "Restores patch settings from a saved JSON file"),
                () -> pickImportSource(activity));
    }

    private static void pickExportDestination(Activity activity) {
        Context app = activity.getApplicationContext();
        String fileName = "deepseek-patches-settings-"
                + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(new Date()) + ".json";
        DocumentRequest.create(activity, JSON_MIME, fileName, (current, uri) -> {
            if (uri == null) {
                return;
            }
            new Thread(() -> exportToUri(app, uri), "hxSettingsExport").start();
        });
    }

    private static void pickImportSource(Activity activity) {
        DocumentRequest.open(activity, ANY_MIME, (current, uri) -> {
            if (uri == null) {
                return;
            }
            Activity host = (current != null) ? current : activity;
            new Thread(() -> importFromUri(host, uri), "hxSettingsImport").start();
        });
    }

    private static void exportToUri(Context context, Uri uri) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PatchSettings.PREFERENCES_NAME, Context.MODE_PRIVATE);
            JSONObject entries = new JSONObject();
            for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();
                if (key == null || value == null || EXCLUDED_KEYS.contains(key)) {
                    continue;
                }
                JSONObject item = new JSONObject();
                if (value instanceof Boolean) {
                    item.put("type", "boolean");
                    item.put("value", value);
                } else if (value instanceof Integer) {
                    item.put("type", "int");
                    item.put("value", value);
                } else if (value instanceof Long) {
                    item.put("type", "long");
                    item.put("value", value);
                } else if (value instanceof Float) {
                    item.put("type", "float");
                    item.put("value", ((Float) value).doubleValue());
                } else if (value instanceof String) {
                    item.put("type", "string");
                    item.put("value", value);
                } else {
                    continue;
                }
                entries.put(key, item);
            }
            JSONObject root = new JSONObject();
            root.put("version", 1);
            root.put("entries", entries);
            byte[] data = root.toString(2).getBytes(StandardCharsets.UTF_8);
            try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
                if (out == null) {
                    throw new IOException("No output stream for " + uri);
                }
                out.write(data);
                out.flush();
            }
            toastOnMain(context, "hx_deepseek_settings_backup_exported", "Patch settings exported");
        } catch (IOException | JSONException | RuntimeException e) {
            Log.e(PatchSettings.LOG_TAG, "Failed to export patch settings", e);
            toastOnMain(context, "hx_deepseek_settings_backup_export_failed", "Failed to export patch settings");
        }
    }

    @SuppressLint("ApplySharedPref")
    private static void importFromUri(Activity activity, Uri uri) {
        Context app = activity.getApplicationContext();
        try {
            byte[] bytes;
            try (InputStream in = app.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    throw new IOException("No input stream for " + uri);
                }
                bytes = readBounded(in);
            }
            JSONObject root = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
            JSONObject entries = root.getJSONObject("entries");
            SharedPreferences prefs = app.getSharedPreferences(PatchSettings.PREFERENCES_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            Iterator<String> keys = entries.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                if (EXCLUDED_KEYS.contains(key)) {
                    continue;
                }
                JSONObject item = entries.optJSONObject(key);
                if (item == null) {
                    continue;
                }
                String type = item.optString("type", "");
                if ("boolean".equals(type)) {
                    editor.putBoolean(key, item.getBoolean("value"));
                } else if ("int".equals(type)) {
                    editor.putInt(key, item.getInt("value"));
                } else if ("long".equals(type)) {
                    editor.putLong(key, item.getLong("value"));
                } else if ("float".equals(type)) {
                    editor.putFloat(key, (float) item.getDouble("value"));
                } else if ("string".equals(type)) {
                    editor.putString(key, item.getString("value"));
                }
            }
            if (!editor.commit()) {
                throw new IOException("SharedPreferences commit failed");
            }
            new Handler(Looper.getMainLooper()).post(() -> {
                Toast.makeText(
                        app,
                        MenuStrings.text(app, "hx_deepseek_settings_backup_imported",
                                "Patch settings restored. Restart the app to apply all changes"),
                        Toast.LENGTH_LONG).show();
                if (!activity.isFinishing() && !activity.isDestroyed()) {
                    activity.recreate();
                }
            });
        } catch (IOException | JSONException | RuntimeException e) {
            Log.e(PatchSettings.LOG_TAG, "Failed to import patch settings", e);
            toastOnMain(app, "hx_deepseek_settings_backup_import_failed", "Failed to import patch settings");
        }
    }

    private static byte[] readBounded(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int total = 0;
        int read;
        while ((read = in.read(buffer)) != -1) {
            total += read;
            if (total > MAX_IMPORT_BYTES) {
                throw new IOException("Settings backup file is too large");
            }
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    private static void toastOnMain(Context context, String key, String fallback) {
        new Handler(Looper.getMainLooper()).post(() ->
                Toast.makeText(context, MenuStrings.text(context, key, fallback), Toast.LENGTH_SHORT).show());
    }
}
