// extensions/facebook/src/main/java/app/zaxor/extension/facebook/FacebookI18n.java
// Java / Android API 26+ / Bilingual (Vietnamese / English) Runtime Language Helper for Facebook X0R

package app.zaxor.extension.facebook;

import java.util.Locale;

public final class FacebookI18n {
    private FacebookI18n() {}

    public static boolean isVietnamese() {
        String lang = FacebookSettings.getLanguage();
        if ("vi".equalsIgnoreCase(lang)) return true;
        if ("en".equalsIgnoreCase(lang)) return false;
        Locale def = Locale.getDefault();
        return def != null && "vi".equalsIgnoreCase(def.getLanguage());
    }

    public static String t(String vi, String en) {
        return isVietnamese() ? vi : en;
    }
}
