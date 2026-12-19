package com.worldtech.domain.offline

import androidx.annotation.StringRes
import com.worldtech.R

data class FormulaEntry(
    val topic: String,
    val title: String,
    val formula: String,
    val explanation: String,
    @StringRes val topicRes: Int = 0,
    @StringRes val titleRes: Int = 0,
    @StringRes val explanationRes: Int = 0
)

data class OfflinePhraseEntry(
    val concept: String,
    val english: String,
    val amharic: String,
    val oromo: String,
    val tigrinya: String,
    val somali: String,
    val afar: String,
    val arabic: String,
    val french: String,
    val spanish: String
) {
    fun textFor(langCode: String): String = when (langCode) {
        "am" -> amharic
        "om" -> oromo
        "ti" -> tigrinya
        "so" -> somali
        "aa" -> afar
        "ar" -> arabic
        "fr" -> french
        "es" -> spanish
        else -> english
    }
}

object OfflineCatalog {
    val formulas: List<FormulaEntry> = listOf(
        FormulaEntry(
            topic = "Algebra",
            title = "Quadratic Formula",
            formula = "x = (-b ± √(b² - 4ac)) / (2a)",
            explanation = "Solves ax² + bx + c = 0 where a ≠ 0. Discriminant Δ = b² - 4ac.",
            topicRes = R.string.formula_topic_algebra,
            titleRes = R.string.formula_title_1,
            explanationRes = R.string.formula_expl_1
        ),
        FormulaEntry(
            topic = "Algebra",
            title = "Logarithm Laws",
            formula = "log(ab) = log(a) + log(b)  |  log_b(x) = ln(x) / ln(b)",
            explanation = "Change of base allows computing any base logarithm using ln or log10.",
            topicRes = R.string.formula_topic_algebra,
            titleRes = R.string.formula_title_2,
            explanationRes = R.string.formula_expl_2
        ),
        FormulaEntry(
            topic = "Geometry",
            title = "Pythagorean Theorem",
            formula = "a² + b² = c²",
            explanation = "Relates legs a, b and hypotenuse c of a right triangle.",
            topicRes = R.string.formula_topic_geometry,
            titleRes = R.string.formula_title_3,
            explanationRes = R.string.formula_expl_3
        ),
        FormulaEntry(
            topic = "Geometry",
            title = "Circle & Sphere",
            formula = "A = πr²  |  C = 2πr  |  V_sphere = (4/3)πr³",
            explanation = "Area, circumference, and sphere volume from radius r.",
            topicRes = R.string.formula_topic_geometry,
            titleRes = R.string.formula_title_4,
            explanationRes = R.string.formula_expl_4
        ),
        FormulaEntry(
            topic = "Geometry",
            title = "Cylinder & Cone",
            formula = "V_cyl = πr²h  |  V_cone = (1/3)πr²h",
            explanation = "Volume formulas for circular cylinders and cones.",
            topicRes = R.string.formula_topic_geometry,
            titleRes = R.string.formula_title_5,
            explanationRes = R.string.formula_expl_5
        ),
        FormulaEntry(
            topic = "Trigonometry",
            title = "Pythagorean Identity",
            formula = "sin²θ + cos²θ = 1  |  tan θ = sin θ / cos θ",
            explanation = "Fundamental trigonometric identity true for all angles θ.",
            topicRes = R.string.formula_topic_trig,
            titleRes = R.string.formula_title_6,
            explanationRes = R.string.formula_expl_6
        ),
        FormulaEntry(
            topic = "Trigonometry",
            title = "Law of Cosines",
            formula = "c² = a² + b² - 2ab cos(C)",
            explanation = "Finds side c in any triangle given sides a, b and included angle C.",
            topicRes = R.string.formula_topic_trig,
            titleRes = R.string.formula_title_7,
            explanationRes = R.string.formula_expl_7
        ),
        FormulaEntry(
            topic = "Finance",
            title = "Compound Interest",
            formula = "A = P(1 + r/n)^(nt)",
            explanation = "Principal P, annual rate r, compounds n times/year for t years.",
            topicRes = R.string.formula_topic_finance,
            titleRes = R.string.formula_title_8,
            explanationRes = R.string.formula_expl_8
        ),
        FormulaEntry(
            topic = "Finance",
            title = "Monthly Loan Payment",
            formula = "M = P · [i(1+i)^n] / [(1+i)^n - 1]",
            explanation = "Monthly rate i = r/12 over n total monthly payments.",
            topicRes = R.string.formula_topic_finance,
            titleRes = R.string.formula_title_9,
            explanationRes = R.string.formula_expl_9
        ),
        FormulaEntry(
            topic = "Physics",
            title = "Kinematics",
            formula = "v = u + at  |  s = ut + ½at²  |  v² = u² + 2as",
            explanation = "Constant acceleration motion with initial velocity u and displacement s.",
            topicRes = R.string.formula_topic_physics,
            titleRes = R.string.formula_title_10,
            explanationRes = R.string.formula_expl_10
        ),
        FormulaEntry(
            topic = "Physics",
            title = "Ohm's Law & Power",
            formula = "V = I·R  |  P = V·I = I²R",
            explanation = "Voltage V, current I, resistance R, and electrical power P.",
            topicRes = R.string.formula_topic_physics,
            titleRes = R.string.formula_title_11,
            explanationRes = R.string.formula_expl_11
        )
    )

