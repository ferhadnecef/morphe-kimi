package app.morphe.patches.kimi.misc.wallpaper

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.Patch
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patches.kimi.misc.settings.kimiPatchesSettingsPatch
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.addAppliedPatchMetadata
import app.morphe.patches.shared.misc.extension.kimiWallpaperExtensionPatch
import app.morphe.patches.shared.misc.smali.addMethod
import app.morphe.patches.shared.misc.smali.forwardStub
import com.android.tools.smali.dexlib2.AccessFlags

private const val CHAT_WALLPAPER_CLASS = "Lapp/hxreborn/extension/kimi/wallpaper/ChatWallpaper;"
private const val WALLPAPER_ROWS_CLASS = "Lapp/hxreborn/extension/kimi/wallpaper/WallpaperRows;"
private const val PATCHES_SETTINGS_ACTIVITY_CLASS = "Lapp/hxreborn/extension/kimi/settings/PatchesSettingsActivity;"
private const val APPLIED_PATCHES_CLASS = "Lapp/hxreborn/extension/kimi/settings/AppliedPatches;"
private const val MAIN_ACTIVITY_CLASS = "Lcom/moonshot/kimichat/MainActivity;"

private object MainActivityOnResumeFingerprint : Fingerprint(
    definingClass = MAIN_ACTIVITY_CLASS,
    name = "onResume",
    returnType = "V",
    parameters = emptyList(),
)

@Suppress("unused")
val kimiChatWallpaperPatch: Patch = patch(
    name = "Chat wallpaper",
    description = "Adds custom chat wallpaper with image picker, fit modes, and visibility slider in Morphe settings.",
    default = true,
) {
    compatibleWith(*AppCompatibilities.KIMI_APPS)
    dependsOn(kimiWallpaperExtensionPatch, kimiPatchesSettingsPatch)

    execute {
        addAppliedPatchMetadata(APPLIED_PATCHES_CLASS, "chatWallpaper", kimiChatWallpaperPatch)
        forwardStub(PATCHES_SETTINGS_ACTIVITY_CLASS, "addChatWallpaperRows", WALLPAPER_ROWS_CLASS)

        val mainOnResume = MainActivityOnResumeFingerprint.methodOrNull
        if (mainOnResume != null) {
            mainOnResume.addInstructions(
                0,
                "invoke-static { p0 }, $CHAT_WALLPAPER_CLASS->install(Landroid/app/Activity;)V",
            )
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
                        invoke-static { p0 }, $CHAT_WALLPAPER_CLASS->install(Landroid/app/Activity;)V
                        return-void
                    """,
                )
            }
        }
    }
}
