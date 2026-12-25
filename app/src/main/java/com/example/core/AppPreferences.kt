package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.trustMeterDataStore: DataStore<Preferences> by preferencesDataStore(name = "trustmeter_prefs")

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class LanguagePref(
    val label: String,
    val nativeShort: String,
    val bcp47: String,
    val aiPromptInstruction: String
) {
    HINGLISH(
        "Hinglish (Hindi + English)",
        "Hinglish",
        "en-IN",
        "Reply in natural, friendly Hinglish (Hindi written in Roman script mixed with simple English)."
    ),
    HINDI(
        "हिंदी (Hindi)",
        "हिंदी",
        "hi-IN",
        "Reply in clear, simple Hindi using Devanagari script."
    ),
    ENGLISH(
        "English (India)",
        "English",
        "en-IN",
        "Reply in clear, simple Indian English."
    ),
    BENGALI(
        "বাংলা (Bengali)",
        "বাংলা",
        "bn-IN",
        "Reply in clear, natural Bengali (বাংলা) script."
    ),
    MARATHI(
        "मराठी (Marathi)",
        "मराठी",
        "mr-IN",
        "Reply in clear, natural Marathi (मराठी) script."
    ),
    TELUGU(
        "తెలుగు (Telugu)",
        "తెలుగు",
        "te-IN",
        "Reply in clear, natural Telugu (తెలుగు) script."
    ),
    TAMIL(
        "தமிழ் (Tamil)",
        "தமிழ்",
        "ta-IN",
        "Reply in clear, natural Tamil (தமிழ்) script."
    ),
    GUJARATI(
        "ગુજરાતી (Gujarati)",
        "ગુજરાતી",
        "gu-IN",
        "Reply in clear, natural Gujarati (ગુજરાતી) script."
    ),
    KANNADA(
        "ಕನ್ನಡ (Kannada)",
        "ಕನ್ನಡ",
        "kn-IN",
        "Reply in clear, natural Kannada (ಕನ್ನಡ) script."
    ),
    MALAYALAM(
        "മലയാളം (Malayalam)",
        "മലയാളം",
        "ml-IN",
        "Reply in clear, natural Malayalam (മലയാളം) script."
    ),
    PUNJABI(
        "ਪੰਜਾਬੀ (Punjabi)",
        "ਪੰਜਾਬੀ",
        "pa-IN",
        "Reply in clear, natural Punjabi (Gurmukhi ਪੰਜਾਬੀ) script."
    ),
    ODIA(
        "ଓଡ଼ିଆ (Odia)",
        "ଓଡ଼ିଆ",
        "or-IN",
        "Reply in clear, natural Odia (ଓଡ଼ିଆ) script."
    ),
    URDU(
        "اردو (Urdu)",
        "اردو",
        "ur-IN",
        "Reply in clear, natural Urdu (اردو) script."
    );

    fun toLocale(): Locale = Locale.forLanguageTag(bcp47)
}

data class UiCopy(
    val navReels: String,
    val navProducts: String,
    val navCreate: String,
    val navSolutions: String,
    val navMechanics: String,
    val yourStatus: String,
    val productStatusTitle: String,
    val askAi: String,
    val benefits: String,
    val problems: String,
    val solutions: String,
    val searchHint: String
)

