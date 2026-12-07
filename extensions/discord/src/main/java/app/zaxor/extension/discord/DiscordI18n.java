// extensions/discord/src/main/java/app/zaxor/extension/discord/DiscordI18n.java
// Java / Android API 26+ / Bilingual VI/EN string helper for Discord X0R Aurora Hub

package app.zaxor.extension.discord;

import java.util.Locale;

public final class DiscordI18n {
    private DiscordI18n() {
    }

    public static boolean isVietnamese() {
        String lang = DiscordSettings.getLanguage();
        if ("vi".equalsIgnoreCase(lang)) return true;
        if ("en".equalsIgnoreCase(lang)) return false;
        Locale loc = Locale.getDefault();
        return loc != null && "vi".equalsIgnoreCase(loc.getLanguage());
    }

    public static String t(String vi, String en) {
        return isVietnamese() ? vi : en;
    }
}
