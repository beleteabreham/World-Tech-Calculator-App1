package com.worldtech.util

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.net.Uri
import android.os.Build
import android.text.TextUtils
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

data class LanguageOption(
    val code: String,
    val nativeName: String,
    val englishName: String
)

data class TranslatorLanguageOption(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val group: String,
    val googleTranslateCode: String
)

object LanguageManager {
    private const val PREFS_NAME = "world_tech_calc_prefs"
    private const val KEY_LANGUAGE_CODE = "language_code"
    private const val KEY_LANG_ONBOARDING_SHOWN = "language_onboarding_shown"
    private val LANGUAGE_CODE_REGEX = Regex("^(SYSTEM|[a-z]{2,3}(-[A-Za-z0-9]{2,4})?)$")

    val supportedLanguages: List<LanguageOption> = listOf(
        LanguageOption("SYSTEM", "System Default", "Device Language"),
        LanguageOption("en", "English", "English"),
        LanguageOption("am", "አማርኛ", "Amharic"),
        LanguageOption("om", "Afaan Oromoo", "Afaan Oromo"),
        LanguageOption("ti", "ትግርኛ", "Tigrinya"),
        LanguageOption("so", "Soomaali", "Somali"),
        LanguageOption("aa", "Qafar af", "Afar"),
        LanguageOption("es", "Español", "Spanish"),
        LanguageOption("fr", "Français", "French"),
        LanguageOption("de", "Deutsch", "German"),
        LanguageOption("ar", "العربية", "Arabic"),
        LanguageOption("zh-CN", "简体中文", "Chinese (Simplified)"),
        LanguageOption("hi", "हिन्दी", "Hindi"),
        LanguageOption("pt", "Português", "Portuguese"),
        LanguageOption("ru", "Русский", "Russian"),
        LanguageOption("ja", "日本語", "Japanese"),
        LanguageOption("ko", "한국어", "Korean"),
        LanguageOption("tr", "Türkçe", "Turkish"),
        LanguageOption("id", "Bahasa Indonesia", "Indonesian"),
        LanguageOption("it", "Italiano", "Italian")
    )

    val translatorLanguages: List<TranslatorLanguageOption>
        get() = GoogleTranslateCatalog.allLanguages

    fun buildGoogleTranslateUrl(sourceCode: String, targetCode: String, text: String): String {
        val sl = translatorLanguages.firstOrNull { it.code == sourceCode }?.googleTranslateCode ?: "auto"
        val tl = translatorLanguages.firstOrNull { it.code == targetCode }?.googleTranslateCode ?: "en"
        val encodedText = Uri.encode(text.trim())
        return "https://translate.google.com/?sl=${Uri.encode(sl)}&tl=${Uri.encode(tl)}&text=$encodedText&op=translate"
    }

    fun isValidCode(code: String): Boolean = LANGUAGE_CODE_REGEX.matches(code)

    fun sanitizeCode(code: String?): String {
        val trimmed = code?.trim().orEmpty()
        return if (isValidCode(trimmed)) trimmed else "SYSTEM"
    }

    fun getSavedLanguageCode(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return sanitizeCode(prefs.getString(KEY_LANGUAGE_CODE, "SYSTEM"))
    }

    fun saveLanguageCode(context: Context, code: String) {
        val clean = sanitizeCode(code)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE_CODE, clean)
            .apply()
    }

    fun isLanguageOnboardingShown(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_LANG_ONBOARDING_SHOWN, false)
    }

    fun markLanguageOnboardingShown(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LANG_ONBOARDING_SHOWN, true)
            .apply()
    }

    fun resolveLocale(context: Context, languageCode: String): Locale {
        val clean = sanitizeCode(languageCode)
        if (clean == "SYSTEM") {
            val sysConfig = context.applicationContext.resources.configuration
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                sysConfig.locales.takeIf { !it.isEmpty }?.get(0) ?: Locale.getDefault()
            } else {
                @Suppress("DEPRECATION")
                sysConfig.locale ?: Locale.getDefault()
            }
        }
        return Locale.forLanguageTag(clean)
    }

    fun labelFor(code: String): String {
        val option = supportedLanguages.firstOrNull { it.code == code }
        return option?.nativeName ?: code
    }

    fun displayLanguageForAi(context: Context, languageCode: String): String {
        val clean = sanitizeCode(languageCode)
        val matched = supportedLanguages.firstOrNull { it.code == clean }
        if (matched != null && clean != "SYSTEM") {
            return "${matched.englishName} (${matched.nativeName})"
        }
        val locale = resolveLocale(context, languageCode)
        val englishName = locale.getDisplayLanguage(Locale.ENGLISH).ifBlank { "English" }
        val nativeName = locale.getDisplayLanguage(locale).ifBlank { englishName }
        return if (englishName == nativeName) englishName else "$englishName ($nativeName)"
    }

    fun createLocalizedResources(base: Context, languageCode: String): Pair<Resources, Locale> {
        val clean = sanitizeCode(languageCode)
        val locale = resolveLocale(base, clean)
        if (clean == "SYSTEM") {
            return base.resources to locale
        }
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        val configContext = base.createConfigurationContext(config)
        return configContext.resources to locale
    }
}

private class LocalizedContextWrapper(
    base: Context,
    private val localizedResources: Resources
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}

@Composable
fun ProvideLocalizedContext(
    languageCode: String,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val (localizedResources, locale) = remember(baseContext, languageCode) {
        val pair = LanguageManager.createLocalizedResources(baseContext, languageCode)
        Locale.setDefault(pair.second)
        pair
    }
    val wrappedContext = remember(baseContext, localizedResources) {
        if (localizedResources === baseContext.resources) baseContext
        else LocalizedContextWrapper(baseContext, localizedResources)
    }
    val layoutDirection = remember(locale) {
        if (TextUtils.getLayoutDirectionFromLocale(locale) == View.LAYOUT_DIRECTION_RTL) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }
    }

    CompositionLocalProvider(
        LocalContext provides wrappedContext,
        LocalConfiguration provides localizedResources.configuration,
        LocalLayoutDirection provides layoutDirection
    ) {
        content()
    }
}
