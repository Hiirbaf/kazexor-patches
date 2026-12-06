// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptCustomFont.java
// Java / Android API 26+ / Custom UI & Monospace font runtime engine for Compose, Valdi & Spaces
// Portions derived from ch3thanhs/stylus (GPL-3.0), enhanced with live/restart Zaxor Settings gating. Modified 2026-12-06 by KazeXor.

package app.zaxor.extension.chatgpt;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Build;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@SuppressWarnings("unused")
public final class ChatGptCustomFont {

    private static final String FONT_DIR = "zaxor/chatgpt/fonts/";
    private static final String DESIGN_FONT_PATH =
            "composeResources/com.openai.kmp.platform.design.resources/font/";
    private static final ConcurrentMap<Typeface, String> FEATURE_TYPEFACES = new ConcurrentHashMap<>();

    private static volatile FontConfig uiConfig;
    private static volatile FontConfig monoConfig;

    private ChatGptCustomFont() {
    }

    public static void initialize(Context context) {
        if (context == null) {
            return;
        }
        ChatGptSettings.init(context);
        AssetManager assets = context.getAssets();
        if (assets == null) {
            return;
        }
        uiConfig = loadFont(assets, "ui-font");
        monoConfig = loadFont(assets, "mono-font");
    }

    private static FontConfig loadFont(AssetManager assets, String name) {
        String path = FONT_DIR + name;
        try (BufferedReader input = new BufferedReader(new InputStreamReader(
                assets.open(path + "-config.txt"), StandardCharsets.UTF_8))) {
            boolean hasWeight = "1".equals(input.readLine());
            boolean hasItalic = "1".equals(input.readLine());
            String features = input.readLine();
            Typeface baseFont = new Typeface.Builder(assets, path).build();
            if (baseFont != null) {
                return new FontConfig(assets, path, baseFont, hasWeight, hasItalic, features);
            }
        } catch (IOException | RuntimeException ignored) {
            // Font asset not installed by patch or unreadable -> gracefully fall back to stock font.
        }
        return null;
    }

    private static FontConfig activeUiConfig() {
        return ChatGptSettings.isActive(ChatGptPatchFeature.CUSTOM_FONT) ? uiConfig : null;
    }

    private static FontConfig activeMonoConfig() {
        return ChatGptSettings.isActive(ChatGptPatchFeature.CUSTOM_MONOSPACE_FONT) ? monoConfig : null;
    }

    public static Typeface composeTypeface(String family, int weight, int style) {
        if ("monospace".equals(family)) {
            return customTypeface(activeMonoConfig(), weight, style != 0);
        }
        if (family == null || "sans-serif".equals(family)) {
            return customTypeface(activeUiConfig(), weight, style != 0);
        }
        return null;
    }

    public static Typeface composeDesignTypeface(String path) {
        if (path == null) {
            return null;
        }
        if ((DESIGN_FONT_PATH + "openai_sans_medium.ttf").equals(path)) {
            return customTypeface(activeUiConfig(), 500, false);
        }
        if ((DESIGN_FONT_PATH + "soehne_kraeftig.ttf").equals(path)) {
            return customTypeface(activeUiConfig(), 700, false);
        }
        return null;
    }

    public static Typeface valdiTypeface(String name, String family, float weight, boolean italic) {
        int requestedWeight = Float.isFinite(weight) && weight > 0 ? Math.round(weight) : 400;
        boolean monospace = isValdiMonospaceFamily(name) || isValdiMonospaceFamily(family);
        if (!monospace && !isValdiSansFamily(name) && !isValdiSansFamily(family)) {
            return null;
        }

        String alias = normalizeAlias(name);
        int aliasWeight = aliasWeight(alias);
        boolean aliasItalic = aliasItalic(alias);
        if (aliasWeight == 0 && !aliasItalic) {
            alias = normalizeAlias(family);
            aliasWeight = aliasWeight(alias);
            aliasItalic = aliasItalic(alias);
        }

        int resolvedWeight = requestedWeight == 400 && aliasWeight != 0 ? aliasWeight : requestedWeight;
        boolean resolvedItalic = italic || aliasItalic;
        return customTypeface(monospace ? activeMonoConfig() : activeUiConfig(), resolvedWeight, resolvedItalic);
    }

    public static Typeface valdiNamedTypeface(String name, int weight, int style) {
        return valdiTypeface(name, null, weight, style == 2);
    }

    public static Typeface monospaceTypeface() {
        Typeface typeface = customTypeface(activeMonoConfig(), 400, false);
        return typeface != null ? typeface : Typeface.MONOSPACE;
    }

    static boolean isValdiMonospaceFamily(String name) {
        if (name == null) {
            return false;
        }
        String family = name.toLowerCase(Locale.ROOT);
        return family.equals("monospace") || family.startsWith("monospace-")
                || family.equals("menlo") || family.startsWith("menlo-") || family.startsWith("menlo_")
                || family.equals("ui-monospace") || family.equals("sfmono-regular");
    }

    static String normalizeAlias(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace('_', '-');
    }

