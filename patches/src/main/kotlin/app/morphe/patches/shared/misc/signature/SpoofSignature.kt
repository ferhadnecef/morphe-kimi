/*
 * Copyright © 2026 hxreborn
 * https://github.com/hxreborn/morphe-patches
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */
package app.morphe.patches.shared.misc.signature

import app.morphe.patcher.PackageMetadata
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patches.all.misc.fix.spoofsignature.isCertMaybeInauthentic
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.util.NoCertificateException
import app.morphe.util.getEndEntityCertificate
import app.morphe.util.indexOfFirstStringInstructionOrThrow
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import java.security.MessageDigest
import java.security.cert.X509Certificate

internal fun X509Certificate.digest(algorithm: String): ByteArray = MessageDigest.getInstance(algorithm).digest(encoded)

internal fun PackageMetadata.stockSigningCertificate(): X509Certificate {
    val v3Signer = if (signingCertificates.values.all(List<X509Certificate>::isEmpty)) readV3Signer() else null
    val certificate = v3Signer?.let { it.lineage.firstOrNull() ?: it.certificate } ?: try {
        getEndEntityCertificate(signingCertificates)
    } catch (ex: NoCertificateException) {
        throw PatchException("The app being patched is not signed", ex)
    }

    if (isCertMaybeInauthentic(certificate)) {
        throw PatchException(
            "The app being patched was re-signed and no longer carries the developer certificate. " +
                "Patch a stock APK instead.",
        )
    }

    val declaredSha256 = declaredSignatures(packageName)
    if (declaredSha256.isNotEmpty()) {
        val signerCertificates = listOf(certificate) + v3Signer?.let { listOf(it.certificate) + it.lineage }.orEmpty()
        val signerSha256 = signerCertificates.map { signer ->
            signer.digest("SHA-256").toHexString()
        }
        val certificateSha256 = signerSha256.first()
        if (signerSha256.none { it in declaredSha256 }) {
            throw PatchException(
                "The app being patched is not signed with the $packageName developer certificate " +
                    "($certificateSha256). Patch a stock APK instead.",
            )
        }
    }

    return certificate
}

private fun declaredSignatures(packageName: String): Set<String> =
    AppCompatibilities::class.java.methods
        .filter { it.returnType == Compatibility::class.java && it.parameterTypes.isEmpty() }
        .map { it.invoke(AppCompatibilities) as Compatibility }
        .filter { it.packageName == packageName }
        .flatMap { it.signatures.orEmpty() }
        .toSet()

internal fun MutableMethod.replaceString(placeholder: String, value: String) {
    val index = indexOfFirstStringInstructionOrThrow(placeholder)
    val register = getInstruction<OneRegisterInstruction>(index).registerA

    replaceInstruction(index, "const-string v$register, \"$value\"")
}
