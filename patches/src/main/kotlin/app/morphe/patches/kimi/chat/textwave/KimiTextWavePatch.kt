package app.morphe.patches.kimi.chat.textwave

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.InstructionLocation.MatchFirst
import app.morphe.patcher.StringComparisonType
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.opcode
import app.morphe.patcher.patch.Patch
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patcher.string
import app.morphe.patcher.util.addInstructionsAtControlFlowLabel
import app.morphe.patches.kimi.misc.settings.kimiPatchesSettingsPatch
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.addAppliedPatchMetadata
import app.morphe.patches.shared.misc.extension.kimiTextWaveExtensionPatch
import app.morphe.patches.shared.misc.smali.addMethod
import app.morphe.patches.shared.misc.smali.descriptor
import app.morphe.patches.shared.misc.smali.forwardStub
import app.morphe.patches.shared.misc.smali.parameterRegister
import app.morphe.util.findInstructionIndicesReversedOrThrow
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode

private const val TEXT_WAVE_CLASS = "Lapp/hxreborn/extension/kimi/textwave/TextWave;"
private const val WAVE_ROWS_CLASS = "Lapp/hxreborn/extension/kimi/textwave/WaveRows;"
private const val PATCHES_SETTINGS_ACTIVITY_CLASS = "Lapp/hxreborn/extension/kimi/settings/PatchesSettingsActivity;"
private const val APPLIED_PATCHES_CLASS = "Lapp/hxreborn/extension/kimi/settings/AppliedPatches;"
private const val PAINT = "Landroid/graphics/Paint;"
private const val RUNNABLE = "Ljava/lang/Runnable;"
private val TEXT_DRAW_NAMES = setOf("drawText", "drawTextRun", "drawGlyphs")

private object KimiTextCanvasFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf("Landroid/graphics/Path;"),
    filters = listOf(string("nativeCanvas")),
)

private object KimiAnnotatedTextDrawFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        string(
            "Internal Error: MultiParagraphLayoutCache could not provide TextLayoutResult during the draw phase",
            StringComparisonType.STARTS_WITH,
        ),
    ),
)

private object KimiSimpleTextDrawFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        string(
            "Internal Error: ParagraphLayoutCache could not provide TextLayoutResult during the draw phase",
            StringComparisonType.STARTS_WITH,
        ),
    ),
)

private object KimiInvalidateDrawFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        opcode(Opcode.MOVE_OBJECT, MatchFirst()),
        opcode(Opcode.CHECK_CAST, MatchAfterImmediately()),
        opcode(Opcode.IGET_OBJECT, MatchAfterImmediately()),
        opcode(Opcode.IGET_BOOLEAN, MatchAfterImmediately()),
        opcode(Opcode.IF_EQZ, MatchAfterImmediately()),
        opcode(Opcode.CONST_4, MatchAfterImmediately()),
        opcode(Opcode.INVOKE_STATIC, MatchAfterImmediately()),
        opcode(Opcode.MOVE_RESULT_OBJECT, MatchAfterImmediately()),
        opcode(Opcode.INVOKE_VIRTUAL, MatchAfterImmediately()),
        opcode(Opcode.RETURN_VOID, MatchAfterImmediately()),
    ),
)

@Suppress("unused")
val kimiTextWavePatch: Patch = patch(
    name = "Animated reply text wave",
    description = "Sweeps a moving light band across neutral-colored chat text such as replies, with Slow/Normal/Fast speed in Morphe settings.",
    default = true,
) {
    compatibleWith(*AppCompatibilities.KIMI_APPS)
    dependsOn(kimiTextWaveExtensionPatch, kimiPatchesSettingsPatch)

    execute {
        addAppliedPatchMetadata(APPLIED_PATCHES_CLASS, "animatedReplyTextWave", kimiTextWavePatch)
        forwardStub(PATCHES_SETTINGS_ACTIVITY_CLASS, "addWaveSpeedRow", WAVE_ROWS_CLASS)

        val canvas = KimiTextCanvasFingerprint.matchOrNull()?.classDef
            ?: throw PatchException("Could not find Compose AndroidCanvas in Kimi")
        val drawMethods = canvas.methods.filter {
            it.name in TEXT_DRAW_NAMES && it.parameterTypes.lastOrNull()?.toString() == PAINT
        }
        if (drawMethods.isEmpty()) {
            throw PatchException("Compose Canvas ${canvas.type} has no text draw methods")
        }
        drawMethods.forEach { method ->
            method.findInstructionIndicesReversedOrThrow(Opcode.RETURN_VOID).forEach { index ->
                method.addInstructions(index, "invoke-static { }, $TEXT_WAVE_CLASS->endText()V")
            }
            val paint = method.parameterRegister(method.parameterTypes.lastIndex)
            method.addInstructions(0, "invoke-static { $paint }, $TEXT_WAVE_CLASS->beginText($PAINT)V")
        }

        listOf(KimiAnnotatedTextDrawFingerprint, KimiSimpleTextDrawFingerprint).forEach { fp ->
            val match = fp.matchOrNull() ?: return@forEach
            val draw = match.method
            val node = match.classDef
            val drawParameters = draw.parameterTypes.map(CharSequence::toString)
            val drawInterface = node.interfaces.mapNotNull { classDefByOrNull(it) }.singleOrNull { type ->
                type.methods.any { it.name == draw.name && it.parameterTypes.map(CharSequence::toString) == drawParameters }
            }
            val invalidateDraw = drawInterface?.let { iface ->
                KimiInvalidateDrawFingerprint.matchAllOrNull().orEmpty()
                    .map { it.originalMethod }
                    .singleOrNull { it.parameterTypes.single().toString() == iface.type }
            }
            if (invalidateDraw != null && node.methods.none { it.name == "run" && it.parameterTypes.isEmpty() }) {
                draw.findInstructionIndicesReversedOrThrow(Opcode.RETURN_VOID).forEach { index ->
                    draw.addInstructionsAtControlFlowLabel(index, "invoke-static { }, $TEXT_WAVE_CLASS->endNode()V")
                }
                draw.addInstructions(0, "invoke-static { p0 }, $TEXT_WAVE_CLASS->beginNode($RUNNABLE)V")
                node.interfaces.add(RUNNABLE)
                node.addMethod(
                    "run",
                    emptyList(),
                    "V",
                    AccessFlags.PUBLIC.value,
                    1,
                    """
                        invoke-static { p0 }, ${descriptor(invalidateDraw)}
                        return-void
                    """,
                )
            }
        }
    }
}
