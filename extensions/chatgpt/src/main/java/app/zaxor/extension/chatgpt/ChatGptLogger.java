// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptLogger.java
// Java / Android API 26+ / Local-only ring-buffer diagnostic logger for Zaxor ChatGPT

package app.zaxor.extension.chatgpt;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * In-memory ring-buffer logger (zero network egress) viewable and exportable inside Zaxor ChatGPT Settings.
 */
public final class ChatGptLogger {

    private static final int MAX_ENTRIES = 250;
    private static final List<String> BUFFER = new ArrayList<>(MAX_ENTRIES);

    private ChatGptLogger() {
    }

    public static void info(String tag, String message) {
        append("I", tag, message);
    }

    public static void warn(String tag, String message) {
        append("W", tag, message);
    }

    public static void error(String tag, String message, Throwable t) {
        String detail = t == null ? message : message + ": " + t.getClass().getSimpleName() + ": " + t.getMessage();
        append("E", tag, detail);
    }

    private static void append(String level, String tag, String message) {
        String ts = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(new Date());
        String line = ts + " [" + level + "/" + tag + "] " + (message == null ? "" : message);
        synchronized (BUFFER) {
            if (BUFFER.size() >= MAX_ENTRIES) {
                BUFFER.remove(0);
            }
            BUFFER.add(line);
        }
    }

    public static String dump() {
        synchronized (BUFFER) {
            if (BUFFER.isEmpty()) {
                return "(no diagnostic entries recorded yet)";
            }
            StringBuilder sb = new StringBuilder(BUFFER.size() * 64);
            for (String line : BUFFER) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        }
    }

    public static int size() {
        synchronized (BUFFER) {
            return BUFFER.size();
        }
    }

    public static void clear() {
        synchronized (BUFFER) {
            BUFFER.clear();
        }
    }
}
