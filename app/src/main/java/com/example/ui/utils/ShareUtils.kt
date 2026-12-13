package com.example.ui.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object ShareUtils {
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    private const val APK_FILE_NAME = "TapCoin.apk"

    fun buildReferralMessage(referCode: String): String {
        val link = "https://ais-pre-v52zgiylpztasawqq4u3ew-1015863730839.asia-southeast1.run.app/?ref=$referCode"
        return "TapCoin App Download करो, Tap करके पैसे कमाओ! 💰\n" +
            "Install करके Login करो (ID: $referCode): $link"
    }

    fun shareOnWhatsApp(context: Context, message: String) {
        val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(whatsappIntent)
        } catch (_: Exception) {
            shareGeneric(context, message, "Share TapCoin via WhatsApp")
        }
    }

    fun shareOnTelegram(context: Context, message: String) {
        val telegramIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("org.telegram.messenger")
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(telegramIntent)
        } catch (_: Exception) {
            shareGeneric(context, message, "Share TapCoin via Telegram")
        }
    }

    fun shareGeneric(context: Context, message: String, chooserTitle: String = "Share TapCoin") {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun copyInstalledApkToUri(context: Context, destinationUri: Uri): Boolean {
        val sourcePath = context.applicationInfo?.sourceDir ?: return false
        val sourceFile = File(sourcePath)
        if (!sourceFile.exists()) return false
        return runCatching {
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } != null
        }.getOrDefault(false)
    }

    fun shareApkFile(context: Context, preferWhatsApp: Boolean = false): Boolean {
        val apkFile = prepareShareableApkFile(context) ?: return false
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        }.getOrNull() ?: return false

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = APK_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, APK_FILE_NAME)
            putExtra(
                Intent.EXTRA_TEXT,
                "TapCoin App APK फ़ाइल इनस्टॉल करें और Tap करके Coins कमाएं!"
            )
            clipData = ClipData.newRawUri(APK_FILE_NAME, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (preferWhatsApp) {
            val waIntent = Intent(sendIntent).apply { setPackage("com.whatsapp") }
            val started = runCatching { context.startActivity(waIntent) }.isSuccess
            if (started) return true
        }

        val chooser = Intent.createChooser(sendIntent, "Share TapCoin.apk").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching { context.startActivity(chooser) }.isSuccess
    }

    private fun prepareShareableApkFile(context: Context): File? {
        val sourcePath = context.applicationInfo?.sourceDir ?: return null
        val sourceFile = File(sourcePath)
        if (!sourceFile.exists()) return null
        return runCatching {
            val dir = File(context.cacheDir, "shared_apk").apply { mkdirs() }
            val target = File(dir, APK_FILE_NAME)
            sourceFile.inputStream().use { input ->
                target.outputStream().use { out ->
                    input.copyTo(out)
                }
            }
            target
        }.getOrNull()
    }
}