fun localizedCopy(pref: LanguagePref): UiCopy = when (pref) {
    LanguagePref.HINDI -> UiCopy(
        "रील्स", "प्रोडक्ट्स", "बनाएं", "उपाय", "मैकेनिक",
        "आपका स्टेटस", "प्रोडक्ट स्टेटस (24 घंटे)", "AI से पूछें",
        "फायदे", "दिक्कतें", "उपाय", "प्रोडक्ट खोजें (आवाज़ या टेक्स्ट)..."
    )
    LanguagePref.BENGALI -> UiCopy(
        "রিলস", "প্রোডাক্ট", "তৈরি", "সমাধান", "মেকানিক",
        "আপনার স্ট্যাটাস", "প্রোডাক্ট স্ট্যাটাস", "AI কে জিজ্ঞেস করুন",
        "সুবিধা", "সমস্যা", "সমাধান", "প্রোডাক্ট খুঁজুন..."
    )
    LanguagePref.MARATHI -> UiCopy(
        "रील्स", "प्रॉडक्ट्स", "तयार", "उपाय", "मेकॅनिक",
        "तुमचे स्टेटस", "प्रॉडक्ट स्टेटस", "AI ला विचारा",
        "फायदे", "अडचणी", "उपाय", "प्रॉडक्ट शोधा..."
    )
    LanguagePref.TELUGU -> UiCopy(
        "రీల్స్", "ప్రొడక్ట్స్", "చేర్చు", "పరిష్కారం", "మెకానిక్",
        "మీ స్టేటస్", "ప్రొడక్ట్ స్టేటస్", "AI ని అడగండి",
        "లాభాలు", "సమస్యలు", "పరిష్కారాలు", "ప్రొడక్ట్ వెతకండి..."
    )
    LanguagePref.TAMIL -> UiCopy(
        "ரீல்ஸ்", "பொருட்கள்", "சேர்", "தீர்வு", "மெக்கானிக்",
        "உங்கள் நிலை", "தயாரிப்பு நிலை", "AI-ஐ கேளுங்கள்",
        "நன்மைகள்", "பிரச்சனைகள்", "தீர்வுகள்", "பொருட்களைத் தேடுங்கள்..."
    )
    LanguagePref.GUJARATI -> UiCopy(
        "રીલ્સ", "પ્રોડક્ટ્સ", "બનાવો", "ઉકેલ", "મિકેનિક",
        "તમારું સ્ટેટસ", "પ્રોડક્ટ સ્ટેટસ", "AI ને પૂછો",
        "ફાયદા", "સમસ્યાઓ", "ઉકેલ", "પ્રોડક્ટ શોધો..."
    )
    LanguagePref.KANNADA -> UiCopy(
        "ರೀಲ್ಸ್", "ಉತ್ಪನ್ನಗಳು", "ರಚಿಸಿ", "ಪರಿಹಾರ", "ಮೆಕ್ಯಾನಿಕ್",
        "ನಿಮ್ಮ ಸ್ಟೇಟಸ್", "ಉತ್ಪನ್ನ ಸ್ಟೇಟಸ್", "AI ಕೇಳಿ",
        "ಪ್ರಯೋಜನಗಳು", "ಸಮಸ್ಯೆಗಳು", "ಪರಿಹಾರಗಳು", "ಉತ್ಪನ್ನ ಹುಡುಕಿ..."
    )
    LanguagePref.MALAYALAM -> UiCopy(
        "റീൽസ്", "ഉൽപ്പന്നങ്ങൾ", "ചേർക്കുക", "പരിഹാരം", "മെക്കാനിക്",
        "നിങ്ങളുടെ സ്റ്റാറ്റസ്", "ഉൽപ്പന്ന സ്റ്റാറ്റസ്", "AI ചോദിക്കൂ",
        "ഗുണങ്ങൾ", "പ്രശ്നങ്ങൾ", "പരിഹാരങ്ങൾ", "ഉൽപ്പന്നം തിരയുക..."
    )
    LanguagePref.PUNJABI -> UiCopy(
        "ਰੀਲਜ਼", "ਉਤਪਾਦ", "ਬਣਾਓ", "ਹੱਲ", "ਮਕੈਨਿਕ",
        "ਤੁਹਾਡਾ ਸਟੇਟਸ", "ਉਤਪਾਦ ਸਟੇਟਸ", "AI ਪੁੱਛੋ",
        "ਫਾਇਦੇ", "ਸਮੱਸਿਆਵਾਂ", "ਹੱਲ", "ਉਤਪਾਦ ਲੱਭੋ..."
    )
    LanguagePref.ODIA -> UiCopy(
        "ରିଲ୍ସ", "ପ୍ରଡକ୍ଟ", "ତିଆରି", "ସମାଧାନ", "ମେକାନିକ୍",
        "ଆପଣଙ୍କ ଷ୍ଟାଟସ୍", "ପ୍ରଡକ୍ଟ ଷ୍ଟାଟସ୍", "AI ପଚାରନ୍ତୁ",
        "ଲାଭ", "ସମସ୍ୟା", "ସମାଧାନ", "ପ୍ରଡକ୍ଟ ଖୋଜନ୍ତୁ..."
    )
    LanguagePref.URDU -> UiCopy(
        "ریلز", "پروڈکٹس", "بنائیں", "حل", "مکینک",
        "آپ کا اسٹیٹس", "پروڈکٹ اسٹیٹس", "AI سے پوچھیں",
        "فوائد", "مسائل", "حل", "پروڈکٹ تلاش کریں..."
    )
    LanguagePref.HINGLISH -> UiCopy(
        "Reels", "Products", "Create", "Solutions", "Mechanics",
        "Your Status", "Product Status (24h)", "Ask AI",
        "Benefits (फायदे)", "Problems (दिक्कतें)", "Solutions (उपाय)",
        "Search Indian products (Activa, Phone, Inverter...)"
    )
    LanguagePref.ENGLISH -> UiCopy(
        "Reels", "Products", "Create", "Solutions", "Mechanics",
        "Your Status", "Product Status (24h)", "Ask AI",
        "Benefits", "Problems", "Solutions",
        "Search Indian products (Activa, Phone, Inverter...)"
    )
}

data class LocalPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languagePref: LanguagePref = LanguagePref.HINGLISH,
    val notificationsEnabled: Boolean = true
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_PREF = stringPreferencesKey("language_pref")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
    }

    val prefsFlow: Flow<LocalPrefs> = context.trustMeterDataStore.data.map { prefs ->
        val themeRaw = prefs[Keys.THEME_MODE]
        val langRaw = prefs[Keys.LANGUAGE_PREF]
        LocalPrefs(
            themeMode = enumValues<ThemeMode>().firstOrNull { it.name == themeRaw } ?: ThemeMode.SYSTEM,
            languagePref = enumValues<LanguagePref>().firstOrNull { it.name == langRaw } ?: LanguagePref.HINGLISH,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.trustMeterDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguagePref(lang: LanguagePref) {
        context.trustMeterDataStore.edit { it[Keys.LANGUAGE_PREF] = lang.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.trustMeterDataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }
}
