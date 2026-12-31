package app.morphe.patches.kimi.misc

import app.morphe.patcher.patch.Patch
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.gms.MICROG_REQUIREMENT
import app.morphe.patches.shared.misc.gms.gmsCoreSupportPatchFor
import app.morphe.patches.shared.misc.gms.playServicesCredentialProviderPatch
import app.morphe.patches.shared.misc.pairip.removePairipProtectionPatch

@Suppress("unused")
val gmsCoreSupportPatch: Patch = gmsCoreSupportPatchFor(
    AppCompatibilities.KIMI,
    removePairipProtectionPatch,
    playServicesCredentialProviderPatch,
    default = true,
    additionalCompatibilities = listOf(AppCompatibilities.KIMI_ANY_VERSION),
    description = "Opens Kimi on phones without Google Play Services and signs in with Google through MicroG. " +
        MICROG_REQUIREMENT,
)
