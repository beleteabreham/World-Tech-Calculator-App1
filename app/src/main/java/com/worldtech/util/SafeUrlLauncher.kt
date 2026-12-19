package com.worldtech.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.Locale

/**
 * Validates and opens external web URLs safely in a browsable handler.
 * Blocks dangerous schemes (javascript, data, file, content, intent),
 * blank hosts, and URLs with embedded user credentials.
 */
object SafeUrlLauncher {

    fun parseSafeWebUri(rawUrl: String, httpsOnly: Boolean = false): Uri? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > 4096) return null
        if (trimmed.any { it.isISOControl() }) return null
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return null
        val allowed = if (httpsOnly) scheme == "https" else (scheme == "https" || scheme == "http")
        if (!allowed) return null
        if (uri.host.isNullOrBlank()) return null
        if (!uri.userInfo.isNullOrEmpty()) return null
        return uri
    }

    fun openExternalUrl(
        context: Context,
        rawUrl: String,
        httpsOnly: Boolean = false
    ): Boolean {
        val safeUri = parseSafeWebUri(rawUrl, httpsOnly = httpsOnly) ?: return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, safeUri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
