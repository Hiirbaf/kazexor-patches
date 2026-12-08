// extensions/facebook/src/main/java/app/zaxor/extension/facebook/FacebookShareToChatsActivity.java
// Java / Android API 26+ / Share target forwarding Android shared links & media into Facebook's built-in Chats

package app.zaxor.extension.facebook;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

@SuppressWarnings("unused")
public final class FacebookShareToChatsActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            Intent in = getIntent();
            if (in != null) {
                String text = in.getStringExtra(Intent.EXTRA_TEXT);
                if (text != null && !text.trim().isEmpty()) {
                    String clean = FacebookHooks.sanitizeSharedUrl(text.trim());
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("fb_chat_share", clean));
                    }
                }
                Intent chats = new Intent(Intent.ACTION_VIEW, Uri.parse("fb://messaging"));
                chats.setPackage(getPackageName());
                chats.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if (in.getParcelableExtra(Intent.EXTRA_STREAM) != null) {
                    chats.putExtra(Intent.EXTRA_STREAM, (android.os.Parcelable) in.getParcelableExtra(Intent.EXTRA_STREAM));
                }
                startActivity(chats);
                Toast.makeText(this,
                        FacebookI18n.t("Đang mở Chat Facebook...", "Opening Facebook Chats..."),
                        Toast.LENGTH_SHORT).show();
                FacebookLogger.recordHit("share_to_fb_chats");
            }
        } catch (Throwable ignored) {}
        finish();
    }
}
