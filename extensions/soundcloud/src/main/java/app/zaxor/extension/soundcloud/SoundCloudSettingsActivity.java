// extensions/soundcloud/src/main/java/app/zaxor/extension/soundcloud/SoundCloudSettingsActivity.java
// Java / Android API 26+ / Standalone deep-link host Activity (zaxor-soundcloud://settings)

package app.zaxor.extension.soundcloud;

import android.app.Activity;
import android.os.Bundle;

public final class SoundCloudSettingsActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SoundCloudSettings.init(this);
        SoundCloudSettingsDialog dialog = new SoundCloudSettingsDialog(this);
        dialog.setOnDismissListener(d -> finish());
        dialog.show();
    }
}
