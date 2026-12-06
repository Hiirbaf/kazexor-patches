package app.zaxor.extension.maps;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.Locale;

/**
 * Original Zaxor Feature: Draggable Live GPS HUD overlay inside MapsActivity.
 *
 * 100% non-root: uses standard Android LocationManager (when location permission is already
 * granted to Maps) to show live GPS speed (km/h or mph), compass bearing, altitude, and
 * accuracy even outside turn-by-turn navigation. Tap the pill to copy clean GPS coordinates,
 * geo: URI, Google Maps link, or OpenStreetMap link. Off by default; zero overhead when OFF.
 */
public final class MapsLiveHud {
    private static final String TAG_HUD = "zaxor_live_gps_hud";
    private static final String[] CARDINALS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    private static WeakReference<Activity> currentActivity = new WeakReference<>(null);
    private static LocationManager locationManager;
    private static LocationListener listener;
    private static volatile Location lastLocation;
    private static volatile long lastGpsFixElapsedMs = 0L;
    private static final long GPS_FRESHNESS_MS = 10_000L;

    private MapsLiveHud() {}

    public static void onResume(Activity activity) {
        if (activity == null) return;
        try {
            ZaxorMapsPrefs.refresh(activity);
            if (!ZaxorMapsPrefs.liveHudPatched() || ZaxorMapsPrefs.isMasterPaused() || !ZaxorMapsPrefs.LIVE_HUD) {
                detach(activity);
                return;
            }
            currentActivity = new WeakReference<>(activity);
            ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
            View existing = decor.findViewWithTag(TAG_HUD);
            if (existing == null) {
                View pill = buildPill(activity);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        Gravity.TOP | Gravity.END);
                lp.topMargin = dp(activity, 118);
                lp.rightMargin = dp(activity, 12);
                decor.addView(pill, lp);
                ZaxorMapsPrefs.recordHit("hud.attached");
            }
            startLocationUpdates(activity);
        } catch (Throwable ignored) {}
    }

    public static void onPause(Activity activity) {
        Activity active = currentActivity.get();
        if (active == null || activity == null || active == activity) {
            stopLocationUpdates();
        }
    }

    private static void detach(Activity activity) {
        stopLocationUpdates();
        try {
            ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
            View existing = decor.findViewWithTag(TAG_HUD);
            if (existing != null) decor.removeView(existing);
        } catch (Throwable ignored) {}
    }

    private static View buildPill(final Activity activity) {
        LinearLayout box = new LinearLayout(activity);
        box.setTag(TAG_HUD);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(activity, 10), dp(activity, 6), dp(activity, 10), dp(activity, 6));
        box.setElevation(dp(activity, 6));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xD9111318);
        bg.setCornerRadius(dp(activity, 14));
        bg.setStroke(dp(activity, 1), 0x554285F4);
        box.setBackground(bg);

        TextView speedTv = new TextView(activity);
        speedTv.setTag("speed");
        speedTv.setTextColor(Color.WHITE);
        speedTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        speedTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        speedTv.setText(ZaxorMapsPrefs.HUD_IMPERIAL ? "-- mph" : "-- km/h");
        box.addView(speedTv);

        TextView metaTv = new TextView(activity);
        metaTv.setTag("meta");
        metaTv.setTextColor(0xFFB8C2CC);
        metaTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        metaTv.setText(MapsI18n.t(activity, "Đang dò GPS…", "Acquiring GPS…"));
        box.addView(metaTv);

        // Smooth drag + click detection
        box.setOnTouchListener(new View.OnTouchListener() {
            float downRawX, downRawY, startX, startY;
            boolean dragged;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downRawX = event.getRawX();
                        downRawY = event.getRawY();
                        startX = v.getTranslationX();
                        startY = v.getTranslationY();
                        dragged = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - downRawX;
                        float dy = event.getRawY() - downRawY;
                        if (Math.abs(dx) > 8 || Math.abs(dy) > 8) dragged = true;
                        if (dragged) {
                            v.setTranslationX(startX + dx);
                            v.setTranslationY(startY + dy);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!dragged) showCoordinateActions(activity);
                        return true;
                    default:
                        return false;
                }
            }
        });
        updatePillViews(box, lastLocation);
        return box;
    }

    private static void startLocationUpdates(Activity activity) {
        if (activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && activity.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        stopLocationUpdates();
        Context appCtx = activity.getApplicationContext();
        LocationManager lm = (LocationManager) (appCtx != null ? appCtx : activity).getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return;
        locationManager = lm;
        try {
            Location cached = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (cached == null) cached = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (cached != null) {
                lastLocation = cached;
                refreshUi(cached);
            }
        } catch (Throwable ignored) {}

        listener = new LocationListener() {
            @Override public void onLocationChanged(Location loc) {
                if (loc == null) return;
                long now = SystemClock.elapsedRealtime();
                String prov = loc.getProvider();
                if (LocationManager.GPS_PROVIDER.equals(prov)) {
                    lastGpsFixElapsedMs = now;
                } else if (LocationManager.NETWORK_PROVIDER.equals(prov)
                        && lastGpsFixElapsedMs > 0L
                        && (now - lastGpsFixElapsedMs) < GPS_FRESHNESS_MS) {
                    return; // Preserve fresh GPS speed & bearing instead of flickering to 0 km/h
                }
                lastLocation = loc;
                refreshUi(loc);
            }
            @Override public void onStatusChanged(String p, int s, Bundle e) {}
            @Override public void onProviderEnabled(String p) {}
            @Override public void onProviderDisabled(String p) {}
        };
        try {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper());
            }
        } catch (Throwable ignored) {}
        try {
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 4000L, 5f, listener, Looper.getMainLooper());
            }
        } catch (Throwable ignored) {}
    }

    private static void stopLocationUpdates() {
        try {
            if (locationManager != null && listener != null) {
                locationManager.removeUpdates(listener);
            }
        } catch (Throwable ignored) {}
        listener = null;
        locationManager = null;
    }

    private static void refreshUi(final Location loc) {
        Activity a = currentActivity.get();
        if (a == null || a.isFinishing()) return;
        a.runOnUiThread(() -> {
            try {
                View pill = a.getWindow().getDecorView().findViewWithTag(TAG_HUD);
                if (pill != null) updatePillViews(pill, loc);
            } catch (Throwable ignored) {}
        });
    }

    private static void updatePillViews(View pill, Location loc) {
        TextView speedTv = pill.findViewWithTag("speed");
        TextView metaTv = pill.findViewWithTag("meta");
        if (speedTv == null || metaTv == null) return;
        if (loc == null) return;
        float speedMs = loc.hasSpeed() ? Math.max(0f, loc.getSpeed()) : 0f;
        if (ZaxorMapsPrefs.HUD_IMPERIAL) {
            int mph = Math.round(speedMs * 2.2369363f);
            speedTv.setText(mph + " mph");
        } else {
            int kmh = Math.round(speedMs * 3.6f);
            speedTv.setText(kmh + " km/h");
        }
        String heading = loc.hasBearing() ? formatBearing(loc.getBearing()) : "--";
        String alt = loc.hasAltitude() ? (Math.round(loc.getAltitude()) + "m") : "--";
        String acc = loc.hasAccuracy() ? ("±" + Math.round(loc.getAccuracy()) + "m") : "";
        metaTv.setText(heading + " · " + alt + (acc.isEmpty() ? "" : (" · " + acc)));
    }

    public static String formatBearing(float degrees) {
        float norm = ((degrees % 360f) + 360f) % 360f;
        int rounded = Math.round(norm) % 360;
        int idx = Math.round(rounded / 45f) % 8;
        return CARDINALS[idx] + " " + rounded + "\u00B0";
    }

    private static void showCoordinateActions(final Activity activity) {
        final Location loc = lastLocation;
        if (loc == null) {
            Toast.makeText(activity, MapsI18n.t(activity, "Chưa có tín hiệu GPS", "Waiting for GPS fix"), Toast.LENGTH_SHORT).show();
            return;
        }
        final String coords = String.format(Locale.US, "%.6f, %.6f", loc.getLatitude(), loc.getLongitude());
        final String gmaps = String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", loc.getLatitude(), loc.getLongitude());
        final String osm = String.format(Locale.US, "https://www.openstreetmap.org/?mlat=%.6f&mlon=%.6f#map=17/%.6f/%.6f",
                loc.getLatitude(), loc.getLongitude(), loc.getLatitude(), loc.getLongitude());
        final String geo = String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f",
                loc.getLatitude(), loc.getLongitude(), loc.getLatitude(), loc.getLongitude());

        String[] labels = new String[] {
                MapsI18n.t(activity, "Sao chép tọa độ (" + coords + ")", "Copy coordinates (" + coords + ")"),
                MapsI18n.t(activity, "Sao chép link Google Maps sạch", "Copy clean Google Maps link"),
                MapsI18n.t(activity, "Sao chép link OpenStreetMap", "Copy OpenStreetMap link"),
                MapsI18n.t(activity, "Chia sẻ tọa độ / geo: URI", "Share coordinates / geo: URI"),
                MapsI18n.t(activity, "Đổi đơn vị (km/h ↔ mph)", "Switch speed unit (km/h ↔ mph)"),
        };
        new AlertDialog.Builder(activity)
                .setTitle(MapsI18n.t(activity, "Zaxor GPS HUD", "Zaxor GPS HUD"))
                .setItems(labels, (d, which) -> {
                    if (which == 0) copy(activity, coords);
                    else if (which == 1) copy(activity, gmaps);
                    else if (which == 2) copy(activity, osm);
                    else if (which == 3) {
                        Intent send = new Intent(Intent.ACTION_SEND);
                        send.setType("text/plain");
                        send.putExtra(Intent.EXTRA_TEXT, coords + "\n" + gmaps + "\n" + geo);
                        activity.startActivity(Intent.createChooser(send, "Share location"));
                    } else if (which == 4) {
                        ZaxorMapsPrefs.setBool(activity, ZaxorMapsPrefs.KEY_HUD_IMPERIAL, !ZaxorMapsPrefs.HUD_IMPERIAL);
                        refreshUi(loc);
                    }
                })
                .setNegativeButton(MapsI18n.t(activity, "Đóng", "Close"), null)
                .show();
    }

    private static void copy(Context ctx, String value) {
        ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Zaxor GPS", value));
        Toast.makeText(ctx, MapsI18n.t(ctx, "Đã sao chép: ", "Copied: ") + value, Toast.LENGTH_SHORT).show();
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
