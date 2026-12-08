// extensions/facebook/src/main/java/app/zaxor/extension/facebook/FacebookOpenInAppActivity.java
// Java / Android API 26+ / Share target routing shared facebook.com / fb.watch URLs into Facebook's IntentUriHandler

package app.zaxor.extension.facebook;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import java.util.Locale;

@SuppressWarnings("unused")
public final class FacebookOpenInAppActivity extends Activity {

    private static final String INTENT_URI_HANDLER = "com.facebook.katana.IntentUriHandler";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            String shared = extractFacebookUrl(getIntent());
            if (shared == null) {
                Toast.makeText(this,
                        FacebookI18n.t("Không tìm thấy liên kết Facebook hợp lệ", "No valid Facebook link found"),
                        Toast.LENGTH_SHORT).show();
            } else {
                String clean = FacebookHooks.sanitizeSharedUrl(shared);
                Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(clean));
                view.setClassName(getPackageName(), INTENT_URI_HANDLER);
                view.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(view);
                FacebookLogger.recordHit("open_in_facebook_share");
            }
        } catch (Throwable ignored) {}
        finish();
    }

    static String extractFacebookUrl(Intent intent) {
        if (intent == null) return null;
        String text = intent.getStringExtra(Intent.EXTRA_TEXT);
        if (text == null || text.trim().isEmpty()) {
            Uri data = intent.getData();
            text = data != null ? data.toString() : null;
        }
        if (text == null) return null;
        int idx = 0;
        while ((idx = text.indexOf("http", idx)) >= 0) {
            int end = idx;
            while (end < text.length() && !Character.isWhitespace(text.charAt(end))) end++;
            String cand = text.substring(idx, end);
            try {
                Uri u = Uri.parse(cand);
                String host = u.getHost();
                if (host != null) {
                    String hl = host.toLowerCase(Locale.ROOT);
                    if (hl.equals("facebook.com") || hl.endsWith(".facebook.com")
                            || hl.equals("fb.watch") || hl.equals("fb.com") || hl.endsWith(".fb.com")) {
                        return cand;
                    }
                }
            } catch (Throwable ignored) {}
            idx = end;
        }
        return null;
    }
}
