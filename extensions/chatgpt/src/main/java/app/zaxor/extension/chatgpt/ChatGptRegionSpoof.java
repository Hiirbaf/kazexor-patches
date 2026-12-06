// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptRegionSpoof.java
// Java / Android API 26+ / Live-configurable Locale, Telephony & TimeZone region spoofing
// Portions derived from Kydaix/Patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.extension.chatgpt;

import android.os.LocaleList;
import android.telephony.TelephonyManager;

import java.time.ZoneId;
import java.util.IllformedLocaleException;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

/**
 * Live-toggleable 1:1 call-site replacement for Locale, TelephonyManager, and TimeZone APIs.
 * Turning "Spoof region & locale" OFF restores genuine untouched system values immediately.
 */
@SuppressWarnings("unused")
public final class ChatGptRegionSpoof {

    private static volatile Object[] lastLocaleCache;
    private static volatile Object[] lastLocaleListCache;

    private ChatGptRegionSpoof() {
    }

    private static boolean isEnabled() {
        return ChatGptSettings.isActive(ChatGptPatchFeature.SPOOF_REGION);
    }

    private static String countryUpper() {
        String raw = ChatGptSettings.getRegionCountry();
        if (raw == null) {
            return "US";
        }
        String trimmed = raw.trim().toUpperCase(Locale.ROOT);
        return trimmed.length() == 2 ? trimmed : "US";
    }

    // ---------------------------------------------------------------- Locale / LocaleList

    public static Locale getDefault() {
        Locale real = Locale.getDefault();
        return isEnabled() ? spoofLocale(real) : real;
    }

    public static Locale getDefault(Locale.Category category) {
        Locale real = Locale.getDefault(category);
        return isEnabled() ? spoofLocale(real) : real;
    }

    public static LocaleList getDefaultLocaleList() {
        LocaleList real = LocaleList.getDefault();
        return isEnabled() ? spoofLocaleList(real) : real;
    }

    public static LocaleList getAdjustedDefaultLocaleList() {
        LocaleList real = LocaleList.getAdjustedDefault();
        return isEnabled() ? spoofLocaleList(real) : real;
    }

    static Locale spoofLocale(Locale locale) {
        if (locale == null) {
            return null;
        }
        String country = countryUpper();
        boolean keepLang = ChatGptSettings.isRegionKeepLanguage();
        Object[] cached = lastLocaleCache;
        if (cached != null && cached[0] == locale && country.equals(cached[1])
                && Boolean.valueOf(keepLang).equals(cached[2])) {
            return (Locale) cached[3];
        }
        Locale converted = convertLocale(locale, country, keepLang);
        lastLocaleCache = new Object[]{locale, country, keepLang, converted};
        return converted;
    }

    static LocaleList spoofLocaleList(LocaleList list) {
        if (list == null) {
            return null;
        }
        String country = countryUpper();
        boolean keepLang = ChatGptSettings.isRegionKeepLanguage();
        Object[] cached = lastLocaleListCache;
        if (cached != null && cached[0] == list && country.equals(cached[1])
                && Boolean.valueOf(keepLang).equals(cached[2])) {
            return (LocaleList) cached[3];
        }
        LocaleList spoofed;
        try {
            Set<Locale> locales = new LinkedHashSet<>();
            if (!keepLang) {
                locales.add(new Locale("en", country));
            }
            for (int i = 0; i < list.size(); i++) {
                locales.add(convertLocale(list.get(i), country, keepLang));
            }
            spoofed = locales.isEmpty() ? list : new LocaleList(locales.toArray(new Locale[0]));
        } catch (Throwable t) {
            ChatGptLogger.warn("RegionSpoof", "LocaleList conversion failed: " + t.getMessage());
            spoofed = list;
        }
        lastLocaleListCache = new Object[]{list, country, keepLang, spoofed};
        return spoofed;
    }

