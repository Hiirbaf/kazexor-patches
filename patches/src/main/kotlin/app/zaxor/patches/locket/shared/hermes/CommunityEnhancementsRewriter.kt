// patches/src/main/kotlin/app/zaxor/patches/locket/shared/hermes/CommunityEnhancementsRewriter.kt
// Kotlin / Morphe Patcher (JVM 11, Android API 26) / Username visibility & extra caption presets in HBC v96

package app.zaxor.patches.locket.shared.hermes

import java.nio.charset.StandardCharsets

/**
 * Structured HBC v96 rewriters for community enhancements integrated into the single-pass
 * [HermesPatcher] session:
 *
 * 1. [applyShowUsernamesInFriendLists]: makes `AddFriendFromContact` always render the `@username`
 *    row in search results and friend suggestions (not only when mutual friends == 0).
 * 2. [applyInjectExtraCaptionPresets]: minifies the bundled `overlay_items` JSON string in-place,
 *    appends 8 decorative emoji/gradient caption cards, and rewrites `overlayItems()` to return it.
 */
internal object CommunityEnhancementsRewriter {

    private val USERNAME_GUARD = hexToBytes("11111403081711920711131714169209170b19180b1719922d17")
    private val OVERLAY_ITEMS_GETTER =
        hexToBytes("2900002e000002360100015c7600510201003701020288947300adcc53000102005c00")

    private data class CaptionPreset(
        val id: String,
        val emoji: String,
        val text: String,
        val from: String,
        val to: String,
        val textColor: String,
    ) {
        fun json(): String =
            """{"overlay_id":"caption:$id","source":"remote","caption":{"background":{"colors":["$from","$to"]},"icon":{"data":"$emoji","type":"emoji"},"max_lines":1,"text":"$text","text_color":"$textColor","type":"static_content"}}"""
    }

    private val EXTRA_PRESETS = listOf(
        CaptionPreset("fit_check", "\uD83D\uDC55", "Fit check", "#0F2027", "#2C5364", "#FFFFFFE6"),
        CaptionPreset("coffee_run", "\u2615", "Coffee run", "#3E2723", "#6D4C41", "#FFF8E1E6"),
        CaptionPreset("on_my_way", "\uD83C\uDFC3", "On my way", "#16222A", "#3A6073", "#E3F2FDE6"),
        CaptionPreset("weekend", "\uD83C\uDF34", "Weekend", "#134E5E", "#71B280", "#FFFFFFE6"),
        CaptionPreset("good_vibes", "\u2728", "Good vibes", "#42275A", "#734B6D", "#FCE4ECE6"),
        CaptionPreset("photo_dump", "\uD83D\uDCF8", "Photo dump", "#232526", "#414345", "#F5F5F5E6"),
        CaptionPreset("sunset", "\uD83C\uDF05", "Sunset", "#FF512F", "#F09819", "#FFFFFFE6"),
        CaptionPreset("late_night", "\uD83C\uDF19", "Late night", "#0B0F1A", "#243B55", "#DDE6F0E6"),
    )

    fun applyShowUsernamesInFriendLists(
        doc: HbcDocument,
        mutation: HermesMutation.ShowUsernamesInFriendLists,
    ): AppliedSite {
        val offset = findUniqueBytePattern(doc, USERNAME_GUARD, "AddFriendFromContact username guard")
        require(
            doc.byteAt(offset + 7) == 0x92.toByte() &&
                doc.byteAt(offset + 8) == 0x07.toByte() &&
                doc.byteAt(offset + 9) == 0x11.toByte(),
        ) {
            "Unexpected AddFriendFromContact username guard opcodes at offset $offset."
        }
        // Replace 3-byte JmpFalse (+7) with 2-byte Jmp (+10 -> username build block) + 1-byte Unreachable.
        doc.setByte(offset + 7, HbcOpcodes.OP_JMP)
        doc.setByte(offset + 8, 0x0A.toByte())
        doc.setByte(offset + 9, 0x00.toByte())
        return AppliedSite(
            label = mutation.label,
            functionIndex = -1,
            patchOffset = offset + 7,
            byteCount = 3,
            register = 0,
        )
    }

    fun applyInjectExtraCaptionPresets(
        doc: HbcDocument,
        mutation: HermesMutation.InjectExtraCaptionPresets,
    ): AppliedSite {
        val (overlayStrId, original) = doc.findUniqueStringContaining(
            needle = "\"overlay_id\": \"caption:standard\"",
            label = "bundled overlay_items JSON",
        )
        val minified = minifyJson(original)
        require(minified.endsWith("]")) {
            "Unexpected overlay_items JSON shape (missing closing ']')."
        }
        val section = EXTRA_PRESETS.joinToString(
            prefix = """{"section":"\u2728 Ideas","items":[""",
            separator = ",",
            postfix = "]}",
        ) { it.json() }
        val updated = minified.dropLast(1) + "," + section + "]"
        doc.overwriteStringInPlace(overlayStrId, updated, "bundled overlay_items JSON")

        val getterOffset = findUniqueBytePattern(doc, OVERLAY_ITEMS_GETTER, "overlayItems() getter")
        val asm = HbcAssembler(doc).apply {
            loadConstString(0, overlayStrId)
            ret(0)
        }
        val replacement = asm.finish()
        require(replacement.size <= OVERLAY_ITEMS_GETTER.size) {
            "Replacement overlayItems() (${replacement.size}B) exceeds original (${OVERLAY_ITEMS_GETTER.size}B)."
        }
        doc.writeBytes(getterOffset, replacement)
        for (i in replacement.size until OVERLAY_ITEMS_GETTER.size) {
            doc.setByte(getterOffset + i, 0x00.toByte())
        }
        return AppliedSite(
            label = mutation.label,
            functionIndex = -1,
            patchOffset = getterOffset,
            byteCount = replacement.size,
            register = 0,
        )
    }

    private fun findUniqueBytePattern(doc: HbcDocument, pattern: ByteArray, label: String): Int {
        val limit = doc.origContentEnd - pattern.size
        var found = -1
        var i = HbcDocument.HEADER_SIZE
        val first = pattern[0]
        while (i <= limit) {
            if (doc.byteAt(i) == first) {
                var match = true
                for (j in 1 until pattern.size) {
                    if (doc.byteAt(i + j) != pattern[j]) {
                        match = false
                        break
                    }
                }
                if (match) {
                    require(found < 0) { "Ambiguous match for $label (multiple sites found)." }
                    found = i
                }
            }
            i++
        }
        require(found >= 0) { "Could not locate $label in Hermes bundle." }
        return found
    }

    internal fun minifyJson(value: String): String {
        val output = StringBuilder(value.length)
        var inString = false
        var escaped = false
        for (ch in value) {
            if (inString) {
                output.append(ch)
                when {
                    escaped -> escaped = false
                    ch == '\\' -> escaped = true
                    ch == '"' -> inString = false
                }
            } else {
                when (ch) {
                    '"' -> {
                        inString = true
                        output.append(ch)
                    }
                    ' ', '\n', '\r', '\t' -> Unit
                    else -> output.append(ch)
                }
            }
        }
        return output.toString()
    }

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0)
        return ByteArray(hex.length / 2) { idx ->
            hex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
    }
}
