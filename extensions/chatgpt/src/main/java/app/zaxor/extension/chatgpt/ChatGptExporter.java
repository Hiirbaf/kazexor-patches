// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptExporter.java
// Java / Android API 26+ / Multi-format (Markdown, HTML, JSON, TXT) chat exporter, bulk backup & local search
// Portions derived from lokesh-sparrow/loki-patches (GPL-3.0), expanded with 4 formats, bulk export & local search. Modified 2026-12-06 by KazeXor.

package app.zaxor.extension.chatgpt;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads ChatGPT's local conversation SQLite database ({@code files/sessions/.../databases/*_conversations.db})
 * and supports per-chat export (Markdown, HTML, JSON, Plain Text), bulk backup of all local chats,
 * and Vietnamese/English diacritic-insensitive local history search.
 */
@SuppressWarnings("unused")
public final class ChatGptExporter {

    private static final String ICON_FILE =
            "composeResources/com.openai.kmp.platform.design.resources/drawable/ds_arrow_down_line_horizontal_regular_24.xml";
    private static Object menuIconCache;

    private ChatGptExporter() {
    }

    public static final class ChatSummary {
        public final String id;
        public final String title;
        public final String createdIso;
        public final String modifiedIso;
        public final String preview;

        public ChatSummary(String id, String title, String createdIso, String modifiedIso, String preview) {
            this.id = id;
            this.title = title;
            this.createdIso = createdIso;
            this.modifiedIso = modifiedIso;
            this.preview = preview;
        }
    }

    // ---------------------------------------------------------------- Per-chat ⋮ Menu Integration

    public static void injectMenuItem(Object source, Object builder) {
        if (!ChatGptSettings.isActive(ChatGptPatchFeature.EXPORT_CHATS)) {
            return;
        }
        try {
            ClassLoader loader = builder.getClass().getClassLoader();
            try {
                Field mode = source.getClass().getDeclaredField("a");
                Field id = source.getClass().getDeclaredField("b");
                mode.setAccessible(true);
                id.setAccessible(true);
                if (mode.getBoolean(source) && id.get(source) != null) {
                    return;
                }
            } catch (NoSuchFieldException ignored) {
            }
            Activity activity = ChatGptRuntime.currentActivity();
            if (activity == null) {
                return;
            }
            int label = activity.getResources().getIdentifier("zaxor_export_chat", "string", activity.getPackageName());
            if (label == 0) {
                return;
            }

            Method addMethod = null;
            for (Method m : ChatGptNames.loadClass("menuItem", true, loader).getDeclaredMethods()) {
                if (m.getName().equals(ChatGptNames.get("menuItemMethod"))
                        && m.getParameterTypes().length == 12
                        && m.getParameterTypes()[0].isInstance(builder)
                        && m.getParameterTypes()[1] == int.class) {
                    addMethod = m;
                    break;
                }
            }
            if (addMethod == null) {
                throw new IllegalStateException("ChatGPT menu item builder not found");
            }
            Class<?> function0 = Class.forName("kotlin.jvm.functions.Function0", true, loader);
            Object onClick = Proxy.newProxyInstance(loader, new Class<?>[]{function0}, (proxy, method, args) -> {
                if ("invoke".equals(method.getName())) {
                    Activity act = ChatGptRuntime.currentActivity();
                    if (act != null) {
                        promptAndExportCurrent(act);
                    }
                    return kotlinUnit(loader);
                }
                return handleObjectMethod(proxy, method, args);
            });
            addMethod.setAccessible(true);
            addMethod.invoke(null, builder, label, onClick, false, false, false, false, false,
                    resolveMenuIcon(loader), 0, null, 1788);
        } catch (Throwable t) {
            ChatGptLogger.error("ExportMenu", "Failed injecting export menu row", t);
        }
    }

    private static Object resolveMenuIcon(ClassLoader loader) throws Exception {
        if (menuIconCache != null) {
            return menuIconCache;
        }
        final Object icon = ChatGptRuntime.createDesignIcon(
                loader, "drawable:ds_arrow_down_line_horizontal_regular_24", ICON_FILE);
        Method drawMethod = null;
        Class<?> iconType = ChatGptNames.loadClass("icon", true, loader);
        for (Method m : ChatGptNames.loadClass("iconDraw", true, loader).getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (m.getName().equals(ChatGptNames.get("iconDrawMethod"))
                    && p.length == 7 && p[1] == iconType && p[3] == long.class) {
                drawMethod = m;
                break;
            }
        }
        if (drawMethod == null) {
            throw new IllegalStateException("Icon painter not found");
        }
        drawMethod.setAccessible(true);
        final Method paint = drawMethod;
        Field emptyMod = ChatGptNames.loadClass("modifier", true, loader)
                .getDeclaredField(ChatGptNames.get("modifierField"));
        emptyMod.setAccessible(true);
        final Object modifier = emptyMod.get(null);
        Class<?> function3 = Class.forName("kotlin.jvm.functions.Function3", true, loader);
        Object content = Proxy.newProxyInstance(loader, new Class<?>[]{function3}, (proxy, method, args) -> {
            if ("invoke".equals(method.getName())) {
                int flags = (Integer) args[2];
                paint.invoke(null, args[0], icon, modifier, 0L, args[1], 56 | (flags & 14), 6);
                return kotlinUnit(loader);
            }
            return handleObjectMethod(proxy, method, args);
        });
        Class<?> holder = ChatGptNames.loadClass("composable", true, loader);
        Constructor<?> ctor = null;
        for (Constructor<?> c : holder.getDeclaredConstructors()) {
            Class<?>[] p = c.getParameterTypes();
            if (p.length == 3 && p[0] == int.class && p[2] == boolean.class) {
                ctor = c;
                break;
            }
        }
        if (ctor == null) {
            throw new IllegalStateException("Composable holder constructor not found");
        }
        ctor.setAccessible(true);
        menuIconCache = ctor.newInstance(0x10C1E5D, content, false);
        return menuIconCache;
    }

