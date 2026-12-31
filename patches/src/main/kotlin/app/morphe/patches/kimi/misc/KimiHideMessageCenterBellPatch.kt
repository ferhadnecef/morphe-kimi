package app.morphe.patches.kimi.misc

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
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
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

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

private object SidebarBottomBarFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "L", "L", "I"),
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
        val boolMethods = dataCenterClass.methods.filter {
            (it.accessFlags and boolAccess) == boolAccess &&
                it.returnType == "Z" &&
                it.parameterTypes.isEmpty()
        }
        boolMethods.forEach { method ->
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
            )
        }

        val boolNames = boolMethods.map { it.name }.toSet()
        val bottomBar = SidebarBottomBarFingerprint.matchAllOrNull().orEmpty()
            .map { it.method }
            .firstOrNull { candidate ->
                candidate.instructions.any { insn ->
                    insn.opcode == Opcode.INVOKE_STATIC &&
                        ((insn as? ReferenceInstruction)?.reference as? MethodReference)?.let {
                            it.definingClass == dataCenterClass.type && it.name in boolNames
                        } == true
                }
            }
            ?: throw PatchException("Could not find sidebar bottom bar composable")
        val insns = bottomBar.instructions
        val bellStartIndex = insns.indexOfFirst { insn ->
            insn.opcode == Opcode.INVOKE_STATIC &&
                ((insn as? ReferenceInstruction)?.reference as? MethodReference)?.let {
                    it.definingClass == dataCenterClass.type && it.name in boolNames
                } == true
        }
        val skipTargetIndex = (bellStartIndex until insns.size).lastOrNull { idx ->
            val insn = insns[idx]
            insn.opcode == Opcode.INVOKE_VIRTUAL &&
                ((insn as? ReferenceInstruction)?.reference as? MethodReference)?.let {
                    it.definingClass == "Lz2/r;" && it.name == "q"
                } == true
        } ?: throw PatchException("Could not find end of sidebar bottom bar Row")
        val scratchReg = (insns.getOrNull(bellStartIndex + 1) as? OneRegisterInstruction)?.registerA
            ?.takeIf { it < 16 }
            ?: (insns.getOrNull(bellStartIndex + 2) as? OneRegisterInstruction)?.registerA
                ?.takeIf { it < 16 }
            ?: throw PatchException("No low scratch register available in sidebar bottom bar")
        val boolReg = (insns[skipTargetIndex] as? FiveRegisterInstruction)?.registerD
            ?: throw PatchException("Unexpected instruction at end of sidebar bottom bar Row")
        bottomBar.addInstructions(
            bellStartIndex,
            """
                invoke-static {}, $PATCH_SETTINGS_CLASS->hideMessageCenterBell()Z
                move-result v$scratchReg
                if-eqz v$scratchReg, :show_bell
                move-object/from16 v0, p0
                const/4 v$boolReg, 0x1
                goto :skip_bell
                :show_bell
                nop
            """.trimIndent(),
            ExternalLabel("skip_bell", bottomBar.getInstruction(skipTargetIndex)),
        )
    }
}
