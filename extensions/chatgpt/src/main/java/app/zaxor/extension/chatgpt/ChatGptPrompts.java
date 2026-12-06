// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptPrompts.java
// Java / Android API 26+ / Built-in VI/EN Pro Prompt Library & persistent custom prompt templates

package app.zaxor.extension.chatgpt;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Provides curated built-in VI/EN prompt templates plus persistent user-defined custom prompts
 * accessible inside Zaxor ChatGPT Settings for 1-tap copy into the conversation composer.
 */
public final class ChatGptPrompts {

    public static final class PromptTemplate {
        public final String id;
        public final String categoryEn;
        public final String categoryVi;
        public final String titleEn;
        public final String titleVi;
        public final String bodyEn;
        public final String bodyVi;
        public final boolean custom;

        public PromptTemplate(
                String id,
                String categoryEn,
                String categoryVi,
                String titleEn,
                String titleVi,
                String bodyEn,
                String bodyVi,
                boolean custom
        ) {
            this.id = id;
            this.categoryEn = categoryEn;
            this.categoryVi = categoryVi;
            this.titleEn = titleEn;
            this.titleVi = titleVi;
            this.bodyEn = bodyEn;
            this.bodyVi = bodyVi;
            this.custom = custom;
        }

        public String category() {
            return custom ? ChatGptI18n.t("Custom", "Cá nhân") : ChatGptI18n.t(categoryEn, categoryVi);
        }

        public String title() {
            return custom ? titleEn : ChatGptI18n.t(titleEn, titleVi);
        }

        public String body() {
            return custom ? bodyEn : ChatGptI18n.t(bodyEn, bodyVi);
        }
    }

    private static final List<PromptTemplate> BUILT_IN;

    static {
        List<PromptTemplate> list = new ArrayList<>();
        list.add(new PromptTemplate(
                "translate_native",
                "Writing", "Viết lách",
                "Native Translation (VI ↔ EN)", "Dịch thuật chuẩn bản xứ (Việt ↔ Anh)",
                "Translate the following text into natural, idiomatic English (or Vietnamese if already English). Preserve tone, technical terms, and formatting. Do not add commentary:\n\n",
                "Dịch đoạn văn sau sang Tiếng Việt (hoặc Tiếng Anh nếu bản gốc là Tiếng Việt) thật tự nhiên như người bản xứ. Giữ nguyên sắc thái, thuật ngữ chuyên ngành và bố cục. Chỉ trả về bản dịch:\n\n",
                false
        ));
        list.add(new PromptTemplate(
                "exec_summary",
                "Productivity", "Năng suất",
                "Executive Summary + Action Items", "Tóm tắt cốt lõi + Đầu việc",
                "Summarize the content below into:\n1. One-sentence TL;DR\n2. 3-5 key bullet takeaways\n3. Concrete action items or risks (if any)\nBe concise and factual:\n\n",
                "Tóm tắt nội dung dưới đây theo cấu trúc:\n1. TL;DR trong 1 câu\n2. 3–5 ý chính quan trọng nhất\n3. Các đầu việc cần làm hoặc rủi ro cần lưu ý\nNgắn gọn, đi thẳng trọng tâm:\n\n",
                false
        ));
        list.add(new PromptTemplate(
                "code_review",
                "Engineering", "Lập trình",
                "Senior Code Review & Optimization", "Review & Tối ưu Code chuẩn Senior",
                "Review the code below as a Principal Engineer. Identify bugs, edge cases, concurrency/security issues, and performance bottlenecks. Provide minimal, drop-in fixed code with brief explanations:\n\n```\n\n```",
                "Review đoạn code sau ở góc độ Principal Engineer. Chỉ ra bug, edge case, lỗ hổng bảo mật/đồng thời và điểm nghẽn hiệu năng. Đưa ra bản sửa gọn, chạy được ngay kèm giải thích ngắn:\n\n```\n\n```",
                false
        ));
        list.add(new PromptTemplate(
                "debug_rca",
                "Engineering", "Lập trình",
                "Root-Cause Bug Diagnosis", "Phân tích nguyên nhân gốc rễ lỗi (RCA)",
                "Analyze this error/stack trace. State: (1) Exact root cause, (2) Minimal fix, (3) How to verify the fix and prevent regressions:\n\n",
                "Phân tích lỗi / stack trace dưới đây. Trả lời rõ 3 phần: (1) Nguyên nhân gốc rễ, (2) Cách vá tối giản an toàn nhất, (3) Cách test xác minh & chống tái diễn:\n\n",
                false
        ));
        list.add(new PromptTemplate(
                "polish_tone",
                "Writing", "Viết lách",
                "Polish Grammar & Tone", "Chuốt câu chữ & Ngữ pháp",
                "Rewrite the message below to be clearer, tighter, and more natural while keeping my exact intent. Give 2 versions: (1) Concise & Direct, (2) Polite & Professional:\n\n",
                "Viết lại đoạn tin nhắn sau cho gãy gọn, tự nhiên và thuyết phục hơn nhưng giữ nguyên ý định gốc. Đưa ra 2 phiên bản: (1) Ngắn gọn trực diện, (2) Lịch sự chuyên nghiệp:\n\n",
                false
        ));
        list.add(new PromptTemplate(
                "eli5",
                "Learning", "Học tập",
                "Explain Simply (First Principles)", "Giải thích dễ hiểu từ bản chất",
                "Explain the concept below from first principles using a concrete real-world analogy, then walk through how it actually works under the hood in 5 bullet points:\n\n",
                "Giải thích khái niệm sau từ bản chất (first principles) bằng ví dụ đời thường dễ hình dung, sau đó tóm gọn cơ chế hoạt động thật bên dưới trong 5 gạch đầu dòng:\n\n",
                false
        ));
        list.add(new PromptTemplate(
                "strict_json",
                "Engineering", "Lập trình",
                "Extract Structured JSON", "Trích xuất dữ liệu JSON chuẩn",
                "Extract all structured facts from the text below and return ONLY valid minified JSON with clear snake_case keys (no markdown fences, no commentary):\n\n",
                "Trích xuất toàn bộ thông tin cấu trúc từ văn bản dưới đây và CHỈ trả về JSON hợp lệ (khóa snake_case rõ ràng, không giải thích thêm):\n\n",
                false
        ));
        list.add(new PromptTemplate(
                "brainstorm",
                "Strategy", "Chiến lược",
                "10 High-Leverage Ideas", "Brainstorm 10 góc nhìn đột phá",
                "Brainstorm 10 concrete, non-obvious ideas for the goal below. Rank the top 3 by impact vs. effort and note the biggest assumption to validate first:\n\n",
                "Đề xuất 10 ý tưởng thực tế, không sáo rỗng cho mục tiêu dưới đây. Xếp hạng top 3 theo tỷ lệ tác động/công sức và chỉ rõ giả định rủi ro nhất cần kiểm chứng trước:\n\n",
                false
        ));
        list.add(new PromptTemplate(
                "decision_matrix",
                "Strategy", "Chiến lược",
                "Compare Options & Trade-offs", "So sánh phương án & Trade-off",
                "Compare the options below in a crisp markdown table across Cost, Speed, Risk, and Maintainability, then give a clear recommendation with conditions:\n\n",
                "So sánh các phương án dưới đây bằng bảng rõ ràng theo Chi phí, Tốc độ, Rủi ro và Khả năng bảo trì, rồi chốt khuyến nghị cụ thể theo từng bối cảnh:\n\n",
                false
        ));
        list.add(new PromptTemplate(
                "study_quiz",
                "Learning", "Học tập",
                "Active Recall Quiz", "Tạo bộ câu hỏi ôn tập chủ động",
                "Create 5 sharp active-recall questions (from fundamentals to tricky edge cases) based on the topic below. Wait for my answers before grading and explaining:\n\n",
                "Tạo 5 câu hỏi kiểm tra hiểu sâu (từ cơ bản đến tình huống dễ bẫy) dựa trên nội dung sau. Chờ tôi trả lời xong rồi mới chấm điểm và giải thích chi tiết:\n\n",
                false
        ));
        BUILT_IN = Collections.unmodifiableList(list);
    }