    private static Object kotlinUnit(ClassLoader loader) {
        try {
            Field f = ChatGptNames.loadClass("unit", true, loader)
                    .getDeclaredField(ChatGptNames.get("unitField"));
            f.setAccessible(true);
            return f.get(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object handleObjectMethod(Object proxy, Method method, Object[] args) {
        switch (method.getName()) {
            case "hashCode": return System.identityHashCode(proxy);
            case "equals": return args != null && args.length > 0 && proxy == args[0];
            case "toString": return "ZaxorChatGptExport";
            default: return null;
        }
    }

    // ---------------------------------------------------------------- Export Flows

    public static void promptAndExportCurrent(Activity activity) {
        String configured = ChatGptSettings.getExportFormat();
        if (!ChatGptSettings.EXPORT_FORMAT_ASK.equals(configured)) {
            exportCurrentChat(activity, configured);
            return;
        }
        String[] labels = {
                "Markdown (.md)",
                ChatGptI18n.t("Styled HTML (.html — Print to PDF)", "HTML đẹp mắt (.html — In PDF dễ dàng)"),
                ChatGptI18n.t("Structured JSON (.json)", "Dữ liệu JSON (.json)"),
                ChatGptI18n.t("Plain Text (.txt)", "Văn bản thuần (.txt)")
        };
        String[] formats = {
                ChatGptSettings.EXPORT_FORMAT_MD,
                ChatGptSettings.EXPORT_FORMAT_HTML,
                ChatGptSettings.EXPORT_FORMAT_JSON,
                ChatGptSettings.EXPORT_FORMAT_TXT
        };
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        AlertDialog dlg = new AlertDialog.Builder(activity)
                .setTitle(ChatGptI18n.t("Export chat as...", "Xuất đoạn chat dưới dạng..."))
                .setItems(labels, (d, which) -> exportCurrentChat(activity, formats[which]))
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        ChatGptRuntime.applySecureWindowFlag(dlg.getWindow());
        dlg.show();
    }

    public static void exportCurrentChat(Activity activity, String format) {
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            ChatSummary found = null;
            try {
                String id = openChatId(activity);
                if (id != null) {
                    found = findChatById(activity, id);
                }
            } catch (Throwable t) {
                ChatGptLogger.error("Export", "Lookup current chat failed", t);
            }
            final ChatSummary chat = found;
            main.post(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                if (chat == null) {
                    AlertDialog dlg = new AlertDialog.Builder(activity)
                            .setTitle(ChatGptI18n.t("Export chat", "Xuất đoạn chat"))
                            .setMessage(ChatGptI18n.t(
                                    "This conversation is not cached locally yet (temporary chats are never saved to SQLite). Reopen a saved chat and try again.",
                                    "Đoạn chat này chưa được lưu cục bộ trên máy (chat tạm thời không lưu trong SQLite). Hãy mở lại một đoạn chat đã lưu rồi thử lại."))
                            .setPositiveButton(android.R.string.ok, null)
                            .create();
                    ChatGptRuntime.applySecureWindowFlag(dlg.getWindow());
                    dlg.show();
                } else {
                    exportChatSummary(activity, chat, format);
                }
            });
        }, "zaxor-cg-export").start();
    }