    static int aliasWeight(String alias) {
        if (alias.endsWith("-italic")) {
            alias = alias.substring(0, alias.length() - "-italic".length());
        }
        if (alias.endsWith("-demi-bold") || alias.endsWith("-semibold")) {
            return 600;
        }
        if (alias.endsWith("-bold")) {
            return 700;
        }
        if (alias.endsWith("-black") || alias.endsWith("-heavy")) {
            return 900;
        }
        if (alias.endsWith("-medium")) {
            return 500;
        }
        return alias.endsWith("-light") ? 300 : 0;
    }

    static boolean aliasItalic(String alias) {
        return alias.endsWith("-italic");
    }

    static boolean isValdiSansFamily(String name) {
        if (name == null) {
            return false;
        }
        switch (name) {
            case "default":
            case "system":
            case "system-ui":
            case "sans-serif":
            case "Roboto":
            case "OpenAI Sans":
            case "body":
            case "title1":
            case "title2":
            case "title3":
                return true;
            default:
                return name.startsWith("system-") || name.startsWith("sans-serif-");
        }
    }

    private static Typeface customTypeface(FontConfig current, int requestedWeight, boolean italic) {
        if (current == null) {
            return null;
        }
        int weight = Math.max(1, Math.min(requestedWeight, 1000));
        int key = weight * 2 + (italic ? 1 : 0);
        return current.fonts.computeIfAbsent(key, unused -> {
            Typeface result;
            try {
                if (current.hasWeight || current.hasItalic) {
                    String axes = current.hasWeight ? "'wght' " + weight : "";
                    if (current.hasItalic) {
                        axes += (axes.isEmpty() ? "" : ", ") + "'ital' " + (italic ? 1 : 0);
                    }
                    result = new Typeface.Builder(current.assets, current.path)
                            .setFontVariationSettings(axes)
                            .setWeight(weight)
                            .setItalic(italic && current.hasItalic)
                            .build();
                    if (result != null && italic && !current.hasItalic) {
                        result = createWeighted(result, weight, true);
                    }
                } else {
                    result = createWeighted(current.baseTypeface, weight, italic);
                }
            } catch (RuntimeException ignored) {
                return null;
            }
            if (result != null && current.features != null) {
                FEATURE_TYPEFACES.put(result, current.features);
            }
            return result;
        });
    }

    private static Typeface createWeighted(Typeface base, int weight, boolean italic) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return Typeface.create(base, weight, italic);
        }
        int style = (weight >= 600 ? Typeface.BOLD : Typeface.NORMAL) | (italic ? Typeface.ITALIC : Typeface.NORMAL);
        return Typeface.create(base, style);
    }

    public static Typeface setTypeface(Paint paint, Typeface typeface) {
        String oldCustom = customFeaturesOf(paint.getTypeface());
        Typeface result = paint.setTypeface(typeface);
        String newCustom = customFeaturesOf(paint.getTypeface());
        if (oldCustom != null || newCustom != null) {
            String features = paint.getFontFeatureSettings();
            if (oldCustom != null) {
                features = removeCustomFeatures(features, oldCustom);
            }
            if (newCustom != null) {
                features = mergeFeatures(removeCustomFeatures(features, newCustom), newCustom);
            }
            paint.setFontFeatureSettings(features);
        }
        return result;
    }

    public static void setFontFeatureSettings(Paint paint, String original) {
        paint.setFontFeatureSettings(featuresFor(paint.getTypeface(), original));
    }

    public static void setViewTypeface(TextView view, Typeface typeface) {
        String oldCustom = customFeaturesOf(view.getTypeface());
        view.setTypeface(typeface);
        String newCustom = customFeaturesOf(view.getTypeface());
        if (oldCustom != null || newCustom != null) {
            String features = view.getFontFeatureSettings();
            if (oldCustom != null) {
                features = removeCustomFeatures(features, oldCustom);
            }
            if (newCustom != null) {
                features = mergeFeatures(removeCustomFeatures(features, newCustom), newCustom);
            }
            view.setFontFeatureSettings(features);
        }
    }

    public static void setViewFontFeatureSettings(TextView view, String original) {
        view.setFontFeatureSettings(featuresFor(view.getTypeface(), original));
    }

    private static String featuresFor(Typeface typeface, String original) {
        String custom = customFeaturesOf(typeface);
        if (custom == null) {
            return original;
        }
        return mergeFeatures(removeCustomFeatures(original, custom), custom);
    }

    private static String customFeaturesOf(Typeface typeface) {
        return typeface == null ? null : FEATURE_TYPEFACES.get(typeface);
    }

    static String mergeFeatures(String original, String custom) {
        return original == null || original.isEmpty() ? custom : original + ", " + custom;
    }

    static String removeCustomFeatures(String original, String custom) {
        if (custom.equals(original)) {
            return null;
        }
        String suffix = ", " + custom;
        return original != null && original.endsWith(suffix)
                ? original.substring(0, original.length() - suffix.length()) : original;
    }

    private static final class FontConfig {
        final AssetManager assets;
        final String path;
        final Typeface baseTypeface;
        final boolean hasWeight;
        final boolean hasItalic;
        final String features;
        final ConcurrentMap<Integer, Typeface> fonts = new ConcurrentHashMap<>();

        FontConfig(AssetManager assets, String path, Typeface baseTypeface,
                   boolean hasWeight, boolean hasItalic, String features) {
            this.assets = assets;
            this.path = path;
            this.baseTypeface = baseTypeface;
            this.hasWeight = hasWeight;
            this.hasItalic = hasItalic;
            this.features = features;
        }
    }
}
