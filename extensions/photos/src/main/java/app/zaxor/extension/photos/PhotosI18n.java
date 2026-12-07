// extensions/photos/src/main/java/app/zaxor/extension/photos/PhotosI18n.java
// Java / Android API 26+ / Bilingual VI/EN resolver and diacritic-free Vietnamese search helper

package app.zaxor.extension.photos;

import java.text.Normalizer;
import java.util.Locale;

@SuppressWarnings("unused")
public final class PhotosI18n {

    private PhotosI18n() {
    }

    public static boolean isVietnamese() {
        String lang = PhotosSettings.getLanguage();
        if ("vi".equals(lang)) return true;
        if ("en".equals(lang)) return false;
        Locale def = Locale.getDefault();
        return def != null && "vi".equalsIgnoreCase(def.getLanguage());
    }

    public static String t(String en, String vi) {
        return isVietnamese() ? vi : en;
    }

    public static String normalizeSearch(String input) {
        if (input == null || input.isEmpty()) return "";
        String norm = Normalizer.normalize(input, Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder(norm.length());
        for (int i = 0; i < norm.length(); i++) {
            char c = norm.charAt(i);
            int type = Character.getType(c);
            if (type == Character.NON_SPACING_MARK
                    || type == Character.COMBINING_SPACING_MARK
                    || type == Character.ENCLOSING_MARK) {
                continue;
            }
            if (c == '\u0111' || c == '\u0110') {
                sb.append('d');
            } else {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString().trim();
    }
}