    static Locale convertLocale(Locale locale, String country, boolean keepLanguage) {
        if (!keepLanguage) {
            return new Locale("en", country);
        }
        if (country.equals(locale.getCountry())) {
            return locale;
        }
        try {
            Locale.Builder builder = new Locale.Builder().setLocale(locale).setRegion(country);
            if ("zh".equals(locale.getLanguage()) && locale.getScript().isEmpty()) {
                String orig = locale.getCountry();
                boolean trad = "TW".equals(orig) || "HK".equals(orig) || "MO".equals(orig);
                builder.setScript(trad ? "Hant" : "Hans");
            }
            return builder.build();
        } catch (IllformedLocaleException e) {
            return new Locale(locale.getLanguage(), country, locale.getVariant());
        }
    }

    // ---------------------------------------------------------------- TelephonyManager

    public static String getSimCountryIso(TelephonyManager manager) {
        if (isEnabled()) {
            return countryUpper().toLowerCase(Locale.ROOT);
        }
        return manager == null ? "" : manager.getSimCountryIso();
    }

    public static String getNetworkCountryIso(TelephonyManager manager) {
        if (isEnabled()) {
            return countryUpper().toLowerCase(Locale.ROOT);
        }
        return manager == null ? "" : manager.getNetworkCountryIso();
    }

    public static String getNetworkCountryIso(TelephonyManager manager, int slotIndex) {
        if (isEnabled()) {
            return countryUpper().toLowerCase(Locale.ROOT);
        }
        if (manager == null) {
            return "";
        }
        try {
            return manager.getNetworkCountryIso(slotIndex);
        } catch (Throwable ignored) {
            return manager.getNetworkCountryIso();
        }
    }

    public static String getSimOperator(TelephonyManager manager) {
        if (isEnabled()) {
            String[] op = operatorFor(countryUpper());
            if (op != null) {
                return op[0];
            }
        }
        return manager == null ? "" : manager.getSimOperator();
    }

    public static String getNetworkOperator(TelephonyManager manager) {
        if (isEnabled()) {
            String[] op = operatorFor(countryUpper());
            if (op != null) {
                return op[0];
            }
        }
        return manager == null ? "" : manager.getNetworkOperator();
    }

    public static String getSimOperatorName(TelephonyManager manager) {
        if (isEnabled()) {
            String[] op = operatorFor(countryUpper());
            if (op != null) {
                return op[1];
            }
        }
        return manager == null ? "" : manager.getSimOperatorName();
    }

    public static String getNetworkOperatorName(TelephonyManager manager) {
        if (isEnabled()) {
            String[] op = operatorFor(countryUpper());
            if (op != null) {
                return op[1];
            }
        }
        return manager == null ? "" : manager.getNetworkOperatorName();
    }

    // ---------------------------------------------------------------- TimeZone / ZoneId

    public static TimeZone getDefaultTimeZone() {
        TimeZone real = TimeZone.getDefault();
        if (!isEnabled()) {
            return real;
        }
        String tz = ChatGptSettings.getRegionTimeZone();
        if (tz == null || tz.isEmpty() || tz.equals(real.getID())) {
            return real;
        }
        return TimeZone.getTimeZone(tz);
    }

    public static ZoneId systemDefaultZone() {
        if (!isEnabled()) {
            return ZoneId.systemDefault();
        }
        String tz = ChatGptSettings.getRegionTimeZone();
        if (tz == null || tz.isEmpty()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(tz);
        } catch (Throwable ignored) {
            return ZoneId.systemDefault();
        }
    }

    static String[] operatorFor(String country) {
        switch (country) {
            case "US": return new String[]{"310260", "T-Mobile"};
            case "CA": return new String[]{"302720", "Rogers"};
            case "GB": return new String[]{"23415", "Vodafone UK"};
            case "AU": return new String[]{"50501", "Telstra"};
            case "JP": return new String[]{"44010", "NTT DOCOMO"};
            case "DE": return new String[]{"26201", "Telekom.de"};
            case "SG": return new String[]{"52501", "Singtel"};
            default: return null;
        }
    }
}
