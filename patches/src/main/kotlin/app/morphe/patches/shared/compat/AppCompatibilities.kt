package app.morphe.patches.shared.compat

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

@Suppress("MemberVisibilityCanBePrivate")
internal object AppCompatibilities {
    val KIMI = Compatibility(
        name = "Kimi",
        packageName = "com.moonshot.kimichat",
        apkFileType = ApkFileType.APKS,
        appIconColor = 0x1E293B,
        targets = listOf(
            AppTarget(version = "3.2.6", minSdk = 24),
            AppTarget(version = "3.2.5", versionCode = 397, minSdk = 24),
        ),
    )

    val KIMI_ANY_VERSION = Compatibility(
        name = KIMI.name!!,
        packageName = KIMI.packageName!!,
        apkFileType = KIMI.apkFileType,
        appIconColor = KIMI.appIconColor,
        targets = listOf(AppTarget(version = null, minSdk = 24)),
    )

    val KIMI_APPS = arrayOf(KIMI, KIMI_ANY_VERSION)
}
