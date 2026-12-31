package app.morphe.patches.kimi.misc

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.Patch
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.addInstructionsAtControlFlowLabel
import app.morphe.patches.kimi.misc.settings.kimiPatchesSettingsPatch
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.addAppliedPatchMetadata
import app.morphe.patches.shared.misc.smali.addMethod
import app.morphe.util.findInstructionIndicesReversedOrThrow
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode

private const val KEEP_SCREEN_ON_CLASS = "Lapp/hxreborn/extension/kimi/misc/KeepScreenOn;"
private const val APPLIED_PATCHES_CLASS = "Lapp/hxreborn/extension/kimi/settings/AppliedPatches;"
private const val MAIN_ACTIVITY_CLASS = "Lcom/moonshot/kimichat/MainActivity;"

private object MainActivityOnResumeKeepScreenOnFingerprint : Fingerprint(
    definingClass = MAIN_ACTIVITY_CLASS,
    name = "onResume",
    returnType = "V",
    parameters = emptyList(),
)

@Suppress("unused")
val kimiKeepScreenOnPatch: Patch = patch(
    name = "Keep screen on",
    description = "Keeps the screen awake while Kimi is open (toggleable in Morphe settings).",
    default = true,
) {
    compatibleWith(*AppCompatibilities.KIMI_APPS)
    dependsOn(kimiPatchesSettingsPatch)

    execute {
        addAppliedPatchMetadata(APPLIED_PATCHES_CLASS, "keepScreenOn", kimiKeepScreenOnPatch)

        val mainOnResume = MainActivityOnResumeKeepScreenOnFingerprint.methodOrNull
        if (mainOnResume != null) {
            mainOnResume.findInstructionIndicesReversedOrThrow(Opcode.RETURN_VOID).forEach { index ->
                mainOnResume.addInstructionsAtControlFlowLabel(
                    index,
                    "invoke-static { p0 }, $KEEP_SCREEN_ON_CLASS->apply(Landroid/app/Activity;)V",
                )
            }
        } else {
            val mainClass = mutableClassDefByOrNull(MAIN_ACTIVITY_CLASS)
            if (mainClass != null) {
                val superClass = mainClass.superclass
                mainClass.addMethod(
                    "onResume",
                    emptyList(),
                    "V",
                    AccessFlags.PROTECTED.value,
                    2,
                    """
                        invoke-super { p0 }, $superClass->onResume()V
                        invoke-static { p0 }, $KEEP_SCREEN_ON_CLASS->apply(Landroid/app/Activity;)V
                        return-void
                    """,
                )
            }
        }
    }
}
