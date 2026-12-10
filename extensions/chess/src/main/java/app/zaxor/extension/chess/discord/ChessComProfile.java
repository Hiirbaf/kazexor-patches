package app.zaxor.extension.chess.discord;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import app.zaxor.extension.chess.Utils;

final class ChessComProfile {
    private static final long TTL_MS = 10 * 60_000;
    private static volatile String cachedFor = "";
    private static volatile String rating = "";
    private static volatile long fetchedAt;
    private static volatile boolean fetching;

    private ChessComProfile() {}

    static String rating() { return rating; }

    static void refresh(String user, Runnable onDone) {
        if (!user.matches("[A-Za-z0-9_-]{3,25}")) { rating = ""; return; }
        long now = System.currentTimeMillis();
        if (fetching || (user.equals(cachedFor) && now - fetchedAt < TTL_MS)) return;
        fetching = true;
        cachedFor = user;
        fetchedAt = now;
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(
                    "https://api.chess.com/pub/player/" + user.toLowerCase(Locale.ROOT) + "/stats")
                    .openConnection();
                c.setRequestProperty("User-Agent", "ChessX0R-DiscordRPC");
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                if (c.getResponseCode() != 200) return;
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(
                        new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                    for (String l; (l = r.readLine()) != null; ) sb.append(l);
                }
                JSONObject stats = new JSONObject(sb.toString());
                String text = "";
                text = add(text, stats, "chess_rapid", "\u23F1\uFE0F");
                text = add(text, stats, "chess_blitz", "\u26A1\uFE0F");
                text = add(text, stats, "chess_bullet", "\u2604\uFE0F");
                rating = text;
                onDone.run();
            } catch (Throwable t) {
                Utils.logError("chess.com stats failed", t);
            } finally {
                fetching = false;
            }
        }, "chess-profile").start();
    }

    private static String add(String acc, JSONObject s, String key, String label) {
        JSONObject mode = s.optJSONObject(key);
        JSONObject last = mode == null ? null : mode.optJSONObject("last");
        if (last == null) return acc;
        String part = label + " " + last.optInt("rating");
        return acc.isEmpty() ? part : acc + " · " + part;
    }
}
