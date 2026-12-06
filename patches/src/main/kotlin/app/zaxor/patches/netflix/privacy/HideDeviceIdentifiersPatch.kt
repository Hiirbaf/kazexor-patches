// patches/src/main/kotlin/app/zaxor/patches/netflix/privacy/HideDeviceIdentifiersPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Spoof Android ID, WiFi & hide VPN

package app.zaxor.patches.netflix.privacy

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.netflix.settings.netflixSettingsMenuPatch
import app.zaxor.patches.netflix.shared.NetflixConstants.CATEGORY_PRIVACY
import app.zaxor.patches.netflix.shared.NetflixConstants.COMPATIBILITY_NETFLIX
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_FILE
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_PREFIX
import app.zaxor.patches.netflix.shared.NetflixConstants.RUNTIME_CLASS
import app.zaxor.patches.netflix.shared.NetflixFeatureId
import app.zaxor.patches.netflix.shared.applyNetflixDefault
import app.zaxor.patches.netflix.shared.markNetflixFeatureApplied
import app.zaxor.patches.netflix.shared.stringConstants
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

@Suppress("unused")
val hideDeviceIdentifiersPatch = bytecodePatch(
    name = "Hide device identifiers & VPN",
    description = "Spoofs Settings.Secure android_id, hides VPN transport from NetworkCapabilities checks, and optionally reports Wi-Fi transport. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_PRIVACY)
    compatibleWith(COMPATIBILITY_NETFLIX)
    dependsOn(netflixSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    val spoofAndroidId by booleanOption(
        key = "spoofAndroidId",
        default = true,
        title = "Spoof Android ID",
        description = "Return a zeroed android_id to Netflix SDKs.",
        required = true,
    )
    val hideVpn by booleanOption(
        key = "hideVpn",
        default = true,
        title = "Hide VPN status",
        description = "Hide TRANSPORT_VPN in NetworkCapabilities.hasTransport(4).",
        required = true,
    )
    val spoofWifi by booleanOption(
        key = "spoofWifi",
        default = false,
        title = "Spoof Wi-Fi connection",
        description = "Report TRANSPORT_WIFI in NetworkCapabilities.hasTransport(1).",
        required = true,
    )

    execute {
        markNetflixFeatureApplied(NetflixFeatureId.HIDE_DEVICE_IDS)
        applyNetflixDefault("nf_spoof_android_id", (spoofAndroidId == true).toString())
        applyNetflixDefault("nf_hide_vpn", (hideVpn == true).toString())
        applyNetflixDefault("nf_spoof_wifi", (spoofWifi == true).toString())

        var labelCounter = 0
        classDefForEach { classDef ->
            if (classDef.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach

            val candidateMethods = classDef.methods.filter { m ->
                val impl = m.implementation ?: return@filter false
                val hasAndroidId = "android_id" in m.stringConstants() &&
                    impl.instructions.any { ins ->
                        ins.opcode == Opcode.INVOKE_STATIC &&
                            ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.let { ref ->
                                ref.definingClass == "Landroid/provider/Settings\$Secure;" && ref.name == "getString"
                            } == true
                    }
                val hasTransportCheck = impl.instructions.any { ins ->
                    (ins.opcode == Opcode.INVOKE_VIRTUAL || ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
                        ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.let { ref ->
                            ref.definingClass == "Landroid/net/NetworkCapabilities;" && ref.name == "hasTransport"
                        } == true
                }
                hasAndroidId || hasTransportCheck
            }
            if (candidateMethods.isEmpty()) return@classDefForEach

            val mutableCls = mutableClassDefBy(classDef)
            for (orig in candidateMethods) {
                val method = mutableCls.methods.first {
                    it.name == orig.name && it.parameterTypes == orig.parameterTypes && it.returnType == orig.returnType
                }
                val insns = method.implementation!!.instructions.toList()
                val hasAndroidIdLiteral = "android_id" in method.stringConstants()

                for (i in insns.indices.reversed()) {
                    val ins = insns[i]
                    val ref = (ins as? ReferenceInstruction)?.reference as? MethodReference ?: continue

                    if (hasAndroidIdLiteral &&
                        ins.opcode == Opcode.INVOKE_STATIC &&
                        ref.definingClass == "Landroid/provider/Settings\$Secure;" &&
                        ref.name == "getString" &&
                        i + 1 < insns.size &&
                        insns[i + 1].opcode == Opcode.MOVE_RESULT_OBJECT
                    ) {
                        val reg = (insns[i + 1] as OneRegisterInstruction).registerA
                        method.addInstructions(
                            i + 2,
                            """
                                invoke-static/range {v$reg .. v$reg}, $RUNTIME_CLASS->filterAndroidId(Ljava/lang/String;)Ljava/lang/String;
                                move-result-object v$reg
                            """.trimIndent(),
                        )
                    } else if (ins.opcode == Opcode.INVOKE_VIRTUAL &&
                        ref.definingClass == "Landroid/net/NetworkCapabilities;" &&
                        ref.name == "hasTransport" &&
                        i + 1 < insns.size &&
                        insns[i + 1].opcode == Opcode.MOVE_RESULT
                    ) {
                        val argReg = (ins as FiveRegisterInstruction).registerD
                        val resultReg = (insns[i + 1] as OneRegisterInstruction).registerA
                        if (resultReg >= 16) continue

                        // Inspect preceding 4 instructions for a constant literal loaded into argReg.
                        var literal: Int? = null
                        for (j in (i - 1) downTo maxOf(0, i - 4)) {
                            val prev = insns[j]
                            if (prev is NarrowLiteralInstruction && prev is OneRegisterInstruction && prev.registerA == argReg) {
                                literal = prev.narrowLiteral
                                break
                            }
                        }

                        if (literal == 4) { // TRANSPORT_VPN
                            val lbl = "zaxor_vpn_keep_${labelCounter++}"
                            method.addInstructions(
                                i + 2,
                                """
                                    if-eqz v$resultReg, :$lbl
                                    invoke-static {}, $RUNTIME_CLASS->shouldHideVpn()Z
                                    move-result v$resultReg
                                    xor-int/lit8 v$resultReg, v$resultReg, 0x1
                                    :$lbl
                                    nop
                                """.trimIndent(),
                            )
                        } else if (literal == 1) { // TRANSPORT_WIFI
                            val lbl = "zaxor_wifi_keep_${labelCounter++}"
                            method.addInstructions(
                                i + 2,
                                """
                                    if-nez v$resultReg, :$lbl
                                    invoke-static {}, $RUNTIME_CLASS->shouldSpoofWifi()Z
                                    move-result v$resultReg
                                    :$lbl
                                    nop
                                """.trimIndent(),
                            )
                        }
                    }
                }
            }
        }
    }
}
