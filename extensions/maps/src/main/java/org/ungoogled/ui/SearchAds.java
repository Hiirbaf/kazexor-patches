package org.ungoogled.ui;

import app.zaxor.extension.maps.ZaxorMapsPrefs;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Filters sponsored entries from Maps' parsed unified search rows:
 *  - Placemark objects (Maps 26.44–26.49+): invokes the patch-time-resolved hasAd() boolean
 *    accessor (e.g. Looi;.cx()Z checking the ad-proto presence bitmask).
 *  - Legacy proto rows: checks oneof discriminator field `c` == 5 (ad) or 10 (sponsored listing).
 */
public final class SearchAds {
    private static final class CachedAccessor {
        final Class<?> cls;
        final Method adMethod;
        final Field oneofField;
        CachedAccessor(Class<?> cls, Method adMethod, Field oneofField) {
            this.cls = cls;
            this.adMethod = adMethod;
            this.oneofField = oneofField;
        }
    }

    private static volatile CachedAccessor cached;

    private SearchAds() {}

    /** Rewritten at patch time by HideAdsPatch with the exact Placemark hasAd()Z method name (e.g. "cx"). */
    public static String placemarkAdMethodName() {
        return "";
    }

    public static List<?> filter(List<?> rows) {
        return filter(rows, Shapes.HIDE_ADS && !ZaxorMapsPrefs.isMasterPaused());
    }

    static List<?> filter(List<?> rows, boolean hide) {
        return filterWithAdMethod(rows, hide, placemarkAdMethodName());
    }

    static List<?> filterWithAdMethod(List<?> rows, boolean hide, String adMethodName) {
        if (!hide || rows == null || rows.isEmpty()) return rows;
        List<Object> kept = new ArrayList<>(rows.size());
        int dropped = 0;
        for (Object row : rows) {
            boolean sponsored = false;
            if (row != null) {
                try {
                    Class<?> cls = row.getClass();
                    CachedAccessor c = cached;
                    if (c == null || c.cls != cls) {
                        Method m = null;
                        if (adMethodName != null && !adMethodName.isEmpty()) {
                            try {
                                Method candidate = cls.getMethod(adMethodName);
                                if (candidate.getReturnType() == boolean.class) m = candidate;
                            } catch (ReflectiveOperationException ignored) {}
                        }
                        Field f = null;
                        if (m == null) {
                            try {
                                Field candidate = cls.getField("c");
                                if (candidate.getType() == int.class) f = candidate;
                            } catch (ReflectiveOperationException ignored) {}
                        }
                        c = new CachedAccessor(cls, m, f);
                        cached = c;
                    }
                    if (c.adMethod != null) {
                        sponsored = Boolean.TRUE.equals(c.adMethod.invoke(row));
                    } else if (c.oneofField != null) {
                        int oneofCase = c.oneofField.getInt(row);
                        sponsored = (oneofCase == 5 || oneofCase == 10);
                    }
                } catch (ReflectiveOperationException | IllegalArgumentException ignored) { }
            }
            if (sponsored) {
                dropped++;
            } else {
                kept.add(row);
            }
        }
        if (dropped > 0) {
            ZaxorMapsPrefs.recordHit("ads.search_rows_dropped");
        }
        return kept;
    }
}
