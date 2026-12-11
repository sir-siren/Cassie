package com.cashcounter.ledger.core.update

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File

sealed interface ApkInstallLaunchResult {
    data object LaunchedInstaller : ApkInstallLaunchResult
    data object NeedsInstallPermission : ApkInstallLaunchResult
    data class Error(val message: String) : ApkInstallLaunchResult
}

/**
 * Launches Android's system package installer for a downloaded release APK via scoped [FileProvider].
 * Handles Android 8+ (API 26+) "Install unknown apps" permission flow gracefully.
 */
object ApkInstaller {
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    fun installApk(context: Context, apkFilePath: String): ApkInstallLaunchResult {
        val apkFile = File(apkFilePath)
        val allowedDir = File(context.cacheDir, "updates").canonicalPath + File.separator
        if (
            !apkFile.exists() ||
            !apkFile.isFile ||
            apkFile.length() <= 0L ||
            !apkFile.canonicalPath.startsWith(allowedDir)
        ) {
            return ApkInstallLaunchResult.Error("Update file is missing. Please download again.")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${context.packageName}".toUri(),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching {
                context.startActivity(settingsIntent)
                ApkInstallLaunchResult.NeedsInstallPermission
            }.getOrElse {
                ApkInstallLaunchResult.Error("Allow 'Install unknown apps' for Caisse in Android Settings.")
            }
        }

        val contentUri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        }.getOrElse {
            return ApkInstallLaunchResult.Error("Could not prepare update installer.")
        }

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(installIntent)
            ApkInstallLaunchResult.LaunchedInstaller
        }.getOrElse {
            ApkInstallLaunchResult.Error("Could not open Android package installer.")
        }
    }
}