    val offlinePhrases: List<OfflinePhraseEntry> = listOf(
        OfflinePhraseEntry(
            concept = "Greeting",
            english = "Hello, how are you?",
            amharic = "ሰላም፣ እንዴት ነህ/ነሽ?",
            oromo = "Akkam, nagaadhaa?",
            tigrinya = "ሰላም፣ ከመይ ኣለኻ/ኺ?",
            somali = "Salaam, sidee tahay?",
            afar = "Assalaamu qaleykum, nagay maay?",
            arabic = "مرحباً، كيف حالك؟",
            french = "Bonjour, comment allez-vous ?",
            spanish = "Hola, ¿cómo estás?"
        ),
        OfflinePhraseEntry(
            concept = "Thank you",
            english = "Thank you very much",
            amharic = "በጣም አመሰግናለሁ",
            oromo = "Baay'ee galatoomi",
            tigrinya = "ብጣዕሚ የቐንየለይ",
            somali = "Aad baad u mahadsan tahay",
            afar = "Kaxxa gadda gey",
            arabic = "شكراً جزيلاً",
            french = "Merci beaucoup",
            spanish = "Muchas gracias"
        ),
        OfflinePhraseEntry(
            concept = "Calculate total",
            english = "Please calculate the total amount",
            amharic = "እባክዎን ጠቅላላውን መጠን ያስሉ",
            oromo = "Maaloo ida'ama waliigalaa herregi",
            tigrinya = "በጃኹም ጠቕላላ ድምር ሕሰቡ",
            somali = "Fadlan xisaabi wadarta guud",
            afar = "Kulli maallaqa hisaab ab",
            arabic = "من فضلك احسب المبلغ الإجمالي",
            french = "Veuillez calculer le montant total",
            spanish = "Por favor calcula el monto total"
        ),
        OfflinePhraseEntry(
            concept = "Solve equation",
            english = "Solve this equation step by step",
            amharic = "ይህን እኩልታ ደረጃ በደረጃ ፍታ",
            oromo = "Walqixxummaa kana sadarkaa sadarkaan furi",
            tigrinya = "ነዚ ማዕረነት ስጉምቲ ብስጉምቲ ፍታሕ",
            somali = "Xalli isla'egtan tallaabo tallaabo",
            afar = "Aki massoyso maaqo-maaqoh furi",
            arabic = "حل هذه المعادلة خطوة بخطوة",
            french = "Résous cette équation étape par étape",
            spanish = "Resuelve esta ecuación paso a paso"
        ),
        OfflinePhraseEntry(
            concept = "Interest & Loan",
            english = "What is the monthly loan payment?",
            amharic = "ወርሃዊ የብድር ክፍያው ስንት ነው?",
            oromo = "Kaffaltiin liqii ji'aa meeqa?",
            tigrinya = "ወርሓዊ ክፍሊት ልቃሕ ክንደይ እዩ?",
            somali = "Waa imisa bixinta daynta bishii?",
            afar = "Alsi deynih meqla maagoo?",
            arabic = "كم يبلغ القسط الشهري للقرض؟",
            french = "Quel est le paiement mensuel du prêt ?",
            spanish = "¿Cuál es el pago mensual del préstamo?"
        ),
        OfflinePhraseEntry(
            concept = "Unit conversion",
            english = "Convert kilometers to miles",
            amharic = "ኪሎሜትርን ወደ ማይል ቀይር",
            oromo = "Kiiloomeetira gara maayilitti jijjiiri",
            tigrinya = "ኪሎሜተር ናብ ማይል ቀይር",
            somali = "U beddel kiiloomitir ilaa mayl",
            afar = "Kiiloomeetir maayilih baddal",
            arabic = "حوّل الكيلومترات إلى أميال",
            french = "Convertir des kilomètres en miles",
            spanish = "Convertir kilómetros a millas"
        )
    )
}