    public static void exportChatSummary(Activity activity, ChatSummary chat, String format) {
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            try {
                List<String[]> turns = loadTurns(activity, chat.id);
                if (turns.isEmpty()) {
                    throw new IllegalStateException("No visible messages found in local database.");
                }
                String ext = normalizeExtension(format);
                String mime = mimeTypeFor(ext);
                String content = renderFormat(ext, chat.title, formatDay(chat.createdIso), turns,
                        ChatGptSettings.isExportIncludeMeta());
                String name = buildFileName(chat.title, ext);
                Uri uri = saveToDownloads(activity, "ChatGPT", name, mime, content);
                main.post(() -> {
                    if (activity.isFinishing() || activity.isDestroyed()) {
                        return;
                    }
                    Toast.makeText(activity,
                            ChatGptI18n.t("Saved: Downloads/ChatGPT/", "Đã lưu: Downloads/ChatGPT/") + name,
                            Toast.LENGTH_LONG).show();
                    if (ChatGptSettings.isExportShareAfter() && uri != null && !"file".equals(uri.getScheme())) {
                        Intent send = new Intent(Intent.ACTION_SEND)
                                .setType(mime)
                                .putExtra(Intent.EXTRA_STREAM, uri)
                                .putExtra(Intent.EXTRA_SUBJECT, chat.title)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        try {
                            activity.startActivity(Intent.createChooser(send,
                                    ChatGptI18n.t("Share ", "Chia sẻ ") + name)
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                        } catch (Throwable ignored) {
                        }
                    }
                });
            } catch (Throwable t) {
                ChatGptLogger.error("Export", "Save chat failed", t);
                main.post(() -> Toast.makeText(activity,
                        ChatGptI18n.t("Export failed: ", "Xuất thất bại: ") + t.getMessage(),
                        Toast.LENGTH_LONG).show());
            }
        }, "zaxor-cg-export-save").start();
    }

    /** Exports every locally cached conversation into a combined JSON or Markdown archive. */
    public static void bulkExportAllChats(Activity activity, String format) {
        Handler main = new Handler(Looper.getMainLooper());
        Toast.makeText(activity,
                ChatGptI18n.t("Scanning local ChatGPT database...", "Đang quét cơ sở dữ liệu ChatGPT cục bộ..."),
                Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                List<ChatSummary> all = listLocalChats(activity, 500);
                if (all.isEmpty()) {
                    main.post(() -> Toast.makeText(activity,
                            ChatGptI18n.t("No locally cached chats found.", "Không tìm thấy đoạn chat nào trong bộ nhớ cục bộ."),
                            Toast.LENGTH_LONG).show());
                    return;
                }
                String stamp = new SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(new Date());
                boolean asJson = ChatGptSettings.EXPORT_FORMAT_JSON.equals(format);
                String name = "ChatGPT_Bulk_Backup_" + stamp + (asJson ? ".json" : ".md");
                String mime = asJson ? "application/json" : "text/markdown";
                File dbFile = findDatabase(activity);
                if (dbFile == null || !dbFile.exists()) {
                    main.post(() -> Toast.makeText(activity,
                            ChatGptI18n.t("No locally cached chats found.", "Không tìm thấy đoạn chat nào trong bộ nhớ cục bộ."),
                            Toast.LENGTH_LONG).show());
                    return;
                }
                String payload;
                int exported = 0;
                try (SQLiteDatabase db = SQLiteDatabase.openDatabase(
                        dbFile.getPath(), null, SQLiteDatabase.OPEN_READONLY)) {
                    if (asJson) {
                        JSONObject root = new JSONObject();
                        root.put("exported_at", new Date().toString());
                        root.put("source", "KazeXor ChatGPT Patches");
                        JSONArray chatsArr = new JSONArray();
                        for (ChatSummary chat : all) {
                            List<String[]> turns = loadTurns(db, chat.id);
                            if (turns.isEmpty()) {
                                continue;
                            }
                            JSONObject item = new JSONObject();
                            item.put("id", chat.id);
                            item.put("title", chat.title);
                            item.put("created", chat.createdIso);
                            item.put("modified", chat.modifiedIso);
                            JSONArray arr = new JSONArray();
                            for (String[] turn : turns) {
                                JSONObject msg = new JSONObject();
                                msg.put("role", turn[0]);
                                msg.put("content", turn[1]);
                                arr.put(msg);
                            }
                            item.put("messages", arr);
                            chatsArr.put(item);
                            exported++;
                        }
                        root.put("count", exported);
                        root.put("conversations", chatsArr);
                        payload = root.toString(2);
                    } else {
                        StringBuilder body = new StringBuilder();
                        for (ChatSummary chat : all) {
                            List<String[]> turns = loadTurns(db, chat.id);
                            if (turns.isEmpty()) {
                                continue;
                            }
                            body.append("\n========================================\n\n");
                            body.append(renderMarkdown(chat.title, formatDay(chat.createdIso), turns, true));
                            exported++;
                        }
                        payload = "# ChatGPT Bulk Archive\n\n*Exported " + exported
                                + " cached conversations via KazeXor Patches*\n\n" + body;
                    }
                }
                saveToDownloads(activity, "ChatGPT", name, mime, payload);
                final int count = exported;
                main.post(() -> Toast.makeText(activity,
                        ChatGptI18n.t("Exported " + count + " chats to Downloads/ChatGPT/" + name,
                                "Đã sao lưu " + count + " cuộc trò chuyện tới Downloads/ChatGPT/" + name),
                        Toast.LENGTH_LONG).show());
            } catch (Throwable t) {
                ChatGptLogger.error("BulkExport", "Bulk export failed", t);
                main.post(() -> Toast.makeText(activity,
                        ChatGptI18n.t("Bulk export failed: ", "Sao lưu hàng loạt lỗi: ") + t.getMessage(),
                        Toast.LENGTH_LONG).show());
            }
        }, "zaxor-cg-bulk").start();
    }

    // ---------------------------------------------------------------- SQLite Database Reader & Search

    static File findDatabase(Context context) {
        File best = null;
        File[] users = new File(context.getFilesDir(), "sessions").listFiles();
        if (users == null) {
            return null;
        }
        for (File user : users) {
            File[] workspaces = user.listFiles();
            if (workspaces == null) {
                continue;
            }
            for (File workspace : workspaces) {
                File[] dbs = new File(workspace, "databases").listFiles();
                if (dbs == null) {
                    continue;
                }
                for (File db : dbs) {
                    if (db.getName().endsWith("_conversations.db")
                            && (best == null || db.lastModified() > best.lastModified())) {
                        best = db;
                    }
                }
            }
        }
        return best;
    }

    static String openChatId(Context context) {
        File[] users = new File(context.getFilesDir(), "sessions").listFiles();
        File best = null;
        if (users != null) {
            for (File user : users) {
                File[] workspaces = user.listFiles();
                if (workspaces == null) {
                    continue;
                }
                for (File workspace : workspaces) {
                    File[] prefs = new File(workspace, "preferences").listFiles();
                    if (prefs == null) {
                        continue;
                    }
                    for (File f : prefs) {
                        if (f.getName().endsWith("_last_viewed_conversation.json")
                                && (best == null || f.lastModified() > best.lastModified())) {
                            best = f;
                        }
                    }
                }
            }
        }
        if (best == null) {
            return null;
        }
        try {
            String json = new String(java.nio.file.Files.readAllBytes(best.toPath()), StandardCharsets.UTF_8);
            return new JSONObject(json)
                    .getJSONObject("d")
                    .getJSONObject("conversation_reference")
                    .optString("conversation_id", null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static List<ChatSummary> listLocalChats(Context context, int limit) {
        File dbFile = findDatabase(context);
        if (dbFile == null) {
            return Collections.emptyList();
        }
        List<ChatSummary> out = new ArrayList<>();
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(dbFile.getPath(), null, SQLiteDatabase.OPEN_READONLY);
             Cursor c = db.rawQuery(
                     "SELECT id, conversation FROM DBConversation WHERE id IN (SELECT conversationId FROM DBMessage) LIMIT ?",
                     new String[]{String.valueOf(Math.max(1, limit))})) {
            while (c.moveToNext()) {
                String id = c.getString(0);
                try {
                    JSONObject conv = new JSONObject(c.getString(1));
                    String title = conv.optString("title", "").trim();
                    if (title.isEmpty() || "null".equals(title)) {
                        title = ChatGptI18n.t("Untitled chat", "Đoạn chat chưa đặt tên");
                    }
                    String created = conv.optString("creation_date", "");
                    String modified = conv.optString("modification_date", "");
                    out.add(new ChatSummary(id, title, created, modified, formatDay(modified.isEmpty() ? created : modified)));
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable t) {
            ChatGptLogger.error("LocalSearch", "Failed reading DBConversation", t);
        }
        Collections.sort(out, (a, b) -> b.modifiedIso.compareTo(a.modifiedIso));
        return out;
    }

    public static List<ChatSummary> searchLocalChats(Context context, String query) {
        List<ChatSummary> all = listLocalChats(context, 250);
        String needle = ChatGptI18n.normalizeSearch(query);
        if (needle.isEmpty()) {
            return all;
        }
        List<ChatSummary> matched = new ArrayList<>();
        for (ChatSummary chat : all) {
            if (ChatGptI18n.normalizeSearch(chat.title).contains(needle)) {
                matched.add(chat);
            }
        }
        return matched;
    }

    private static ChatSummary findChatById(Context context, String id) {
        File dbFile = findDatabase(context);
        if (dbFile == null) {
            return null;
        }
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(dbFile.getPath(), null, SQLiteDatabase.OPEN_READONLY);
             Cursor c = db.rawQuery(
                     "SELECT conversation FROM DBConversation WHERE id = ? AND id IN (SELECT conversationId FROM DBMessage)",
                     new String[]{id})) {
            if (c.moveToFirst()) {
                JSONObject conv = new JSONObject(c.getString(0));
                String title = conv.optString("title", "").trim();
                if (title.isEmpty() || "null".equals(title)) {
                    title = "Untitled chat";
                }
                return new ChatSummary(id, title,
                        conv.optString("creation_date", ""),
                        conv.optString("modification_date", ""), "");
            }
        } catch (Throwable t) {
            ChatGptLogger.error("Export", "findChatById failed", t);
        }
        return null;
    }

    private static List<String[]> loadTurns(Context context, String chatId) throws Exception {
        File dbFile = findDatabase(context);
        if (dbFile == null) {
            throw new IllegalStateException("ChatGPT database not found");
        }
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(dbFile.getPath(), null, SQLiteDatabase.OPEN_READONLY)) {
            return loadTurns(db, chatId);
        }
    }

    private static List<String[]> loadTurns(SQLiteDatabase db, String chatId) throws Exception {
        JSONObject conv;
        Map<String, JSONObject> messages = new HashMap<>();
        try (Cursor c = db.rawQuery("SELECT conversation FROM DBConversation WHERE id = ?", new String[]{chatId})) {
            if (!c.moveToFirst()) {
                throw new IllegalStateException("Conversation not found");
            }
            conv = new JSONObject(c.getString(0));
        }
        Map<String, ByteArrayOutputStream> chunks = new HashMap<>();
        try (Cursor c = db.rawQuery(
                "SELECT messageId, chunk FROM DBMessageChunk WHERE conversationId = ? ORDER BY messageId, chunkIndex",
                new String[]{chatId})) {
            while (c.moveToNext()) {
                String msgId = c.getString(0);
                ByteArrayOutputStream out = chunks.get(msgId);
                if (out == null) {
                    out = new ByteArrayOutputStream();
                    chunks.put(msgId, out);
                }
                byte[] bytes = c.getBlob(1);
                if (bytes != null) {
                    out.write(bytes, 0, bytes.length);
                }
            }
        }
        for (Map.Entry<String, ByteArrayOutputStream> e : chunks.entrySet()) {
            try {
                messages.put(e.getKey(),
                        new JSONObject(new String(e.getValue().toByteArray(), StandardCharsets.UTF_8)));
            } catch (Throwable ignored) {
            }
        }
        return extractBranchTurns(conv, messages);
    }

    static List<String[]> extractBranchTurns(JSONObject conv, Map<String, JSONObject> messages) {
        List<JSONObject> branch = new ArrayList<>();
        String node = conv.optString("current_leaf_node_id", null);
        int guard = 0;
        while (node != null && !node.isEmpty() && !"null".equals(node) && guard++ < 100000) {
            JSONObject msg = messages.get(node);
            if (msg == null) {
                break;
            }
            branch.add(msg);
            node = msg.isNull("parent_id") ? null : msg.optString("parent_id", null);
        }
        Collections.reverse(branch);
        List<String[]> turns = new ArrayList<>();
        for (JSONObject m : branch) {
            String role = m.optString("role");
            if (!"User".equals(role) && !"Assistant".equals(role)) {
                continue;
            }
            if (!"all".equals(m.optString("recipient_name", "all"))) {
                continue;
            }
            if (m.optBoolean("is_visually_hidden_in_conversation", false)) {
                continue;
            }
            String text = extractVisibleText(m.optJSONObject("content"));
            if (text == null) {
                continue;
            }
            text = cleanChatGptMarkup(text);
            if (text.isEmpty()) {
                continue;
            }
            String who = "User".equals(role) ? "You" : "ChatGPT";
            String[] last = turns.isEmpty() ? null : turns.get(turns.size() - 1);
            if (last != null && last[0].equals(who) && "ChatGPT".equals(who)) {
                last[1] = last[1] + "\n\n" + text;
            } else {
                turns.add(new String[]{who, text});
            }
        }
        return turns;
    }

    private static String extractVisibleText(JSONObject content) {
        if (content == null) {
            return null;
        }
        String type = content.optString("type");
        if ("markdown".equals(type) || "text".equals(type)) {
            return content.optString("content", null);
        }
        if ("multimodal".equals(type)) {
            JSONArray parts = content.optJSONArray("parts");
            if (parts == null) {
                return null;
            }
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < parts.length(); i++) {
                JSONObject p = parts.optJSONObject(i);
                if (p == null) {
                    continue;
                }
                String t = p.optString("type");
                if ("markdown".equals(t) || "text".equals(t)) {
                    if (out.length() > 0) {
                        out.append("\n\n");
                    }
                    out.append(p.optString("content"));
                } else if (t.contains("image")) {
                    if (out.length() > 0) {
                        out.append("\n\n");
                    }
                    out.append("*(image)*");
                }
            }
            return out.toString();
        }
        return null;
    }

    // ---------------------------------------------------------------- Markup Normalization & 4-Format Renderers

    private static final Pattern CODE_BLOCK =
            Pattern.compile("<CodeBlock\\b([^>]*)>\\n?(.*?)\\n?</CodeBlock>", Pattern.DOTALL);
    private static final Pattern LANG_ATTR = Pattern.compile("language=\"([^\"]*)\"");
    private static final Pattern LINK_TAG = Pattern.compile("<Link\\b([^>]*?)/>");
    private static final Pattern URL_ATTR = Pattern.compile("url=\"([^\"]*)\"");
    private static final Pattern TITLE_ATTR = Pattern.compile("title=\"([^\"]*)\"");
    private static final Pattern ENTITY_TAG = Pattern.compile("<Entity\\b[^>]*?value=\"([^\"]*)\"[^>]*/>");
    private static final Pattern WIDGET_TAG =
            Pattern.compile("<(button|radio-group|select|input|form)\\b[^>]*?(/>|>.*?</\\1>)", Pattern.DOTALL);
    private static final Pattern EMPHASIS_TAG = Pattern.compile("<(title|badge)\\b[^>]*>(.*?)</\\1>", Pattern.DOTALL);
    private static final Pattern DROPPED_TAG = Pattern.compile("<(Cite|MemoryCite|AsyncImage|divider)\\b[^>]*/>");
    private static final Pattern LAYOUT_TAG =
            Pattern.compile("</?(WritingBlock|box|row|col|text|stack|grid|card|span)\\b[^>]*>");
    private static final Pattern CITE_MARKER = Pattern.compile("\uE200[^\uE201]*\uE201");

    static String cleanChatGptMarkup(String text) {
        List<String> code = new ArrayList<>();
        Matcher m = CODE_BLOCK.matcher(text);
        StringBuffer b = new StringBuffer();
        while (m.find()) {
            Matcher lang = LANG_ATTR.matcher(m.group(1));
            String body = m.group(2);
            code.add("```" + (lang.find() ? lang.group(1) : "") + "\n" + dedent(body) + "\n```");
            m.appendReplacement(b, "\u0000CODE" + (code.size() - 1) + "\u0000");
        }
        m.appendTail(b);
        String s = b.toString();
        boolean layout = s.contains("<box") || s.contains("<row");

        s = WIDGET_TAG.matcher(s).replaceAll("");
        m = LINK_TAG.matcher(s);
        b = new StringBuffer();
        while (m.find()) {
            Matcher u = URL_ATTR.matcher(m.group(1));
            Matcher t = TITLE_ATTR.matcher(m.group(1));
            String url = u.find() ? ChatGptRuntime.cleanTrackingUrl(u.group(1)) : "";
            String title = t.find() ? t.group(1) : url;
            m.appendReplacement(b, Matcher.quoteReplacement(url.isEmpty() ? title : "[" + title + "](" + url + ")"));
        }
        m.appendTail(b);
        s = b.toString();
        s = ENTITY_TAG.matcher(s).replaceAll("$1");
        s = EMPHASIS_TAG.matcher(s).replaceAll("**$2**");
        s = DROPPED_TAG.matcher(s).replaceAll("");
        s = LAYOUT_TAG.matcher(s).replaceAll("");
        s = CITE_MARKER.matcher(s).replaceAll("");
        s = s.replace("****", "");

        StringBuilder out = new StringBuilder();
        for (String line : s.split("\n", -1)) {
            if (layout) {
                line = line.replaceAll("^\\s+(?![-*+] |\\d+\\. )", "")
                        .replaceAll("^\\s{4,}([-*+] |\\d+\\. )", "$1");
            }
            out.append(line.replaceAll("\\s+$", "")).append('\n');
        }
        s = out.toString().replaceAll("\n{3,}", "\n\n").trim();
        for (int i = 0; i < code.size(); i++) {
            s = s.replace("\u0000CODE" + i + "\u0000", code.get(i));
        }
        return s;
    }

    private static String dedent(String body) {
        String[] lines = body.split("\n", -1);
        int min = Integer.MAX_VALUE;
        for (String l : lines) {
            if (l.trim().isEmpty()) {
                continue;
            }
            int n = 0;
            while (n < l.length() && l.charAt(n) == ' ') {
                n++;
            }
            min = Math.min(min, n);
        }
        if (min == Integer.MAX_VALUE || min == 0) {
            return body;
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            out.append(lines[i].length() >= min ? lines[i].substring(min) : lines[i].trim());
            if (i < lines.length - 1) {
                out.append('\n');
            }
        }
        return out.toString();
    }

    static String renderFormat(String ext, String title, String date, List<String[]> turns, boolean includeMeta)
            throws Exception {
        switch (ext) {
            case ChatGptSettings.EXPORT_FORMAT_HTML:
                return renderHtml(title, date, turns, includeMeta);
            case ChatGptSettings.EXPORT_FORMAT_JSON:
                return renderJson(title, date, turns);
            case ChatGptSettings.EXPORT_FORMAT_TXT:
                return renderPlainText(title, date, turns, includeMeta);
            default:
                return renderMarkdown(title, date, turns, includeMeta);
        }
    }

    static String renderMarkdown(String title, String date, List<String[]> turns, boolean includeMeta) {
        StringBuilder md = new StringBuilder();
        md.append("# ").append(title).append("\n\n");
        if (includeMeta) {
            md.append("*Exported via KazeXor ChatGPT")
                    .append(date.isEmpty() ? "" : " \u00B7 " + date)
                    .append(" \u00B7 ").append(turns.size()).append(" turns*\n");
        }
        for (String[] turn : turns) {
            md.append("\n---\n\n### ").append(turn[0]).append("\n\n").append(turn[1]).append('\n');
        }
        return md.toString();
    }

    static String renderPlainText(String title, String date, List<String[]> turns, boolean includeMeta) {
        StringBuilder txt = new StringBuilder();
        txt.append(title).append('\n');
        if (includeMeta && !date.isEmpty()) {
            txt.append(date).append('\n');
        }
        txt.append("========================================\n\n");
        for (String[] turn : turns) {
            txt.append('[').append(turn[0]).append("]\n")
                    .append(ChatGptRuntime.markdownToPlain(turn[1]))
                    .append("\n\n----------------------------------------\n\n");
        }
        return txt.toString().trim() + "\n";
    }

    static String renderJson(String title, String date, List<String[]> turns) throws Exception {
        JSONObject root = new JSONObject();
        root.put("title", title);
        root.put("date", date);
        root.put("exporter", "KazeXor ChatGPT Patches");
        JSONArray messages = new JSONArray();
        for (String[] turn : turns) {
            JSONObject obj = new JSONObject();
            obj.put("role", turn[0]);
            obj.put("content", turn[1]);
            messages.put(obj);
        }
        root.put("messages", messages);
        return root.toString(2);
    }

    static String renderHtml(String title, String date, List<String[]> turns, boolean includeMeta) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"utf-8\">")
                .append("<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; style-src 'unsafe-inline';\">")
                .append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
                .append("<title>").append(escapeHtml(title)).append("</title>")
                .append("<style>")
                .append("body{font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;")
                .append("max-width:820px;margin:24px auto;padding:0 16px;background:#0d0d0d;color:#ececec;line-height:1.65;}")
                .append("@media print{body{background:#fff;color:#111;}.msg{background:#f8f8f8!important;border-color:#ddd!important;}}")
                .append("h1{font-size:1.5rem;margin-bottom:4px;}.meta{color:#9ca3af;font-size:.875rem;margin-bottom:24px;}")
                .append(".msg{border:1px solid #262626;border-radius:14px;padding:16px 18px;margin-bottom:16px;background:#161616;}")
                .append(".msg.user{border-left:3px solid #10a37f;background:#111a17;}")
                .append(".role{font-size:.78rem;text-transform:uppercase;letter-spacing:.08em;color:#10a37f;font-weight:700;margin-bottom:8px;}")
                .append("pre{background:#09090b;border:1px solid #27272a;border-radius:10px;padding:12px;overflow-x:auto;font-family:monospace;font-size:.9rem;}")
                .append("p{white-space:pre-wrap;margin:0;}")
                .append("</style></head><body>");
        html.append("<h1>").append(escapeHtml(title)).append("</h1>");
        if (includeMeta) {
            html.append("<div class=\"meta\">Exported via KazeXor ChatGPT")
                    .append(date.isEmpty() ? "" : " &middot; " + escapeHtml(date))
                    .append(" &middot; ").append(turns.size()).append(" turns</div>");
        }
        for (String[] turn : turns) {
            boolean isUser = "You".equals(turn[0]);
            html.append("<section class=\"msg ").append(isUser ? "user" : "assistant").append("\">")
                    .append("<div class=\"role\">").append(escapeHtml(turn[0])).append("</div>")
                    .append(formatHtmlBody(turn[1]))
                    .append("</section>");
        }
        html.append("</body></html>");
        return html.toString();
    }

    private static String formatHtmlBody(String markdown) {
        StringBuilder out = new StringBuilder();
        String[] parts = markdown.split("```", -1);
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (i % 2 == 1) {
                int nl = part.indexOf('\n');
                String code = nl >= 0 ? part.substring(nl + 1) : part;
                out.append("<pre><code>").append(escapeHtml(code)).append("</code></pre>");
            } else if (!part.trim().isEmpty()) {
                out.append("<p>").append(escapeHtml(part.trim())).append("</p>");
            }
        }
        return out.toString();
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    static String normalizeExtension(String format) {
        if (ChatGptSettings.EXPORT_FORMAT_HTML.equals(format)
                || ChatGptSettings.EXPORT_FORMAT_JSON.equals(format)
                || ChatGptSettings.EXPORT_FORMAT_TXT.equals(format)) {
            return format;
        }
        return ChatGptSettings.EXPORT_FORMAT_MD;
    }

    private static String mimeTypeFor(String ext) {
        switch (ext) {
            case ChatGptSettings.EXPORT_FORMAT_HTML: return "text/html";
            case ChatGptSettings.EXPORT_FORMAT_JSON: return "application/json";
            case ChatGptSettings.EXPORT_FORMAT_TXT: return "text/plain";
            default: return "text/markdown";
        }
    }

    static String buildFileName(String title, String ext) {
        String base = title.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        if (base.length() > 72) {
            base = base.substring(0, 72).trim();
        }
        if (base.isEmpty()) {
            base = "ChatGPT chat";
        }
        return base + " " + new SimpleDateFormat("yyyy-MM-dd HHmm", Locale.US).format(new Date()) + "." + ext;
    }

    @SuppressWarnings("deprecation")
    private static Uri saveToDownloads(Context context, String subDir, String name, String mime, String content)
            throws Exception {
        byte[] data = content.getBytes(StandardCharsets.UTF_8);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver resolver = context.getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            values.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + subDir);
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                throw new IllegalStateException("Downloads MediaStore rejected file");
            }
            try {
                try (OutputStream out = resolver.openOutputStream(uri)) {
                    if (out == null) {
                        throw new IllegalStateException("Could not open Downloads output stream");
                    }
                    out.write(data);
                }
                values.clear();
                values.put(MediaStore.MediaColumns.IS_PENDING, 0);
                resolver.update(uri, values, null, null);
                return uri;
            } catch (Exception writeErr) {
                try {
                    resolver.delete(uri, null, null);
                } catch (Throwable ignored) {
                }
                throw writeErr;
            }
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), subDir);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("Cannot create Downloads/" + subDir);
        }
        File file = new File(dir, name);
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(data);
        }
        return Uri.fromFile(file);
    }

    static String formatDay(String iso) {
        if (iso == null || iso.length() < 19) {
            return "";
        }
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date d = in.parse(iso.substring(0, 19));
            return d == null ? "" : new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(d);
        } catch (Throwable ignored) {
            return "";
        }
    }

    // ---------------------------------------------------------------- Local Analytics & Code Block Extractor

    public static final class CodeBlock {
        public final String language;
        public final String code;

        public CodeBlock(String language, String code) {
            this.language = language == null ? "" : language;
            this.code = code == null ? "" : code;
        }
    }

    public static final class LocalChatStats {
        public final int chatCount;
        public final int messageCount;
        public final long wordCount;
        public final long estimatedTokens;
        public final long dbSizeBytes;

        public LocalChatStats(int chatCount, int messageCount, long wordCount, long estimatedTokens, long dbSizeBytes) {
            this.chatCount = chatCount;
            this.messageCount = messageCount;
            this.wordCount = wordCount;
            this.estimatedTokens = estimatedTokens;
            this.dbSizeBytes = dbSizeBytes;
        }
    }

    private static final Pattern FENCED_CODE_BLOCK =
            Pattern.compile("```([a-zA-Z0-9_+#.-]*)\\r?\\n(.*?)```", Pattern.DOTALL);

    /** Extracts all fenced Markdown code blocks ({@code ```lang ... ```}) from text. */
    public static List<CodeBlock> extractFencedCodeBlocks(String markdown) {
        if (markdown == null || markdown.indexOf("```") < 0) {
            return Collections.emptyList();
        }
        List<CodeBlock> out = new ArrayList<>();
        Matcher m = FENCED_CODE_BLOCK.matcher(markdown);
        while (m.find()) {
            String lang = m.group(1) == null ? "" : m.group(1).trim();
            String body = m.group(2) == null ? "" : m.group(2).replaceAll("\\r?\\n$", "");
            if (!body.trim().isEmpty()) {
                out.add(new CodeBlock(lang.isEmpty() ? "text" : lang, body));
            }
        }
        return out;
    }

    /** Loads all fenced code blocks from the given cached conversation ID (or latest open chat if null). */
    public static List<CodeBlock> loadCodeBlocks(Context context, String chatId) {
        try {
            String targetId = chatId != null ? chatId : openChatId(context);
            if (targetId == null) {
                List<ChatSummary> recent = listLocalChats(context, 1);
                if (!recent.isEmpty()) {
                    targetId = recent.get(0).id;
                }
            }
            if (targetId == null) {
                return Collections.emptyList();
            }
            List<String[]> turns = loadTurns(context, targetId);
            List<CodeBlock> blocks = new ArrayList<>();
            for (String[] turn : turns) {
                blocks.addAll(extractFencedCodeBlocks(turn[1]));
            }
            return blocks;
        } catch (Throwable t) {
            ChatGptLogger.warn("CodeExtract", "loadCodeBlocks failed: " + t.getMessage());
            return Collections.emptyList();
        }
    }

    /** Computes offline statistics across ChatGPT's locally cached SQLite conversation database. */
    public static LocalChatStats computeLocalChatStats(Context context) {
        File dbFile = findDatabase(context);
        if (dbFile == null || !dbFile.exists()) {
            return new LocalChatStats(0, 0, 0L, 0L, 0L);
        }
        int chats = 0;
        int messages = 0;
        long words = 0L;
        long chars = 0L;
        long sizeBytes = dbFile.length();
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(dbFile.getPath(), null, SQLiteDatabase.OPEN_READONLY)) {
            try (Cursor c = db.rawQuery(
                    "SELECT COUNT(*) FROM DBConversation WHERE id IN (SELECT conversationId FROM DBMessage)", null)) {
                if (c.moveToFirst()) {
                    chats = c.getInt(0);
                }
            }
            try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM DBMessage", null)) {
                if (c.moveToFirst()) {
                    messages = c.getInt(0);
                }
            }
            List<ChatSummary> sample = listLocalChats(context, 100);
            for (ChatSummary s : sample) {
                try {
                    for (String[] turn : loadTurns(db, s.id)) {
                        String body = turn[1];
                        if (body != null && !body.isEmpty()) {
                            chars += body.length();
                            String trimmed = body.trim();
                            if (!trimmed.isEmpty()) {
                                words += trimmed.split("\\s+").length;
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable t) {
            ChatGptLogger.warn("Stats", "computeLocalChatStats failed: " + t.getMessage());
        }
        long estTokens = Math.max(words, chars / 4L);
        return new LocalChatStats(chats, messages, words, estTokens, sizeBytes);
    }
}
