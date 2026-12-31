package app.morphe.patches.kimi.misc.settings

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.Patch
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patches.all.misc.resources.addAppResources
import app.morphe.patches.all.misc.resources.addResourcesPatch
import app.morphe.patches.all.misc.resources.localesDeepSeek
import app.morphe.patches.all.misc.resources.setAddResourceLocale
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.extension.kimiSettingsExtensionPatch
import app.morphe.patches.shared.misc.patchesmenu.addAboutRow
import app.morphe.patches.shared.misc.smali.addMethod
import app.morphe.util.ResourceGroup
import app.morphe.util.adoptChild
import app.morphe.util.copyResources
import com.android.tools.smali.dexlib2.AccessFlags
import org.w3c.dom.Element

private const val SETTINGS_ACTIVITY_NAME = "app.hxreborn.extension.kimi.settings.PatchesSettingsActivity"
private const val SETTINGS_ACTIVITY_CLASS = "Lapp/hxreborn/extension/kimi/settings/PatchesSettingsActivity;"
private const val MAIN_ACTIVITY_CLASS = "Lcom/moonshot/kimichat/MainActivity;"

private object MainActivityOnCreateFingerprint : Fingerprint(
    definingClass = MAIN_ACTIVITY_CLASS,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)

private val kimiPatchesResourcesPatch = patch {
    dependsOn(addResourcesPatch)
    execute {
        setAddResourceLocale(localesDeepSeek)
        addAppResources("kimi")
        copyResources(
            "kimi",
            ResourceGroup(
                "drawable",
                "hx_deepseek_ic_patches.xml",
                "hx_deepseek_ic_arrow_back.xml",
                "hx_deepseek_ic_graphic_eq.xml",
                "hx_deepseek_ic_speed.xml",
                "hx_deepseek_ic_update.xml",
                "hx_deepseek_ic_apps.xml",
                "hx_deepseek_ic_shield.xml",
                "hx_deepseek_ic_palette.xml",
                "hx_deepseek_ic_dark_mode.xml",
                "hx_deepseek_ic_wallpaper.xml",
                "hx_deepseek_ic_opacity.xml",
                "hx_deepseek_ic_waves.xml",
                "hx_deepseek_ic_notifications.xml",
                "hx_deepseek_ic_fit.xml",
                "hx_deepseek_ic_backup.xml",
                "hx_deepseek_ic_storage.xml",
            ),
        )
    }
}

@Suppress("unused")
val kimiPatchesSettingsPatch: Patch = patch(
    name = "Morphe settings",
    description = "Adds the Morphe patches settings menu (accessible via app icon long-press shortcut) without duplicating Kimi's own settings.",
    default = true,
) {
    compatibleWith(*AppCompatibilities.KIMI_APPS)
    dependsOn(kimiSettingsExtensionPatch, kimiPatchesResourcesPatch)

    execute {
        addAboutRow(*AppCompatibilities.KIMI_APPS)
        document("AndroidManifest.xml").use { doc ->
            val application = doc.getElementsByTagName("application").item(0) as Element
            application.adoptChild("activity") {
                setAttribute("android:name", SETTINGS_ACTIVITY_NAME)
                setAttribute("android:exported", "true")
                setAttribute("android:theme", "@android:style/Theme.DeviceDefault.NoActionBar")
            }
        }

        val mainOnCreate = MainActivityOnCreateFingerprint.methodOrNull
        if (mainOnCreate != null) {
            mainOnCreate.addInstructions(
                0,
                "invoke-static { p0 }, $SETTINGS_ACTIVITY_CLASS->registerShortcut(Landroid/app/Activity;)V",
            )
        } else {
            val mainClass = mutableClassDefByOrNull(MAIN_ACTIVITY_CLASS)
            if (mainClass != null) {
                val superClass = mainClass.superclass
                mainClass.addMethod(
                    "onCreate",
                    listOf("Landroid/os/Bundle;"),
                    "V",
                    AccessFlags.PROTECTED.value,
                    2,
                    """
                        invoke-super { p0, p1 }, $superClass->onCreate(Landroid/os/Bundle;)V
                        invoke-static { p0 }, $SETTINGS_ACTIVITY_CLASS->registerShortcut(Landroid/app/Activity;)V
                        return-void
                    """,
                )
            }
        }
    }
}
