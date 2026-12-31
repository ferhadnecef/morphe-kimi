package app.morphe.patches.kimi.misc

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.Patch
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.string
import app.morphe.patcher.util.smali.ExternalLabel
import app.morphe.patches.kimi.misc.settings.kimiPatchesSettingsPatch
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.addAppliedPatchMetadata
import com.android.tools.smali.dexlib2.AccessFlags

private const val PATCH_SETTINGS_CLASS = "Lapp/hxreborn/extension/kimi/PatchSettings;"
private const val APPLIED_PATCHES_CLASS = "Lapp/hxreborn/extension/kimi/settings/AppliedPatches;"

private object MessageCenterGetReadStatesFingerprint : Fingerprint(
    filters = listOf(
        string("kimi.gateway.message.v1.MessageCenterService/GetReadStates"),
    ),
)

private object SidebarBellButtonFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "I"),
    filters = listOf(
        methodCall(
            definingClass = "Lcom/moonshot/kimichat/abconfig/a;",
            name = "a",
            parameters = emptyList(),
            returnType = "Z",
        ),
    ),
)

@Suppress("unused")
val kimiHideMessageCenterBellPatch: Patch = patch(
    name = "Hide message center bell",
    description = "Hides the notification bell in the sidebar and suppresses unread badge dots from Message Center.",
    default = true,
) {
    compatibleWith(*AppCompatibilities.KIMI_APPS)
    dependsOn(kimiPatchesSettingsPatch)

    execute {
        addAppliedPatchMetadata(APPLIED_PATCHES_CLASS, "hideMessageCenterBell", kimiHideMessageCenterBellPatch)

        val bellMethod = SidebarBellButtonFingerprint.methodOrNull
            ?: throw PatchException("Could not find sidebar message center bell composable")
        bellMethod.addInstructions(
            0,
            """
                invoke-static {}, $PATCH_SETTINGS_CLASS->hideMessageCenterBell()Z
                move-result v0
                if-eqz v0, :show
                return-void
                :show
                nop
            """.trimIndent(),
        )

        val dataCenterClass = MessageCenterGetReadStatesFingerprint.matchOrNull()?.classDef
            ?: throw PatchException("Could not find MessageCenterDataCenter")
        val boolAccess = AccessFlags.PUBLIC.value or AccessFlags.STATIC.value
        dataCenterClass.methods
            .filter {
                (it.accessFlags and boolAccess) == boolAccess &&
                    it.returnType == "Z" &&
                    it.parameterTypes.isEmpty()
            }
            .forEach { method ->
                method.addInstructions(
                    0,
                    """
                        invoke-static {}, $PATCH_SETTINGS_CLASS->hideMessageCenterBell()Z
                        move-result v0
                        if-eqz v0, :keep
                        const/4 v0, 0x0
                        return v0
                        :keep
                        nop
                    """.trimIndent(),
                    ExternalLabel("keep", method.getInstruction(0)),
                )
            }
    }
}
