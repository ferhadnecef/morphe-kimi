package app.morphe.patches.kimi.misc.wallpaper

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.Patch
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patcher.string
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

private object NavControllerGetGraphFingerprint : Fingerprint(
    filters = listOf(
        string("You must call setGraph() before calling getGraph()"),
    ),
)

private object NavDestinationLookupFingerprint : Fingerprint(
    parameters = listOf("I", "L", "L", "Z"),
    filters = listOf(
        string("destination"),
    ),
)

private object SidebarDrawerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "F", "L", "L", "L", "L", "I"),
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

        val navMatch = NavControllerGetGraphFingerprint.matchOrNull()
        val destLookup = NavDestinationLookupFingerprint.matchOrNull()
        if (navMatch != null && destLookup != null) {
            val navClass = navMatch.classDef
            val destType = destLookup.method.returnType
            val currentDest = navClass.methods.firstOrNull {
                it.parameterTypes.isEmpty() && it.returnType == destType
            }
            val dispatch = navClass.methods.firstOrNull {
                it.parameterTypes.isEmpty() && it.returnType == "Z"
            }
            if (currentDest != null && dispatch != null) {
                dispatch.addInstructions(
                    0,
                    """
                        invoke-virtual { p0 }, ${navClass.type}->${currentDest.name}()$destType
                        move-result-object v0
                        invoke-static { v0 }, $CHAT_WALLPAPER_CLASS->onDestinationChanged(Ljava/lang/Object;)V
                    """.trimIndent(),
                )
            }
        }

        val drawerMethod = SidebarDrawerFingerprint.methodOrNull
        if (drawerMethod != null) {
            val drawerStateType = drawerMethod.parameterTypes[3].toString()
            val isOpenMethod = classDefByOrNull(drawerStateType)?.methods?.firstOrNull {
                it.parameterTypes.isEmpty() && it.returnType == "Z"
            }
            if (isOpenMethod != null) {
                drawerMethod.addInstructions(
                    0,
                    """
                        move-object/from16 v0, p3
                        invoke-interface { v0 }, $drawerStateType->${isOpenMethod.name}()Z
                        move-result v0
                        invoke-static { v0 }, $CHAT_WALLPAPER_CLASS->onDrawerOpenChanged(Z)V
                    """.trimIndent(),
                )
            }
        }
    }
}
