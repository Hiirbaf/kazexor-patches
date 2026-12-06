# ChatGPT Patches Roadmap & Future Verification Items

## Pending Hardware / Environment Verification
1. **Genuine Non-Root Physical Device / Non-Root Android Emulator Pass:**
   - Re-run the signed Artifact A & Artifact B bundles on a genuinely non-rooted Android 12–15 device (or Android Studio non-root AVD) to close the final hardware verification gap documented in `NON_ROOT_COMPATIBILITY.md`.
2. **Authenticated-Session Interactive QA:**
   - Test signed-in UI flows on a dedicated test account: in-chat ⋮ **Export chat** menu item across all 4 formats, live Voice Mode media speaker routing with/without Bluetooth headset, signed-in ad/upgrade/follow-up/starter-prompt/sidebar/disclaimer suppression, and Developer Settings -> Experiment Overrides navigation.
3. **Biometric / PIN Active Lock Screen QA:**
   - Test on a device with system PIN/Fingerprint enrolled (`km.isDeviceSecure() == true`) to exercise live `ConfirmDeviceCredential` unlock, Back/Cancel fail-closed backgrounding, rotation persistence, and relock timeout expiry.
4. **Live `Clone package` & `GmsCore support` Device Install Pass:**
   - Install cloned `com.openai.chatgpt.zaxor` side-by-side with stock Play Store `com.openai.chatgpt` and verify MicroG-RE FCM registration on a MicroG-enabled device.

## Future Feature Ideas
- Per-conversation local tag/bookmarking inside Local Chat Search.
- Optional Markdown LaTeX math rendering preview inside exported `.html` archives (offline bundled stylesheet, zero external CDN calls).
- Automated R8 symbol drift detector CI job against future `com.openai.chatgpt` APK releases.
