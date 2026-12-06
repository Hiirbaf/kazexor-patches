/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.extension.threads.feed;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import app.zaxor.extension.threads.settings.FamilyNames;
import app.zaxor.extension.threads.settings.Settings;
import app.zaxor.extension.threads.settings.SettingsStatus;
import app.zaxor.extension.threads.shared.diagnostics.HookStatus;

/**
 * Evaluates user-defined feed post filtering rules (keywords, #hashtags, @users, /regex/,
 * reposts, quote posts, links, AI-labeled posts, ghost posts, verified accounts).
 *
 * <p>The bottom stub methods are rewritten at patch time by {@code FilterFeedPostsPatch} using
 * Pando field-name hashes. Unpatched, they answer null/false and every post stays.
 */
public final class FeedPostFilter {
    private static final Pattern URL_PATTERN = Pattern.compile(
            "(?i)(https?://|www\\.|\\b[a-z0-9-]+\\.[a-z]{2,}/)");

    private static volatile String cachedRaw;
    private static volatile CompiledRules cachedRules = CompiledRules.EMPTY;

    private FeedPostFilter() {
    }

    static final class CompiledRules {
        static final CompiledRules EMPTY = new CompiledRules(
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList());

        final List<String> keywords;
        final List<String> users;
        final List<Pattern> regexes;

        CompiledRules(List<String> keywords, List<String> users, List<Pattern> regexes) {
            this.keywords = keywords;
            this.users = users;
            this.regexes = regexes;
        }

        boolean isEmpty() {
            return keywords.isEmpty() && users.isEmpty() && regexes.isEmpty();
        }
    }

    public static boolean anyRuleEnabled() {
        if (!SettingsStatus.filterFeedPosts()) return false;
        return Settings.FILTER_FEED_POSTS.get()
                || Settings.HIDE_FEED_REPOSTS.get()
                || Settings.HIDE_FEED_QUOTES.get()
                || Settings.HIDE_FEED_LINKS.get()
                || Settings.HIDE_AI_LABELED_POSTS.get()
                || Settings.HIDE_GHOST_FEED_POSTS.get()
                || Settings.HIDE_VERIFIED_POSTS.get();
    }

    public static boolean shouldFilterMedia(Object media) {
        if (media == null) return false;
        try {
            if (Settings.HIDE_FEED_REPOSTS.get() && isRepost(media)) {
                HookStatus.counted(FamilyNames.FILTER_FEED_POSTS, "reposts filtered");
                return true;
            }
            if (Settings.HIDE_FEED_QUOTES.get() && isQuotePost(media)) {
                HookStatus.counted(FamilyNames.FILTER_FEED_POSTS, "quote posts filtered");
                return true;
            }
            if (Settings.HIDE_AI_LABELED_POSTS.get() && isAiLabeled(media)) {
                HookStatus.counted(FamilyNames.FILTER_FEED_POSTS, "AI-labeled posts filtered");
                return true;
            }
            if (Settings.HIDE_GHOST_FEED_POSTS.get() && isGhostPost(media)) {
                HookStatus.counted(FamilyNames.FILTER_FEED_POSTS, "ghost posts filtered");
                return true;
            }
            if (Settings.HIDE_VERIFIED_POSTS.get() && isAuthorVerified(media)) {
                HookStatus.counted(FamilyNames.FILTER_FEED_POSTS, "verified-account posts filtered");
                return true;
            }

            boolean checkLinks = Settings.HIDE_FEED_LINKS.get();
            boolean checkPatterns = Settings.FILTER_FEED_POSTS.get();
            if (!checkLinks && !checkPatterns) return false;

            CompiledRules rules = checkPatterns ? compiled(FeedFilterSettings.FEED_FILTER_PATTERNS.get()) : CompiledRules.EMPTY;
            if (!checkLinks && rules.isEmpty()) return false;

            if (checkPatterns && !rules.users.isEmpty()) {
                String author = mediaUsername(media);
                if (author != null && rules.users.contains(author.toLowerCase(Locale.ROOT))) {
                    HookStatus.counted(FamilyNames.FILTER_FEED_POSTS, "muted-user posts filtered");
                    return true;
                }
            }

            String linkUrl = mediaLink(media);
            if (checkLinks && linkUrl != null && !linkUrl.isEmpty()) {
                HookStatus.counted(FamilyNames.FILTER_FEED_POSTS, "link posts filtered");
                return true;
            }

            String text = combinedText(media, linkUrl);
            if (checkLinks && !text.isEmpty() && URL_PATTERN.matcher(text).find()) {
                HookStatus.counted(FamilyNames.FILTER_FEED_POSTS, "link posts filtered");
                return true;
            }
            if (checkPatterns && matchesText(text, rules)) {
                HookStatus.counted(FamilyNames.FILTER_FEED_POSTS, "pattern-matched posts filtered");
                return true;
            }
            return false;
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.FILTER_FEED_POSTS, "media check", t);
            return false;
        }
    }

    static CompiledRules compiled(String raw) {
        String key = raw == null ? "" : raw;
        if (key.equals(cachedRaw)) return cachedRules;
        CompiledRules parsed = parseRules(key);
        cachedRaw = key;
        cachedRules = parsed;
        return parsed;
    }

    public static CompiledRules parseRules(String raw) {
        if (raw == null || raw.trim().isEmpty()) return CompiledRules.EMPTY;
        List<String> keywords = new ArrayList<>();
        List<String> users = new ArrayList<>();
        List<Pattern> regexes = new ArrayList<>();
        for (String token : raw.split("[,\\r\\n]+")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) continue;
            if (trimmed.startsWith("@") && trimmed.length() > 1) {
                users.add(trimmed.substring(1).toLowerCase(Locale.ROOT));
            } else if (trimmed.length() >= 3 && trimmed.startsWith("/") && trimmed.endsWith("/")) {
                String expr = trimmed.substring(1, trimmed.length() - 1);
                if (expr.length() <= 160) {
                    try {
                        regexes.add(Pattern.compile(expr, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
                    } catch (PatternSyntaxException ignored) {
                        keywords.add(trimmed.toLowerCase(Locale.ROOT));
                    }
                }
            } else {
                keywords.add(trimmed.toLowerCase(Locale.ROOT));
            }
        }
        return new CompiledRules(keywords, users, regexes);
    }

    public static boolean matchesText(String text, CompiledRules rules) {
        if (text == null || text.isEmpty() || rules == null || rules.isEmpty()) return false;
        String lower = text.toLowerCase(Locale.ROOT);
        for (String kw : rules.keywords) {
            if (lower.contains(kw)) return true;
        }
        for (Pattern rx : rules.regexes) {
            if (rx.matcher(text).find()) return true;
        }
        return false;
    }

    private static String combinedText(Object media, String linkUrl) {
        StringBuilder sb = new StringBuilder();
        append(sb, mediaText(media));
        append(sb, mediaCaption(media));
        append(sb, linkUrl);
        return sb.toString();
    }

    private static void append(StringBuilder sb, String part) {
        if (part == null || part.isEmpty()) return;
        if (sb.length() > 0) sb.append('\n');
        sb.append(part);
    }

    // Patch-time generated bytecode stubs:
    static String mediaText(Object media) { return null; }
    static String mediaCaption(Object media) { return null; }
    static String mediaLink(Object media) { return null; }
    static String mediaUsername(Object media) { return null; }
    static boolean isRepost(Object media) { return false; }
    static boolean isQuotePost(Object media) { return false; }
    static boolean isAiLabeled(Object media) { return false; }
    static boolean isGhostPost(Object media) { return false; }
    static boolean isAuthorVerified(Object media) { return false; }
}
