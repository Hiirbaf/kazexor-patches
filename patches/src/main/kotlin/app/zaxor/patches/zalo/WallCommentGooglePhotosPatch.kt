package app.zaxor.patches.zalo

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.literal
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import org.w3c.dom.Element

private const val QUICK_COMMENT_VIEW =
    "Lcom/zing/zalo/social/features/feed_interaction/quick_comment/QuickCommentView;"
private const val WALL_COMMENT_PHOTO_PICKER =
    "Lapp/zaxor/extension/zalo/social/WallCommentPhotoPicker;"

private object QuickCommentOnActivityResultFingerprint : Fingerprint(
    definingClass = QUICK_COMMENT_VIEW,
    name = "onActivityResult",
    returnType = "V",
    parameters = listOf("I", "I", "Landroid/content/Intent;"),
    filters = listOf(
        literal(1002),
        methodCall(returnType = "Ljava/util/ArrayList;", parameters = listOf("Landroid/content/Intent;")),
    ),
)

@Suppress("unused")
val wallCommentGooglePhotosPatch = patch(
    name = "Wall comment Google Photos picker",
    description = "Adds a Google Photos / system photo picker button next to the default gallery icon " +
        "when commenting on Timeline / Wall posts (Issue #20).",
    default = true,
) {
    compatibleWith(Compatibility(
        name = "Zalo",
        packageName = "com.zing.zalo",
        description = "Fast and reliable messaging, HD voice and video calls, file sharing, and social moments.",
        apkFileType = ApkFileType.APKM,
        appIconColor = 0x0068FF,
        targets = listOf(
            AppTarget(version = "26.12.01", minSdk = 32),
            AppTarget(version = null, minSdk = 26, isExperimental = true),
        ),
    ))

    dependsOn(nativeSignaturePatch)
    extendWith("extensions/zalo.mpe")

    execute {
        registerApplied(PatchId.WALL_COMMENT_GOOGLE_PHOTOS_PICKER)

        val qcvClass = mutableClassDefBy(QUICK_COMMENT_VIEW)
        val layoutBuilder = qcvClass.methods.single { m ->
            !AccessFlags.STATIC.isSet(m.accessFlags) &&
                m.returnType == "V" &&
                m.parameterTypes.map { it.toString() } == listOf("Landroid/widget/LinearLayout;") &&
                m.implementation != null
        }

        // Structurally resolve presenter field + (ArrayList)V callback from QuickCommentView.onActivityResult
        check(QuickCommentOnActivityResultFingerprint.matchAll(1..1).size == 1) {
            "Failed to match QuickCommentView.onActivityResult"
        }
        val onActivityResult = QuickCommentOnActivityResultFingerprint.method
        val arInsns = onActivityResult.implementation!!.instructions.toList()
        val lbbCallIdx = arInsns.indexOfFirst { ins ->
            ins.opcode == Opcode.INVOKE_STATIC &&
                ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.let { ref ->
                    ref.returnType == "Ljava/util/ArrayList;" &&
                        ref.parameterTypes.map { it.toString() } == listOf("Landroid/content/Intent;")
                } == true
        }
        check(lbbCallIdx >= 1) { "Failed to locate gallery result extractor in QuickCommentView.onActivityResult" }

        // On Zalo 26.12.01+, iget-object QuickCommentView.presenter immediately follows lbbCallIdx (or precedes it)
        val presenterField = ((lbbCallIdx + 1 until minOf(arInsns.size, lbbCallIdx + 10)) + (0 until lbbCallIdx).reversed())
            .firstNotNullOfOrNull { idx ->
                val ins = arInsns[idx]
                if (ins.opcode != Opcode.IGET_OBJECT) return@firstNotNullOfOrNull null
                val ref = (ins as? ReferenceInstruction)?.reference as? FieldReference ?: return@firstNotNullOfOrNull null
                if (ref.definingClass == QUICK_COMMENT_VIEW) ref else null
            }
        val presenterCallback = (lbbCallIdx + 1 until arInsns.size).firstNotNullOfOrNull { idx ->
            val ins = arInsns[idx]
            if (ins.opcode != Opcode.INVOKE_VIRTUAL && ins.opcode != Opcode.INVOKE_INTERFACE) return@firstNotNullOfOrNull null
            val ref = (ins as? ReferenceInstruction)?.reference as? MethodReference ?: return@firstNotNullOfOrNull null
            if (presenterField != null &&
                ref.definingClass == presenterField.type &&
                ref.returnType == "V" &&
                (ref.parameterTypes.map { it.toString() } == listOf("Ljava/util/ArrayList;") ||
                    ref.parameterTypes.map { it.toString() } == listOf("Ljava/util/List;"))
            ) ref else null
        }
        check(presenterField != null && presenterCallback != null) {
            "Failed to resolve QuickCommentView presenter callback"
        }

        bakeStringStub(WALL_COMMENT_PHOTO_PICKER, "bakedPresenterFieldName", presenterField.name)
        bakeStringStub(WALL_COMMENT_PHOTO_PICKER, "bakedPresenterOnMediaMethodName", presenterCallback.name)

        // Capture (p0, p1) at index 0 before D8/R8 reuses parameter registers (v14/v15) for unrelated locals,
        // and replace every RETURN_VOID branch-label-safely with zero-arg attachPending() + return-void (fixes Issue #22).
        val r6Insns = layoutBuilder.implementation!!.instructions.toList()
        val returnIndices = r6Insns.indices.filter { r6Insns[it].opcode == Opcode.RETURN_VOID }.reversed()
        check(returnIndices.isNotEmpty()) { "QuickCommentView(LinearLayout) has no RETURN_VOID" }
        for (retIdx in returnIndices) {
            layoutBuilder.replaceInstruction(
                retIdx,
                "invoke-static {}, $WALL_COMMENT_PHOTO_PICKER->attachPending()V",
            )
            layoutBuilder.addInstruction(retIdx + 1, "return-void")
        }
        layoutBuilder.addInstructions(
            0,
            "invoke-static/range {p0 .. p1}, $WALL_COMMENT_PHOTO_PICKER->rememberCommentRoot(Ljava/lang/Object;Landroid/widget/LinearLayout;)V",
        )

        // Declare Google Photos packages in <queries> for Android 11+ (API 30+) package visibility
        document("AndroidManifest.xml").use { doc ->
            val queries = doc.getElementsByTagName("queries").item(0) as? Element
                ?: (doc.documentElement.appendChild(doc.createElement("queries")) as Element)
            val existing = queries.getElementsByTagName("package")
            val declared = (0 until existing.length)
                .map { (existing.item(it) as Element).getAttribute("android:name") }
                .toSet()
            for (pkg in listOf("com.google.android.apps.photos", "app.morphe.android.apps.photos")) {
                if (pkg !in declared) {
                    val pkgEl = doc.createElement("package")
                    pkgEl.setAttribute("android:name", pkg)
                    queries.appendChild(pkgEl)
                }
            }
        }

        attachZaxorSettings("attachWallCommentGooglePhotos")
        registerHooks(PatchId.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, layoutBuilder)
    }
}
