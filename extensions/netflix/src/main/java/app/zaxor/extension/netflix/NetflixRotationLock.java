// extensions/netflix/src/main/java/app/zaxor/extension/netflix/NetflixRotationLock.java
package app.zaxor.extension.netflix;

import android.app.Activity;
import android.content.pm.ActivityInfo;

import java.util.WeakHashMap;

/**
 * Swaps sensor orientations to user orientations so Netflix respects Android's rotation lock,
 * while returning the original requested value on getRequestedOrientation() so the player keeps landscape.
 * Ported from semicoloncolonel/mobile-morphe-patches (GPL-3.0) with live toggle gating.
 */
@SuppressWarnings("unused")
public final class NetflixRotationLock {

    private static final WeakHashMap<Activity, Integer> REQUESTED = new WeakHashMap<>();

    private NetflixRotationLock() {
    }

    public static void setRequestedOrientation(Activity activity, int orientation) {
        if (activity == null) {
            return;
        }
        if (!NetflixSettings.isActive(NetflixPatchFeature.RESPECT_ROTATION_LOCK)) {
            synchronized (REQUESTED) {
                REQUESTED.remove(activity);
            }
            activity.setRequestedOrientation(orientation);
            return;
        }
        int mapped = userOrientation(orientation);
        synchronized (REQUESTED) {
            if (mapped == orientation) {
                REQUESTED.remove(activity);
            } else {
                REQUESTED.put(activity, orientation);
            }
        }
        activity.setRequestedOrientation(mapped);
    }

    public static int getRequestedOrientation(Activity activity) {
        if (activity == null) {
            return ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
        }
        int actual = activity.getRequestedOrientation();
        if (!NetflixSettings.isActive(NetflixPatchFeature.RESPECT_ROTATION_LOCK)) {
            return actual;
        }
        Integer original;
        synchronized (REQUESTED) {
            original = REQUESTED.get(activity);
        }
        if (original != null && actual == userOrientation(original)) {
            return original;
        }
        return actual;
    }

    static int userOrientation(int orientation) {
        switch (orientation) {
            case ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE:
                return ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE;
            case ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT:
                return ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT;
            case ActivityInfo.SCREEN_ORIENTATION_SENSOR:
                return ActivityInfo.SCREEN_ORIENTATION_USER;
            case ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR:
                return ActivityInfo.SCREEN_ORIENTATION_FULL_USER;
            default:
                return orientation;
        }
    }
}
