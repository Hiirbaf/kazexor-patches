// extensions/tinder/src/main/java/app/zaxor/extension/tinder/TinderI18n.java
// Java / Android API 26+ / Instant Vietnamese/English localization & diacritic-free search folding

package app.zaxor.extension.tinder;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

@SuppressWarnings("unused")
public final class TinderI18n {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private TinderI18n() {
    }

    public static boolean isVietnamese() {
        String pref = TinderSettings.getLanguage();
        if ("vi".equalsIgnoreCase(pref)) return true;
        if ("en".equalsIgnoreCase(pref)) return false;
        Locale loc = Locale.getDefault();
        return loc != null && "vi".equalsIgnoreCase(loc.getLanguage());
    }

    public static String t(String en, String vi) {
        return isVietnamese() ? vi : en;
    }

    /**
     * Folds Vietnamese diacritics (including đ/Đ) and lowercases text for instant diacritic-free live search.
     */
    public static String foldForSearch(String input) {
        if (input == null || input.isEmpty()) return "";
        String replaced = input.replace('đ', 'd').replace('Đ', 'd');
        String normalized = Normalizer.normalize(replaced, Normalizer.Form.NFD);
        return COMBINING_MARKS.matcher(normalized).replaceAll("").toLowerCase(Locale.ROOT).trim();
    }

    public static boolean matchesQuery(String foldedQuery, String... fields) {
        if (foldedQuery == null || foldedQuery.isEmpty()) return true;
        for (String field : fields) {
            if (field != null && foldForSearch(field).contains(foldedQuery)) {
                return true;
            }
        }
        return false;
    }
}
