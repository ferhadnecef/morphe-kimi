package app.morphe.patches.kimi.misc.settings

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.Patch
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.morphe.patches.all.misc.resources.addResourcesPatch
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.extension.kimiSettingsExtensionPatch
import app.morphe.patches.shared.misc.smali.addMethod
import app.morphe.patches.shared.misc.smali.callSuper
import app.morphe.util.adoptChild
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

@Suppress("unused")
val kimiPatchesSettingsPatch: Patch = patch(
    name = "Morphe settings",
    description = "Adds the Morphe patches settings menu (accessible via app icon long-press shortcut) without duplicating Kimi's own settings.",
    default = true,
) {
    compatibleWith(*AppCompatibilities.KIMI_APPS)
    dependsOn(kimiSettingsExtensionPatch, addResourcesPatch)

    execute {
        document("AndroidManifest.xml").use { doc ->
            val application = doc.getElementsByTagName("application").item(0) as Element
            application.adoptChild("activity") {
                setAttribute("android:name", SETTINGS_ACTIVITY_NAME)
                setAttribute("android:exported", "true")
                setAttribute("android:theme", "@android:style/Theme.DeviceDefault")
            }
        }

        val mainOnCreate = MainActivityOnCreateFingerprint.methodOrNull
        if (mainOnCreate != null) {
            mainOnCreate.addInstructions(
                0,
                "invoke-static { p0 }, $SETTINGS_ACTIVITY_CLASS->registerShortcut(Landroid/app/Activity;)V",
            )
        } else {
            val mainClass = classDefByOrNull(MAIN_ACTIVITY_CLASS)
            if (mainClass != null) {
                val superClass = mainClass.superclass
                mainClass.addMethod(
                    "onCreate",
                    listOf("Landroid/os/Bundle;"),
                    "V",
                    AccessFlags.PROTECTED.value,
                    2,
                    """
                        ${callSuper(superClass, "onCreate", listOf("Landroid/os/Bundle;"), "V", "p0, p1")}
                        invoke-static { p0 }, $SETTINGS_ACTIVITY_CLASS->registerShortcut(Landroid/app/Activity;)V
                        return-void
                    """,
                )
            }
        }
    }
}
