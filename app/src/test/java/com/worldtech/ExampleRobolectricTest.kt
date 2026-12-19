package com.worldtech

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.worldtech.data.ai.AiJsonCodec
import com.worldtech.data.ai.AiModelChoice
import com.worldtech.data.ai.AiModelRouter
import com.worldtech.data.ai.AiPersonalizationConfig
import com.worldtech.data.ai.AiReasoningMode
import com.worldtech.data.ai.AiResponseLength
import com.worldtech.data.ai.AiResponseParser
import com.worldtech.data.ai.AiResponseStyle
import com.worldtech.data.ai.AiTaskIntent
import com.worldtech.data.ai.WorldtechAiService
import com.worldtech.data.local.AiConversationEntity
import com.worldtech.data.local.AiMessageEntity
import com.worldtech.data.local.AiPreferencesEntity
import com.worldtech.data.local.AppDatabase
import com.worldtech.data.local.LocalCalculationEntity
import com.worldtech.data.local.TranslationCacheEntity
import com.worldtech.data.model.UserProfile
import com.worldtech.domain.offline.OfflineAiSolver
import com.worldtech.domain.offline.OfflineCatalog
import com.worldtech.ui.screens.AiMarkdownParser
import com.worldtech.ui.screens.MarkdownSegment
import com.worldtech.util.DocumentTextExtractor
import com.worldtech.util.LanguageManager
import com.worldtech.util.NotificationHelper
import com.worldtech.util.OfflineTrialManager
import com.worldtech.util.VoiceAssistantController
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.ThinkingLevel
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("World Tech Calculator", appName)
    }

    @Test
    fun `localized resources resolve across supported world and Ethiopian languages`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val (esResources, _) = LanguageManager.createLocalizedResources(context, "es")
        assertEquals("Calculadora", esResources.getString(R.string.nav_calculator))

        val (arResources, arLocale) = LanguageManager.createLocalizedResources(context, "ar")
        assertEquals("الآلة الحاسبة", arResources.getString(R.string.nav_calculator))
        assertEquals("ar", arLocale.language)

        val (zhResources, _) = LanguageManager.createLocalizedResources(context, "zh-CN")
        assertEquals("计算器", zhResources.getString(R.string.nav_calculator))

        val (omResources, _) = LanguageManager.createLocalizedResources(context, "om")
        assertEquals("Kaalkuleetarii", omResources.getString(R.string.nav_calculator))
        assertEquals("Imaammata Mateenyaa", omResources.getString(R.string.legal_privacy_btn))

        val (tiResources, _) = LanguageManager.createLocalizedResources(context, "ti")
        assertEquals("ካልኩሌተር", tiResources.getString(R.string.nav_calculator))
        assertEquals("ፖሊሲ ብሕትውና", tiResources.getString(R.string.legal_privacy_btn))

        val (soResources, _) = LanguageManager.createLocalizedResources(context, "so")
        assertEquals("Xisaabiye", soResources.getString(R.string.nav_calculator))
        assertEquals("Siyaasadda Asturnaanta", soResources.getString(R.string.legal_privacy_btn))

        val (aaResources, _) = LanguageManager.createLocalizedResources(context, "aa")
        assertEquals("Hisaabih Maqay", aaResources.getString(R.string.nav_calculator))
        assertEquals("Siraat Imaammata", aaResources.getString(R.string.legal_privacy_btn))

        assertTrue(context.getString(R.string.legal_copyright_footer).contains("2026 World Technologies"))
    }

    @Test
    fun `language sanitization, Ethiopian and full Google Translate catalog, and Google Translate URL`() {
        assertTrue(LanguageManager.isValidCode("SYSTEM"))
        assertTrue(LanguageManager.isValidCode("zh-CN"))
        assertTrue(LanguageManager.isValidCode("om"))
        assertTrue(LanguageManager.isValidCode("ti"))
        assertTrue(LanguageManager.isValidCode("so"))
        assertTrue(LanguageManager.isValidCode("aa"))
        assertFalse(LanguageManager.isValidCode("invalid code!"))
        assertEquals("SYSTEM", LanguageManager.sanitizeCode("bad code"))

        val translatorLangs = LanguageManager.translatorLanguages
        val ethiopianCodes = translatorLangs
            .filter { it.group == "Ethiopian" }
            .map { it.code }
        assertTrue(ethiopianCodes.containsAll(listOf("am", "om", "ti", "so", "aa")))
        assertTrue(translatorLangs.size >= 200)

        val allCodes = translatorLangs.map { it.code }.toSet()
        assertTrue(allCodes.containsAll(listOf("auto", "en", "zh-CN", "zh-TW", "yue", "zu", "qu", "mi", "haw", "sa", "yua")))

        val gtUrl = LanguageManager.buildGoogleTranslateUrl("en", "om", "Hello math")
        assertTrue(gtUrl.startsWith("https://translate.google.com/"))
        assertTrue(gtUrl.contains("sl=en"))
        assertTrue(gtUrl.contains("tl=om"))

        val profileMap = UserProfile(
            userId = "uid_1",
            displayName = "Test User",
            appearanceMode = "DARK",
            defaultCurrency = "usd",
            angleUnit = "DEG",
            languageCode = "om"
        ).toCreateMap()
        assertEquals("USD", profileMap["defaultCurrency"])
        assertEquals("om", profileMap["languageCode"])
    }

    @Test
    fun `offline database stores calculations and translation cache`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            db.localCalculationDao().insert(
                LocalCalculationEntity(
                    id = "calc_1",
                    category = "CALCULATOR",
                    toolId = "scientific",
                    toolName = "Calculator",
                    expression = "12 × 12",
                    result = "144"
                )
            )
            val savedCalcs = db.localCalculationDao().observeAll().first()
            assertEquals(1, savedCalcs.size)
            assertEquals("144", savedCalcs.first().result)

            db.translationCacheDao().insert(
                TranslationCacheEntity(
                    sourceLangCode = "en",
                    targetLangCode = "om",
                    sourceLangName = "English",
                    targetLangName = "Afaan Oromo",
                    sourceText = "Thank you",
                    translatedText = "Galatoomi"
                )
            )
            val cached = db.translationCacheDao().findCached("en", "om", "thank you")
            assertNotNull(cached)
            assertEquals("Galatoomi", cached?.translatedText)
            assertTrue(OfflineCatalog.formulas.isNotEmpty())
            assertTrue(OfflineCatalog.offlinePhrases.isNotEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `notification channels and daily reminder preference work`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NotificationHelper.ensureChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            assertNotNull(nm.getNotificationChannel(NotificationHelper.CHANNEL_REMINDERS))
            assertNotNull(nm.getNotificationChannel(NotificationHelper.CHANNEL_AI_ALERTS))
        }
        NotificationHelper.setDailyReminderEnabled(context, true)
        assertTrue(NotificationHelper.isDailyReminderEnabled(context))
        NotificationHelper.setDailyReminderEnabled(context, false)
        assertFalse(NotificationHelper.isDailyReminderEnabled(context))
    }

    @Test
    fun `ai error formatter unwraps exception causes cleanly`() {
        val dnsErr = RuntimeException(
            "Something unexpected happened.",
            UnknownHostException("Unable to resolve host")
        )
        assertTrue(WorldtechAiService.formatUserErrorMessage(dnsErr).contains("internet connection"))

        val timeoutErr = RuntimeException(
            "Something unexpected happened.",
            SocketTimeoutException("Read timed out")
        )
        assertTrue(WorldtechAiService.formatUserErrorMessage(timeoutErr).contains("timed out"))

        val ioErr = RuntimeException(
            "Something unexpected happened.",
            IOException("Connection reset")
        )
        assertTrue(WorldtechAiService.formatUserErrorMessage(ioErr).contains("Connection reset"))

        val appCheckErr = IllegalStateException("HTTP 403 App check token rejected")
        assertTrue(WorldtechAiService.formatUserErrorMessage(appCheckErr).contains("App verification"))
        assertFalse(WorldtechAiService.isTransientAiFailure(appCheckErr))

        val overloadErr = RuntimeException("Gemini Developer API is overloaded. Please try again later.")
        assertTrue(WorldtechAiService.isTransientAiFailure(overloadErr))
        assertTrue(WorldtechAiService.formatUserErrorMessage(overloadErr).contains("temporarily busy", ignoreCase = true))

        val unexpectedStreamErr = RuntimeException("Something unexpected happened.")
        assertTrue(
            WorldtechAiService.formatUserErrorMessage(unexpectedStreamErr)
                .contains("stream was interrupted unexpectedly", ignoreCase = true)
        )
    }

    @Test
    fun `safe url launcher rejects unsafe schemes and embedded credentials`() {
        assertNull(com.worldtech.util.SafeUrlLauncher.parseSafeWebUri("javascript:alert(1)"))
        assertNull(com.worldtech.util.SafeUrlLauncher.parseSafeWebUri("file:///data/data/app/db"))
        assertNull(com.worldtech.util.SafeUrlLauncher.parseSafeWebUri("data:text/html,<script>alert(1)</script>"))
        assertNull(com.worldtech.util.SafeUrlLauncher.parseSafeWebUri("https://user:pass@example.com/"))
        assertNull(com.worldtech.util.SafeUrlLauncher.parseSafeWebUri("http://example.com/", httpsOnly = true))
        assertNotNull(com.worldtech.util.SafeUrlLauncher.parseSafeWebUri("https://t.me/world_technologie", httpsOnly = true))
    }

    @Test
    fun `offline 1-day AI trial persists across instances and requires email login after 24 hours`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("world_tech_ai_trial", Context.MODE_PRIVATE).edit().clear().commit()

        var fakeNow = 1_700_000_000_000L
        val manager1 = OfflineTrialManager(context) { fakeNow }

        val unstarted = manager1.getStatus(isSignedIn = false, startIfUnstarted = false)
        assertFalse(unstarted.hasStarted)
        assertFalse(unstarted.isExpired)
        assertFalse(unstarted.isOfflineGateBlocked)

        val started = manager1.getStatus(isSignedIn = false, startIfUnstarted = true)
        assertTrue(started.hasStarted)
        assertFalse(started.isExpired)
        assertEquals(OfflineTrialManager.TRIAL_DURATION_MS, started.remainingMs)

        // Advance 23 hours: still active across new instance
        fakeNow += 23L * 60L * 60L * 1000L
        val manager2 = OfflineTrialManager(context) { fakeNow }
        val almostDone = manager2.getStatus(isSignedIn = false, startIfUnstarted = false)
        assertFalse(almostDone.isExpired)
        assertFalse(almostDone.isOfflineGateBlocked)
        assertEquals("1h 0m", almostDone.formattedRemaining())

        // Advance past 24 hours: expired & requires email login
        fakeNow += 2L * 60L * 60L * 1000L
        val expired = manager2.getStatus(isSignedIn = false, startIfUnstarted = true)
        assertTrue(expired.isExpired)
        assertTrue(expired.isOfflineGateBlocked)
        assertEquals(0L, expired.remainingMs)

        // Signed-in user with email bypasses 1-day limit
        val signedIn = manager2.getStatus(isSignedIn = true, userEmail = "user@example.com")
        assertTrue(signedIn.isSignedIn)
        assertFalse(signedIn.isExpired)
        assertFalse(signedIn.isOfflineGateBlocked)
        assertEquals("Unlimited", signedIn.formattedRemaining())
    }

    @Test
    fun `offline AI solver solves equations, scientific math, percentages, conversions, and finance`() {
        val quad = OfflineAiSolver.solve("Solve 3x^2 - 12x + 9 = 0 step by step")
        assertTrue(quad.solvedDirectly)
        assertTrue(quad.answer.contains("3") && quad.answer.contains("1"))

        val linear = OfflineAiSolver.solve("2x + 6 = 14")
        assertTrue(linear.solvedDirectly)
        assertTrue(linear.answer.contains("= 4"))

        val expr = OfflineAiSolver.solve("sqrt(144) + 5 * 4", mode = AiReasoningMode.DEEP_THINKING)
        assertTrue(expr.solvedDirectly)
        assertTrue(expr.answer.contains("32"))
        assertTrue(expr.answer.contains("Verification"))

        val pct = OfflineAiSolver.solve("15% of 200")
        assertTrue(pct.solvedDirectly)
        assertTrue(pct.answer.contains("30"))

        val conv = OfflineAiSolver.solve("convert 100 km to miles")
        assertTrue(conv.solvedDirectly)
        assertTrue(conv.answer.contains("62.137"))

        val loan = OfflineAiSolver.solve("loan 250000 at 6% for 30 years")
        assertTrue(loan.solvedDirectly)
        assertTrue(loan.answer.contains("Monthly Payment"))
    }

    @Test
    fun `hybrid AI router classifies intents, enforces safe thinking levels, and injects memory`() {
        assertEquals(
            AiTaskIntent.WEB_RESEARCH,
            AiModelRouter.classifyIntent("What is the latest battery news today?", AiReasoningMode.QUICK_ANSWER, false)
        )
        assertEquals(
            AiTaskIntent.CODING_STEM,
            AiModelRouter.classifyIntent("Write a Kotlin binary search function", AiReasoningMode.EXPERT_MODE, false)
        )
        assertEquals(
            AiTaskIntent.MATH_FINANCE,
            AiModelRouter.classifyIntent("Solve integral of x^2", AiReasoningMode.DEEP_THINKING, false)
        )
        assertEquals(
            AiTaskIntent.MULTIMODAL_DOC,
            AiModelRouter.classifyIntent("Summarize this file", AiReasoningMode.QUICK_ANSWER, true)
        )

        // ThinkingLevel.MINIMAL must map to LOW on non-Flash-Lite models
        assertEquals(ThinkingLevel.MINIMAL, AiModelRouter.safeThinkingLevel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL))
        assertEquals(ThinkingLevel.LOW, AiModelRouter.safeThinkingLevel("gemini-4-hydrogen", ThinkingLevel.MINIMAL))
        assertEquals(ThinkingLevel.LOW, AiModelRouter.safeThinkingLevel("gemini-3.8-flash", ThinkingLevel.MINIMAL))
        assertEquals(ThinkingLevel.LOW, AiModelRouter.safeThinkingLevel("gemini-4-argon", ThinkingLevel.MINIMAL))

        val autoResearchPlan = AiModelRouter.buildRoutePlan(
            prompt = "Current global inflation data",
            mode = AiReasoningMode.DEEP_RESEARCH,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.AUTO),
            hasAttachments = false
        )
        assertEquals(AiTaskIntent.WEB_RESEARCH, autoResearchPlan.intent)
        assertFalse(autoResearchPlan.primary.enableCodeExecution)
        assertTrue(autoResearchPlan.fallbackChain.isNotEmpty())

        val quickMathPlan = AiModelRouter.buildRoutePlan(
            prompt = "Solve electric current I = V / R for 12V and unit price 45",
            mode = AiReasoningMode.QUICK_ANSWER,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.AUTO),
            hasAttachments = false
        )
        assertEquals("gemini-3.5-flash-lite", quickMathPlan.primary.modelId)
        assertEquals(ThinkingLevel.MINIMAL, quickMathPlan.primary.thinkingLevel)

        val expertCodePlan = AiModelRouter.buildRoutePlan(
            prompt = "Write a Kotlin binary search function",
            mode = AiReasoningMode.EXPERT_MODE,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.AUTO),
            hasAttachments = false
        )
        assertFalse(expertCodePlan.primary.enableCodeExecution)

        val expertPlan = AiModelRouter.buildRoutePlan(
            prompt = "Compute eigenvalues of matrix",
            mode = AiReasoningMode.EXPERT_MODE,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.GEMINI_4_HYDROGEN),
            hasAttachments = false
        )
        assertEquals("gemini-4-hydrogen", expertPlan.primary.modelId)
        assertTrue(expertPlan.primary.enableCodeExecution)

        val sysPrompt = AiModelRouter.buildSystemInstruction(
            mode = AiReasoningMode.DEEP_THINKING,
            personalization = AiPersonalizationConfig(
                responseLength = AiResponseLength.DETAILED,
                responseStyle = AiResponseStyle.TUTOR,
                memoryEnabled = true,
                memoryNotes = listOf("Explain math in Amharic and English")
            ),
            intent = AiTaskIntent.MATH_FINANCE
        )
        val sysText = sysPrompt.parts.filterIsInstance<TextPart>().joinToString { it.text }
        assertTrue(sysText.contains("ANTI-HALLUCINATION"))
        assertTrue(sysText.contains("Explain math in Amharic and English"))
    }

    @Test
    fun `document text extractor parses docx, xlsx, text, and ignores corrupt archives`() {
        val docxOut = ByteArrayOutputStream()
        ZipOutputStream(docxOut).use { zos ->
            zos.putNextEntry(ZipEntry("word/document.xml"))
            zos.write(
                """
                <w:document><w:body>
                  <w:p><w:r><w:t>Quadratic Equation Review</w:t></w:r></w:p>
                  <w:p><w:r><w:t>Find roots of x^2 - 5x + 6 = 0</w:t></w:r></w:p>
                </w:body></w:document>
                """.trimIndent().toByteArray(StandardCharsets.UTF_8)
            )
            zos.closeEntry()
        }
        val docxText = DocumentTextExtractor.extractText(
            displayName = "homework.docx",
            mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            bytes = docxOut.toByteArray()
        )
        assertNotNull(docxText)
        assertTrue(docxText!!.contains("Quadratic Equation Review"))
        assertTrue(docxText.contains("x^2 - 5x + 6 = 0"))

        val xlsxOut = ByteArrayOutputStream()
        ZipOutputStream(xlsxOut).use { zos ->
            zos.putNextEntry(ZipEntry("xl/sharedStrings.xml"))
            zos.write(
                """<sst><si><t>Revenue</t></si><si><t>Profit</t></si></sst>"""
                    .toByteArray(StandardCharsets.UTF_8)
            )
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            zos.write(
                """
                <worksheet><sheetData>
                  <row><c t="s"><v>0</v></c><c t="s"><v>1</v></c></row>
                  <row><c><v>1200</v></c><c><v>450</v></c></row>
                </sheetData></worksheet>
                """.trimIndent().toByteArray(StandardCharsets.UTF_8)
            )
            zos.closeEntry()
        }
        val xlsxText = DocumentTextExtractor.extractText(
            displayName = "budget.xlsx",
            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            bytes = xlsxOut.toByteArray()
        )
        assertNotNull(xlsxText)
        assertTrue(xlsxText!!.contains("Revenue\tProfit"))
        assertTrue(xlsxText.contains("1200\t450"))

        assertNull(DocumentTextExtractor.extractText("broken.docx", "application/octet-stream", byteArrayOf(1, 2, 3)))
    }

    @Test
    fun `response verifier catches arithmetic mistakes, markdown splits fenced code, and speech strips markdown`() {
        val warn = AiResponseParser.buildLocalVerificationNote(
            userPrompt = "Verify my invoice arithmetic",
            aiResponseText = "Step 1: 12 * 8 = 99 which gives the subtotal."
        )
        assertNotNull(warn)
        assertTrue(warn!!.contains("warning", ignoreCase = true))
        assertTrue(warn.contains("96"))

        val ok = AiResponseParser.buildLocalVerificationNote(
            userPrompt = "Verify my invoice arithmetic",
            aiResponseText = "Step 1: 12 * 8 = 96 which gives the subtotal."
        )
        assertNotNull(ok)
        assertTrue(ok!!.contains("passed", ignoreCase = true))

        val segments = AiMarkdownParser.splitSegments(
            """
            # Title
            Intro text
            $$\frac{3x^2 - 12x + 9}{3} = \frac{0}{3}$$
            --
            1. ${'$'}x - 1 = 0 \implies x = 1${'$'}
            ```kotlin
            fun sum(a: Int, b: Int) = a + b
            ```
            Done.
            """.trimIndent()
        )
        assertTrue(segments[0] is MarkdownSegment.TextBlock)
        assertTrue(segments[1] is MarkdownSegment.EquationBlock)
        assertEquals(MarkdownSegment.Divider, segments[2])
        assertTrue(segments[3] is MarkdownSegment.TextBlock)
        val codeBlock = segments[4] as MarkdownSegment.CodeBlock
        assertEquals("kotlin", codeBlock.language)
        assertTrue(codeBlock.code.contains("fun sum"))

        val formattedEq = com.worldtech.ui.screens.AiMathFormatter.stripMathDelimitersToPlainText(
            """
            Solve ${'$'}3x^2 - 12x + 9 = 0${'$'} where ${'$'}(-1) \times (-3) = 3${'$'},
            ${'$'}${'$'}\frac{3x^2 - 12x + 9}{3} = \frac{0}{3}${'$'}${'$'},
            1. ${'$'}x - 1 = 0 \implies x = 1${'$'}, set ${'$'}\{1, 3\}${'$'}.
            Compare ${'$'}250,000 mortgage and ${'$'}1,200 monthly payment.
            """.trimIndent()
        )
        assertFalse(formattedEq.contains("\\frac"))
        assertFalse(formattedEq.contains("\\times"))
        assertFalse(formattedEq.contains("\\implies"))
        assertTrue(formattedEq.contains("3x² - 12x + 9 = 0"))
        assertTrue(formattedEq.contains("(-1) × (-3) = 3"))
        assertTrue(formattedEq.contains("(3x² - 12x + 9) / 3 = 0 / 3"))
        assertTrue(formattedEq.contains("x - 1 = 0 ⇒ x = 1"))
        assertTrue(formattedEq.contains("{1, 3}"))
        assertTrue(formattedEq.contains("${'$'}250,000 mortgage and ${'$'}1,200"))

        val spoken = VoiceAssistantController.stripMarkdownForSpeech(
            "## Answer\n**Result**: ${'$'}x - 1 = 0 \\implies x = 1${'$'}\n```python\nprint(42)\n```"
        )
        assertFalse(spoken.contains("**"))
        assertFalse(spoken.contains("${'$'}"))
        assertFalse(spoken.contains("print(42)"))
        assertTrue(spoken.contains("Answer"))
        assertTrue(spoken.contains("x - 1 = 0 ⇒ x = 1"))

        val chips = com.worldtech.ui.screens.extractSearchSuggestionChips(
            """
            <div class="container">
              <a class="chip" href="https://vertexaisearch.cloud.google.com/grounding?q=1">Quadratic &amp; roots</a>
              <a class="chip" href="javascript:alert(1)">Bad link</a>
              <a class="chip" href="https://www.google.com/search?q=2">Algebra guide</a>
            </div>
            """.trimIndent()
        )
        assertEquals(2, chips.size)
        assertEquals("Quadratic & roots" to "https://vertexaisearch.cloud.google.com/grounding?q=1", chips[0])
        assertEquals("Algebra guide" to "https://www.google.com/search?q=2", chips[1])
    }

    @Test
    fun `room v2 ai chat dao manages multi-conversations, messages, regeneration truncation, and memory`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val dao = db.aiChatDao()
            dao.upsertConversation(
                AiConversationEntity(
                    id = "conv_1",
                    userId = "user_a",
                    title = "Calculus Session",
                    modeName = AiReasoningMode.DEEP_THINKING.name
                )
            )
            dao.upsertMessage(
                AiMessageEntity(
                    id = "m1",
                    conversationId = "conv_1",
                    userId = "user_a",
                    role = "user",
                    text = "Derivative of x^2?",
                    createdAtMillis = 1000L
                )
            )
            dao.upsertMessage(
                AiMessageEntity(
                    id = "m2",
                    conversationId = "conv_1",
                    userId = "user_a",
                    role = "model",
                    text = "2x",
                    createdAtMillis = 2000L
                )
            )

            assertEquals(1, dao.observeConversations("user_a").first().size)
            assertEquals(2, dao.observeMessages("conv_1").first().size)

            dao.renameConversation("conv_1", "Calculus Notes", 3000L)
            assertEquals("Calculus Notes", dao.getConversation("conv_1")?.title)

            dao.markMessageSaved("m2")
            assertTrue(dao.observeMessages("conv_1").first().last().savedToHistory)

            // Truncate from m2 forward (used for regenerate/edit)
            dao.deleteMessagesFrom("conv_1", 2000L)
            assertEquals(1, dao.observeMessages("conv_1").first().size)

            dao.upsertPreferences(
                AiPreferencesEntity(
                    userId = "user_a",
                    modelChoiceName = AiModelChoice.GEMINI_4_HYDROGEN.name,
                    defaultModeName = AiReasoningMode.EXPERT_MODE.name,
                    responseLengthName = AiResponseLength.DETAILED.name,
                    responseStyleName = AiResponseStyle.TECHNICAL.name,
                    memoryEnabled = true,
                    autoVerifyMath = true,
                    ttsAutoSpeak = true,
                    memoryNotesJson = AiJsonCodec.encodeStringList(listOf("Prefer Kotlin examples"))
                )
            )
            val loadedCfg = dao.observePreferences("user_a").first()?.toConfig()
            assertNotNull(loadedCfg)
            assertEquals(AiModelChoice.GEMINI_4_HYDROGEN, loadedCfg?.modelChoice)
            assertEquals(listOf("Prefer Kotlin examples"), loadedCfg?.memoryNotes)
            assertTrue(loadedCfg?.ttsAutoSpeak == true)

            dao.deleteMessagesForConversation("conv_1")
            dao.deleteConversation("conv_1")
            assertTrue(dao.observeConversations("user_a").first().isEmpty())
        } finally {
            db.close()
        }
    }
}
