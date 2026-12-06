package app.zaxor.extension.maps;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Interactive dialogs for Diagnostics Report, JSON Settings Export/Import,
 * and Reset to Defaults inside the Zaxor Maps Customization Hub.
 */
public final class ZaxorDiagnosticsDialog {
    private ZaxorDiagnosticsDialog() {}

    private static boolean invalid(Activity activity) {
        return activity == null || activity.isFinishing() || activity.isDestroyed();
    }

    public static void showDiagnostics(final Activity activity) {
        if (invalid(activity)) return;
        final String report = ZaxorMapsPrefs.buildDiagnosticReport(activity);
        TextView tv = new TextView(activity);
        tv.setText(report);
        tv.setTextIsSelectable(true);
        tv.setPadding(40, 28, 40, 28);
        tv.setTextSize(12.5f);
        ScrollView sv = new ScrollView(activity);
        sv.addView(tv);

        new AlertDialog.Builder(activity)
                .setTitle(MapsI18n.t(activity, "Chẩn đoán Zaxor Maps", "Zaxor Maps Diagnostics"))
                .setView(sv)
                .setPositiveButton(MapsI18n.t(activity, "Sao chép", "Copy"), (d, w) -> {
                    ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Zaxor Maps Diagnostics", report));
                    Toast.makeText(activity, MapsI18n.t(activity, "Đã sao chép báo cáo", "Report copied"), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(MapsI18n.t(activity, "Đóng", "Close"), null)
                .show();
    }

    public static void exportSettings(final Activity activity) {
        if (invalid(activity)) return;
        String json = ZaxorMapsPrefs.exportSettingsJson(activity);
        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Zaxor Maps Settings", json));
        Toast.makeText(activity,
                MapsI18n.t(activity, "Đã sao chép JSON cài đặt vào bộ nhớ tạm (đã loại bỏ khóa API)",
                        "Settings JSON copied to clipboard (API keys excluded)"),
                Toast.LENGTH_LONG).show();
    }

    public static void showImportDialog(final Activity activity, final Runnable onImported) {
        if (invalid(activity)) return;
        final EditText input = new EditText(activity);
        input.setHint("{\"schema\":\"zaxor-maps-settings-v1\",...}");
        input.setMinLines(4);
        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
            CharSequence clip = cm.getPrimaryClip().getItemAt(0).getText();
            if (clip != null && clip.toString().contains("zaxor-maps-settings-v1")) {
                input.setText(clip.toString());
            }
        }
        new AlertDialog.Builder(activity)
                .setTitle(MapsI18n.t(activity, "Khôi phục cài đặt JSON", "Import Settings JSON"))
                .setView(input)
                .setPositiveButton(MapsI18n.t(activity, "Áp dụng", "Apply"), (d, w) -> {
                    int n = ZaxorMapsPrefs.importSettingsJson(activity, input.getText().toString());
                    if (n >= 0) {
                        Toast.makeText(activity,
                                MapsI18n.t(activity, "Đã khôi phục " + n + " mục cài đặt", "Restored " + n + " setting(s)"),
                                Toast.LENGTH_SHORT).show();
                        if (onImported != null) onImported.run();
                    } else {
                        Toast.makeText(activity,
                                MapsI18n.t(activity, "JSON không hợp lệ", "Invalid settings JSON"),
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(MapsI18n.t(activity, "Hủy", "Cancel"), null)
                .show();
    }

    public static void confirmReset(final Activity activity, final Runnable onReset) {
        if (invalid(activity)) return;
        new AlertDialog.Builder(activity)
                .setTitle(MapsI18n.t(activity, "Đặt lại mặc định?", "Reset to defaults?"))
                .setMessage(MapsI18n.t(activity,
                        "Khôi phục toàn bộ công tắc Zaxor & Customization về giá trị mặc định an toàn?",
                        "Restore all Zaxor & Customization switches to safe default values?"))
                .setPositiveButton(MapsI18n.t(activity, "Đặt lại", "Reset"), (d, w) -> {
                    ZaxorMapsPrefs.resetAllDefaults(activity);
                    Toast.makeText(activity, MapsI18n.t(activity, "Đã đặt lại cài đặt mặc định", "Settings reset to defaults"), Toast.LENGTH_SHORT).show();
                    if (onReset != null) onReset.run();
                })
                .setNegativeButton(MapsI18n.t(activity, "Hủy", "Cancel"), null)
                .show();
    }
}
