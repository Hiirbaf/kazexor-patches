// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptI18n.java
// Java / Android API 26+ / Bilingual Vietnamese & English localization + diacritic-insensitive search

package app.zaxor.extension.chatgpt;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Bilingual Vietnamese / English text resolution and diacritic-insensitive search helper for
 * Zaxor ChatGPT Settings.
 */
public final class ChatGptI18n {

    public static final String LANG_AUTO = "auto";
    public static final String LANG_VI = "vi";
    public static final String LANG_EN = "en";

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private ChatGptI18n() {
    }

    public static boolean isVietnamese() {
        String pref = ChatGptSettings.getLanguage();
        if (LANG_VI.equals(pref)) {
            return true;
        }
        if (LANG_EN.equals(pref)) {
            return false;
        }
        Locale locale = Locale.getDefault();
        return locale != null && "vi".equalsIgnoreCase(locale.getLanguage());
    }

    public static String t(String en, String vi) {
        return isVietnamese() ? vi : en;
    }

    /**
     * Normalizes text to lowercase ASCII for Vietnamese diacritic-insensitive search
     * (e.g. {@code "tiếng việt đ"} -> {@code "tieng viet d"}).
     */
    public static String normalizeSearch(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        String lowered = input.toLowerCase(Locale.ROOT)
                .replace('\u0111', 'd')
                .replace('\u0110', 'd');
        String decomposed = Normalizer.normalize(lowered, Normalizer.Form.NFD);
        return COMBINING_MARKS.matcher(decomposed).replaceAll("").trim();
    }
}
