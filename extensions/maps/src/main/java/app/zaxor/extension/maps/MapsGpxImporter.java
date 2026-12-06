package app.zaxor.extension.maps;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.EditText;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 100% offline GPX/KML Waypoint Importer & Quick geo: Launcher.
 * Uses bounded regex extraction (zero XXE XML parser risk, zero network calls).
 */
public final class MapsGpxImporter {
    private static final int MAX_WAYPOINTS = 100;
    private static final int MAX_INPUT_CHARS = 512_000;

    private static final Pattern GPX_WPT = Pattern.compile(
            "<(?:wpt|trkpt)\\b[^>]*?lat\\s*=\\s*\"([-+]?\\d+(?:\\.\\d+)?)\"[^>]*?lon\\s*=\\s*\"([-+]?\\d+(?:\\.\\d+)?)\"[^>]*?(?:>(.*?)</(?:wpt|trkpt)>|/>)",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern GPX_NAME = Pattern.compile(
            "<name>(?:<!\\[CDATA\\[)?(.*?)(?:\\]\\]>)?</name>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    public static final class Waypoint {
        public final String name;
        public final double lat;
        public final double lng;

        public Waypoint(String name, double lat, double lng) {
            this.name = name;
            this.lat = lat;
            this.lng = lng;
        }
    }

    private static volatile java.lang.ref.WeakReference<AlertDialog> activeDialog;

    private MapsGpxImporter() {}

    public static void dismissDialog() {
        java.lang.ref.WeakReference<AlertDialog> ref = activeDialog;
        activeDialog = null;
        AlertDialog d = ref != null ? ref.get() : null;
        if (d != null) {
            try { if (d.isShowing()) d.dismiss(); } catch (Throwable ignored) {}
        }
    }

    private static String sanitizeName(String raw, String fallback) {
        if (raw == null) return fallback;
        StringBuilder sb = new StringBuilder(Math.min(raw.length(), 64));
        for (int i = 0; i < raw.length() && sb.length() < 64; i++) {
            char c = raw.charAt(i);
            if (c == '(' || c == ')' || Character.isISOControl(c) || Character.isSurrogate(c)
                    || Character.getType(c) == Character.FORMAT) {
                continue;
            }
            sb.append(c);
        }
        String clean = sb.toString().trim().replaceAll("\\s+", " ");
        return clean.isEmpty() ? fallback : clean;
    }

    /** Pure-JVM GPX waypoint parser (XXE-free, bounded, unit-tested). */
    public static List<Waypoint> parseWaypoints(String rawXml) {
        List<Waypoint> out = new ArrayList<>();
        if (rawXml == null || rawXml.isEmpty()) return out;
        String safe = rawXml.length() > MAX_INPUT_CHARS ? rawXml.substring(0, MAX_INPUT_CHARS) : rawXml;
        Matcher m = GPX_WPT.matcher(safe);
        int idx = 0;
        while (m.find() && out.size() < MAX_WAYPOINTS) {
            try {
                double lat = Double.parseDouble(m.group(1));
                double lng = Double.parseDouble(m.group(2));
                if (!Double.isFinite(lat) || !Double.isFinite(lng)) continue;
                if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) continue;
                idx++;
                String body = m.group(3);
                String name = "WP " + idx;
                if (body != null && !body.isEmpty()) {
                    Matcher nm = GPX_NAME.matcher(body);
                    if (nm.find()) {
                        name = sanitizeName(nm.group(1), name);
                    }
                }
                out.add(new Waypoint(name, lat, lng));
            } catch (NumberFormatException ignored) {}
        }
        return out;
    }

    public static void showImportDialog(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (MapsAppLock.isLockedOrUnauthenticated(activity)) return;
        dismissDialog();
        EditText input = new EditText(activity);
        input.setHint(MapsI18n.t(activity, "Dán nội dung file .GPX (<wpt lat=\"...\" lon=\"...\">)...",
                "Paste .GPX content (<wpt lat=\"...\" lon=\"...\">)..."));
        input.setMinLines(4);
        try {
            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip()) {
                ClipData clip = cm.getPrimaryClip();
                if (clip != null && clip.getItemCount() > 0 && clip.getItemAt(0).getText() != null) {
                    String clipText = clip.getItemAt(0).getText().toString();
                    if (clipText.contains("<wpt") || clipText.contains("<trkpt")) {
                        input.setText(clipText);
                    }
                }
            }
        } catch (Throwable ignored) {}

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(MapsI18n.t(activity, "Nhập điểm tọa độ GPX ngoại tuyến", "Offline GPX Waypoint Importer"))
                .setView(input)
                .setPositiveButton(MapsI18n.t(activity, "Đọc điểm GPX", "Parse Waypoints"), (d, w) -> {
                    if (MapsAppLock.isLockedOrUnauthenticated(activity)) return;
                    List<Waypoint> wps = parseWaypoints(input.getText().toString());
                    if (wps.isEmpty()) {
                        Toast.makeText(activity,
                                MapsI18n.t(activity, "Không tìm thấy thẻ <wpt> / <trkpt> hợp lệ", "No valid <wpt>/<trkpt> waypoints found"),
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    showWaypointPicker(activity, wps);
                })
                .setNegativeButton(MapsI18n.t(activity, "Hủy", "Cancel"), null)
                .create();
        MapsWindowSecurity.secureDialog(activity, dialog);
        activeDialog = new java.lang.ref.WeakReference<>(dialog);
        dialog.show();
    }

    private static void showWaypointPicker(final Activity activity, final List<Waypoint> wps) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (MapsAppLock.isLockedOrUnauthenticated(activity)) return;
        dismissDialog();
        String[] labels = new String[wps.size()];
        for (int i = 0; i < wps.size(); i++) {
            Waypoint wp = wps.get(i);
            labels[i] = String.format(Locale.US, "%s (%.5f, %.5f)", wp.name, wp.lat, wp.lng);
        }
        AlertDialog picker = new AlertDialog.Builder(activity)
                .setTitle(MapsI18n.t(activity, "Chọn điểm mở trên bản đồ (" + wps.size() + ")", "Open Waypoint on Map (" + wps.size() + ")"))
                .setItems(labels, (d, which) -> {
                    if (MapsAppLock.isLockedOrUnauthenticated(activity)) return;
                    Waypoint wp = wps.get(which);
                    String uri = String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(%s)",
                            wp.lat, wp.lng, wp.lat, wp.lng, Uri.encode(wp.name));
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                    intent.setPackage(activity.getPackageName());
                    try {
                        activity.startActivity(intent);
                        ZaxorMapsPrefs.recordHit("gpx_importer.opened");
                    } catch (Throwable ignored) {}
                })
                .setNegativeButton(MapsI18n.t(activity, "Đóng", "Close"), null)
                .create();
        MapsWindowSecurity.secureDialog(activity, picker);
        activeDialog = new java.lang.ref.WeakReference<>(picker);
        picker.show();
    }
}