    private ChatGptPrompts() {
    }

    public static List<PromptTemplate> getBuiltIn() {
        return BUILT_IN;
    }

    public static List<PromptTemplate> getCustom() {
        return parseCustom(ChatGptSettings.getCustomPromptsJson());
    }

    public static List<PromptTemplate> getAll() {
        List<PromptTemplate> custom = getCustom();
        List<PromptTemplate> all = new ArrayList<>(custom.size() + BUILT_IN.size());
        all.addAll(custom);
        all.addAll(BUILT_IN);
        return all;
    }

    public static boolean addCustom(String title, String body) {
        String cleanTitle = title == null ? "" : title.trim();
        String cleanBody = body == null ? "" : body.trim();
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) {
            return false;
        }
        List<PromptTemplate> existing = new ArrayList<>(getCustom());
        String id = "custom_" + System.currentTimeMillis() + "_" + existing.size();
        existing.add(0, new PromptTemplate(id, "Custom", "Cá nhân", cleanTitle, cleanTitle, cleanBody, cleanBody, true));
        ChatGptSettings.setCustomPromptsJson(serializeCustom(existing));
        return true;
    }

    public static boolean removeCustom(String id) {
        if (id == null || id.isEmpty()) {
            return false;
        }
        List<PromptTemplate> existing = new ArrayList<>(getCustom());
        boolean removed = existing.removeIf(item -> id.equals(item.id));
        if (removed) {
            ChatGptSettings.setCustomPromptsJson(serializeCustom(existing));
        }
        return removed;
    }

    static List<PromptTemplate> parseCustom(String json) {
        if (json == null || json.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            JSONArray arr = new JSONArray(json);
            List<PromptTemplate> out = new ArrayList<>(arr.length());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) {
                    continue;
                }
                String id = obj.optString("id", "custom_" + i);
                String title = obj.optString("title", "").trim();
                String body = obj.optString("body", "").trim();
                if (!title.isEmpty() && !body.isEmpty()) {
                    out.add(new PromptTemplate(id, "Custom", "Cá nhân", title, title, body, body, true));
                }
            }
            return out;
        } catch (Throwable t) {
            ChatGptLogger.error("Prompts", "Parse custom prompts failed", t);
            return Collections.emptyList();
        }
    }

    static String serializeCustom(List<PromptTemplate> prompts) {
        try {
            JSONArray arr = new JSONArray();
            for (PromptTemplate p : prompts) {
                JSONObject obj = new JSONObject();
                obj.put("id", p.id);
                obj.put("title", p.titleEn);
                obj.put("body", p.bodyEn);
                arr.put(obj);
            }
            return arr.toString();
        } catch (Throwable t) {
            return "[]";
        }
    }
}
