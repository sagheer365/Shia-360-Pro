package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Single Arabic word token with its exact character span inside a Mushaf plainText block
 * and optional Surah/Ayah metadata for authentic Sheikh Mishary Rashid Alafasy recitation.
 */
data class ArabicWordToken(
    val index: Int,
    val text: String,
    val startOffset: Int,
    val endOffset: Int,
    val surahNumber: Int = 0,
    val ayahNumber: Int = 0,
    val ayahWordIndex: Int = -1,
    val ayahWordCount: Int = 0,
    val hasTrailingPause: Boolean = false
)

/**
 * Live state for inline Arabic word highlighting (without any bottom preview bar).
 */
data class RecitationWindowState(
    val sourceKey: String = "",
    val words: List<ArabicWordToken> = emptyList(),
    val selectedPosInWindow: Int = -1,
    val activePosInWindow: Int = -1,
    val isPlaying: Boolean = false
)

/**
 * Continuous Tajweed-aware Reciter featuring Sheikh Mishary Rashid Alafasy's real voice
 * (with permanent offline caching for Quran) and smooth single-utterance connected Arabic
 * Tajweed synthesis (for offline uncached Quran, Duas, and Ziyarats).
 *
 * Design guarantees:
 * 1. Continuous ("musalsal") recitation — never speaks word-by-word with artificial pauses.
 * 2. Authentic Sheikh Mishary Rashid Alafasy audio for Quran (cached offline per Ayah).
 * 3. Tajweed-aware Arabic phonetic normalization (Hamzat al-Wasl elision, Dagger Alif,
 *    Madda lengthening, Harakaat preservation) for connected offline speech.
 * 4. Zero floating preview bar — only subtle inline golden word tracking directly in the text.
 */
object OfflineMisharyReciter {

    private data class WordTiming(val startMs: Int, val endMs: Int)
    private data class PhraseWordSpan(val posInWindow: Int, val startOffset: Int, val endOffset: Int)

    private val _state = MutableStateFlow(RecitationWindowState())
    val state: StateFlow<RecitationWindowState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val sessionCounter = AtomicInteger(0)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var isTtsReady: Boolean = false

    @Volatile
    private var isTtsInitializing: Boolean = false

    @Volatile
    private var hasArabicTtsVoice: Boolean = false

    @Volatile
    private var selectedVoiceIsConfirmedMale: Boolean = false

    @Volatile
    private var selectedVoiceIsConfirmedFemale: Boolean = false

    @Volatile
    private var audioFocusRequest: AudioFocusRequest? = null

    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null

    @Volatile
    private var onExternalAudioStopCallback: (() -> Unit)? = null

    private var activeRecitationJob: Job? = null
    private var fallbackCadenceJob: Job? = null
    private var pendingInvocation: (() -> Unit)? = null

    private var lastSourceKey: String = ""
    private var lastHitIndex: Int = -1
    private val BISMILLAH_CORE_TOKENS = listOf("بسم", "الله", "الرحمن", "الرحيم")
    private val ARABIC_DIACRITICS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u200C-\\u200F\\u2060]")

    // Measured Tartil recitation cadence (0.67f speed) with lighter, higher-pitched clear male tenor tone
    private const val TARTIL_SPEECH_RATE = 0.67f
    private const val CLEAR_MALE_PITCH = 1.24f
    private const val CLEAR_DEFAULT_PITCH = 1.18f

    // Quranic meta-ornaments & silent marks (preserves Harakaat, Shaddah, Sukoon \u06E1/\u0652, Iqlab \u06E2, Tanween, Madda)
    private val WAQF_PAUSE_MARKS_REGEX = Regex("[\\u06D6\\u06D7\\u06D8\\u06DA]") // ۖ ۗ ۘ ۚ
    private val SILENT_UTHMANI_MARKS_REGEX = Regex("[\\u06D9\\u06DB\\u06DD\\u06DE\\u06E4\\u06E7-\\u06ED\\u06E9\\uFD3E\\uFD3F\\uFFFC\\u2060\\u200E\\u200F\\u0640]")
    private val PURE_NON_LETTER_REGEX = Regex("^[\\s\\p{Punct}\\d٠-٩۰-۹\\u06D6-\\u06ED\\u06DD\\u06DE\\u06E9\\uFD3E\\uFD3F\\uFFFC\\u2060\\u200E\\u200F،؛؟]+$")
    private val HAMZAT_WASL_NOMINAL_KASRA = listOf("ٱبْن", "ٱبْنَت", "ٱثْن", "ٱمْر", "ٱسْم")
    private val INDO_PAK_WASL_PREFIXES = listOf(
        "اِسْتَ", "اِنْك", "اِنْف", "اِنْق", "اِنْص", "اِنْت", "اِنْش", "اِنْه",
        "اِفْتَ", "اِقْتَ", "اِجْتَ", "اِحْتَ", "اِعتَ", "اِتَّ",
        "اِغْفِر", "اِرْحَم", "اِشْفَع", "اِقْضِ", "اِجْعَل", "اِهْدِ", "اِكْفِ",
        "اِعْصِم", "اِحْفَظ", "اِفْتَح", "اِصْرِف", "اِرزُق", "اِرْزُق",
        "اِسْمُ", "اِسْمِ", "اِسْمَ", "اِبْنُ", "اِبْنِ", "اِبْنَ"
    )
    // Only match when an explicit Alif + Lam with explicit Sukoon (الْ) precedes a solar letter
    private val LAM_SHAMSIYYAH_ERRONEOUS_SUKOON_REGEX =
        Regex("(^|[وفبكل][\\u064E\\u0650]?)ا\\u064E?ل\\u0652([تثدذرزسشصضطظلن])\\u0651?")
    private val PROCLITIC_AL_FATHA_REGEX =
        Regex("(^|[وفبكل][\\u064E\\u0650]?)ا\\u064Eل")
    private val VOWEL_BEFORE_SHADDAH_REGEX =
        Regex("([\\u064B-\\u0650])\\u0651")
    private val DUPLICATE_DIACRITIC_REGEX =
        Regex("([\\u064B-\\u0652])\\1+")
    private val DAGGER_ALIF_BEFORE_MAQSURAH_REGEX =
        Regex("\\u064E?\\u0670\\u0653?\\u0649")
    private val STANDING_FATHA_WITH_OR_WITHOUT_FATHA_REGEX =
        Regex("\\u064E?\\u0670\\u0653?")
    private val STANDING_KASRA_REGEX =
        Regex("\\u0650?\\u0656")
    private val INVERTED_DAMMA_REGEX =
        Regex("\\u064F?\\u0657")
    private val UNVOWELED_MEDIAL_NOON_IKHFA_REGEX =
        Regex("([\\u064E\\u064F\\u0650])ن(?=[تثجدذزسشصضطظفقكخغعه])")
    private val DOTLESS_YA_WITH_VOWEL_REGEX = Regex("\\u0649([\\u064B-\\u0655])")
    private val TRAILING_TAA_MARBUTAH_WAQF_REGEX = Regex("ة[\\u064B-\\u0652]*$")
    private val TRAILING_TANWEEN_FATH_ALIF_REGEX = Regex("\\u064B([اى])$")
    private val TRAILING_ALIF_TANWEEN_FATH_REGEX = Regex("ا\\u064B$")
    private val HURUF_MUQATTAAT_MAP = mapOf(
        "الم" to "أَلِفْ لَامْ مِيمْ",
        "المص" to "أَلِفْ لَامْ مِيمْ صَادْ",
        "الر" to "أَلِفْ لَامْ رَا",
        "المر" to "أَلِفْ لَامْ مِيمْ رَا",
        "كهيعص" to "كَافْ هَا يَا عَيْنْ صَادْ",
        "طه" to "طَا هَا",
        "طسم" to "طَا سِينْ مِيمْ",
        "طس" to "طَا سِينْ",
        "يس" to "يَا سِينْ",
        "ص" to "صَادْ",
        "حم" to "حَا مِيمْ",
        "عسق" to "عَيْنْ سِينْ قَافْ",
        "ق" to "قَافْ",
        "ن" to "نُونْ"
    )

    fun registerExternalAudioStopper(stopper: () -> Unit) {
        onExternalAudioStopCallback = stopper
    }

    /**
     * Tokenizes Mushaf/Dua/Ziyarat Arabic text into genuine Arabic words while skipping embedded oval
     * Ayah/Dua marker placeholders (`\uFFFC`), standalone waqf marks, and digits, and recording
     * `hasTrailingPause = true` whenever a word is followed by a comma, period, semicolon, question mark,
     * newline, or Quranic Waqf sign so clause separation (Waqf) vs word joining (Wasl) is exact.
     */
    fun tokenizeArabicWords(plainText: String): List<ArabicWordToken> {
        if (plainText.isEmpty()) return emptyList()
        val rawTokens = ArrayList<ArabicWordToken>(32)
        var start = -1
        var wordIdx = 0

        fun flush(endIdx: Int) {
            if (start < 0 || endIdx <= start) {
                start = -1
                return
            }
            var s = start
            var e = endIdx
            while (s < e && isSkippableBoundaryChar(plainText[s])) s++
            while (e > s && isSkippableBoundaryChar(plainText[e - 1])) e--

            if (e > s) {
                val raw = plainText.substring(s, e)
                val hasArabicLetter = raw.any { isArabicCoreLetter(it) }
                if (hasArabicLetter && !PURE_NON_LETTER_REGEX.matches(raw)) {
                    rawTokens.add(
                        ArabicWordToken(
                            index = wordIdx++,
                            text = raw,
                            startOffset = s,
                            endOffset = e
                        )
                    )
                }
            }
            start = -1
        }

        for (i in plainText.indices) {
            val ch = plainText[i]
            val isBreak = ch.isWhitespace() ||
                ch == '\u00A0' ||
                ch == '\uFFFC' ||
                ch == '\uFD3E' ||
                ch == '\uFD3F' ||
                ch == '\u06DD' ||
                ch == '\u06DE'
            if (isBreak) {
                flush(i)
            } else if (start < 0) {
                start = i
            }
        }
        flush(plainText.length)

        if (rawTokens.isEmpty()) return emptyList()

        // Mark hasTrailingPause on any token whose text contains a Waqf sign or whose trailing
        // gap before the next token contains a clause boundary (، ؛ ؟ . ! \n ۝ etc.)
        return List(rawTokens.size) { idx ->
            val tok = rawTokens[idx]
            val gapStart = tok.endOffset
            val gapEnd = if (idx + 1 < rawTokens.size) rawTokens[idx + 1].startOffset else plainText.length
            var hasPauseInGap = WAQF_PAUSE_MARKS_REGEX.containsMatchIn(tok.text)
            if (!hasPauseInGap && gapEnd > gapStart) {
                for (k in gapStart until gapEnd) {
                    if (isClausePauseChar(plainText[k])) {
                        hasPauseInGap = true
                        break
                    }
                }
            }
            if (hasPauseInGap) tok.copy(hasTrailingPause = true) else tok
        }
    }

    private fun isClausePauseChar(ch: Char): Boolean {
        val code = ch.code
        return ch == '،' ||
            ch == '؛' ||
            ch == '؟' ||
            ch == '.' ||
            ch == ',' ||
            ch == ';' ||
            ch == '?' ||
            ch == '!' ||
            ch == ':' ||
            ch == '\n' ||
            ch == '\r' ||
            ch == '—' ||
            ch == '–' ||
            ch == '\uFFFC' ||
            code == 0x06DD ||
            code == 0x06DE ||
            (code in 0x06D6..0x06DA)
    }

    private fun isSkippableBoundaryChar(ch: Char): Boolean {
        val code = ch.code
        return ch.isWhitespace() ||
            ch == '\u00A0' ||
            ch == '\u2060' ||
            ch == '\u200C' ||
            ch == '\u200D' ||
            ch == '\u200E' ||
            ch == '\u200F' ||
            ch == '\uFFFC' ||
            ch == '\uFD3E' ||
            ch == '\uFD3F' ||
            ch == '،' ||
            ch == '؛' ||
            ch == '؟' ||
            ch == '.' ||
            ch == ',' ||
            ch == ';' ||
            ch == ':' ||
            ch == '!' ||
            ch == '?' ||
            ch == '—' ||
            ch == '–' ||
            ch == '(' ||
            ch == ')' ||
            ch == '[' ||
            ch == ']' ||
            ch == '«' ||
            ch == '»' ||
            ch == '"' ||
            code == 0x06DD ||
            code == 0x06DE
    }

    private fun isArabicCoreLetter(ch: Char): Boolean {
        val c = ch.code
        return (c in 0x0621..0x063A) ||
            (c in 0x0641..0x064A) ||
            c == 0x0671 || // Alef Wasla
            c == 0x0672 || // Alef with wavy hamza
            (c in 0x067E..0x06D3) ||
            c == 0xFDF2
    }

    fun ensureInitialized(context: Context) {
        val app = context.applicationContext
        appContext = app
        if (isTtsReady && tts != null) return
        if (isTtsInitializing) return

        isTtsInitializing = true
        runCatching {
            var engineRef: TextToSpeech? = null
            engineRef = TextToSpeech(app) { status ->
                isTtsInitializing = false
                val activeEngine = engineRef
                if (status == TextToSpeech.SUCCESS && activeEngine != null) {
                    tts = activeEngine
                    configureMisharyStyleVoice(activeEngine)
                    isTtsReady = true
                    val queued = pendingInvocation
                    pendingInvocation = null
                    queued?.invoke()
                } else {
                    isTtsReady = false
                    hasArabicTtsVoice = false
                    val queued = pendingInvocation
                    pendingInvocation = null
                    queued?.invoke()
                }
            }
        }.onFailure {
            isTtsInitializing = false
            isTtsReady = false
        }
    }

    private fun configureMisharyStyleVoice(engine: TextToSpeech) {
        runCatching {
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            engine.setAudioAttributes(audioAttrs)

            val preferredLocales = listOf(
                Locale("ar", "SA"),
                Locale("ar", "XA"),
                Locale("ar", "KW"),
                Locale("ar", "AE"),
                Locale("ar", "QA"),
                Locale("ar", "EG"),
                Locale("ar")
            )

            val availableVoices = runCatching { engine.voices }.getOrNull().orEmpty()
            val networkAvailable = appContext?.let { isNetworkAvailable(it) } == true
            val usableArabicVoices = availableVoices.filter { voice ->
                val lang = voice.locale?.language?.lowercase(Locale.ROOT).orEmpty()
                val isArabic = lang == "ar" || lang == "ara"
                val isInstalled = !voice.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
                val usableOfflineOrOnline = !voice.isNetworkConnectionRequired || networkAvailable
                isArabic && isInstalled && usableOfflineOrOnline
            }

            // Strongly prefer high-clarity male Arabic voices, keeping natural un-muffled pitch and Tartil speed
            val bestVoice = usableArabicVoices.maxByOrNull { scoreVoiceForMisharyStyle(it) }

            if (bestVoice != null) {
                engine.voice = bestVoice
                hasArabicTtsVoice = true
                selectedVoiceIsConfirmedMale = isLikelyMaleArabicVoice(bestVoice.name)
                selectedVoiceIsConfirmedFemale = isLikelyFemaleArabicVoice(bestVoice.name)
                engine.setPitch(if (selectedVoiceIsConfirmedMale) CLEAR_MALE_PITCH else CLEAR_DEFAULT_PITCH)
                engine.setSpeechRate(TARTIL_SPEECH_RATE)
            } else {
                var langAvailable = false
                for (loc in preferredLocales) {
                    val res = engine.isLanguageAvailable(loc)
                    if (res >= TextToSpeech.LANG_AVAILABLE) {
                        engine.language = loc
                        langAvailable = true
                        break
                    }
                }
                if (!langAvailable) {
                    val res = engine.setLanguage(Locale("ar", "SA"))
                    langAvailable = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                }
                hasArabicTtsVoice = langAvailable
                val activeVoiceName = runCatching { engine.voice?.name.orEmpty() }.getOrDefault("")
                selectedVoiceIsConfirmedMale = isLikelyMaleArabicVoice(activeVoiceName)
                selectedVoiceIsConfirmedFemale = isLikelyFemaleArabicVoice(activeVoiceName)
                engine.setPitch(if (selectedVoiceIsConfirmedMale) CLEAR_MALE_PITCH else CLEAR_DEFAULT_PITCH)
                engine.setSpeechRate(TARTIL_SPEECH_RATE)
            }
        }
    }

    private fun scoreVoiceForMisharyStyle(voice: Voice): Int {
        var score = 0
        if (!voice.isNetworkConnectionRequired) {
            score += 180 // Prefer zero-latency offline local voice
        }
        val country = voice.locale?.country?.uppercase(Locale.ROOT).orEmpty()
        score += when (country) {
            "KW" -> 68
            "SA" -> 66
            "XA" -> 64 // Google Classical / Fus'ha Arabic locale
            "AE", "QA", "BH" -> 54
            "EG", "JO", "LB", "" -> 38
            else -> 25
        }
        val lowerName = voice.name.lowercase(Locale.ROOT)
        if (isLikelyMaleArabicVoice(voice.name)) {
            score += 650
            // Extra preference for warm, clear Classical Arabic male voices
            if (lowerName.contains("x-ard") ||
                lowerName.contains("x-are") ||
                lowerName.contains("x-arm") ||
                lowerName.contains("majed") ||
                lowerName.contains("tarik") ||
                lowerName.contains("hamed") ||
                lowerName.contains("naayf") ||
                lowerName.contains("khalid")
            ) {
                score += 90
            }
        } else if (isLikelyFemaleArabicVoice(voice.name)) {
            score -= 500
        }
        score += when (voice.quality) {
            Voice.QUALITY_VERY_HIGH -> 40
            Voice.QUALITY_HIGH -> 30
            Voice.QUALITY_NORMAL -> 15
            else -> 5
        }
        return score
    }

    private fun isLikelyMaleArabicVoice(voiceName: String): Boolean {
        val n = voiceName.lowercase(Locale.ROOT)
        if (n.contains("female") || n.contains("woman")) return false
        return n.contains("male") ||
            n.contains("x-ard") ||
            n.contains("x-are") ||
            n.contains("x-arm") ||
            n.contains("x-arg") ||
            n.contains("-ard-") ||
            n.contains("-are-") ||
            n.contains("-arm-") ||
            n.endsWith("-ard") ||
            n.endsWith("-are") ||
            n.contains("m00") ||
            n.contains("m01") ||
            n.contains("m02") ||
            n.contains("majed") ||
            n.contains("tarik") ||
            n.contains("hamed") ||
            n.contains("naayf") ||
            n.contains("mehdi") ||
            n.contains("khalid") ||
            n.contains("bassel") ||
            n.contains("maged") ||
            n.contains("omar")
    }

    private fun isLikelyFemaleArabicVoice(voiceName: String): Boolean {
        val n = voiceName.lowercase(Locale.ROOT)
        return n.contains("female") ||
            n.contains("woman") ||
            n.contains("x-arz") ||
            n.contains("x-arc") ||
            n.contains("x-ari") ||
            n.contains("-arz-") ||
            n.contains("-arc-") ||
            n.endsWith("-arz") ||
            n.endsWith("-arc") ||
            n.contains("f00") ||
            n.contains("f01") ||
            n.contains("f02") ||
            n.contains("laila") ||
            n.contains("salma") ||
            n.contains("rana") ||
            n.contains("zeina") ||
            n.contains("mariam") ||
            n.contains("hoda") ||
            n.contains("amina") ||
            n.contains("fatima") ||
            n.contains("noura") ||
            n.contains("zira") ||
            n.contains("naima")
    }

    /**
     * Smoothly recites the 5-word RTL window (`2 right -> selected -> 2 left`) in strict right-to-left
     * sequential order as a single connected Arabic phrase without chopping MP3 frames or reading the entire Ayah.
     */
    fun reciteWordByIndex(
        context: Context,
        sourceKey: String,
        tokens: List<ArabicWordToken>,
        hitIdx: Int
    ) {
        if (tokens.isEmpty() || hitIdx !in tokens.indices) return
        val app = context.applicationContext
        appContext = app

        // Tapping the exact active selected word again stops playback cleanly
        val cur = _state.value
        if (cur.isPlaying && lastSourceKey == sourceKey && lastHitIndex == hitIdx) {
            stopAndDismiss()
            return
        }

        val startIdx = (hitIdx - 2).coerceAtLeast(0)
        val endIdx = (hitIdx + 2).coerceAtMost(tokens.lastIndex)
        val window = tokens.subList(startIdx, endIdx + 1).toList()
        val selectedPos = hitIdx - startIdx

        lastSourceKey = sourceKey
        lastHitIndex = hitIdx

        onExternalAudioStopCallback?.invoke()
        val sessionId = sessionCounter.incrementAndGet()
        cancelOngoingAudioInternals()

        _state.value = RecitationWindowState(
            sourceKey = sourceKey,
            words = window,
            selectedPosInWindow = selectedPos,
            activePosInWindow = 0,
            isPlaying = true
        )

        // Recite the exact 5-word window (2 right -> selected -> 2 left) as one connected, orderly phrase
        launchContinuousTajweedTts(app, sessionId, window)
    }

    /**
     * If a Dua or Ziyarat window is part of "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ" (>= 2 contiguous words),
     * map those tokens to Surah Al-Fatihah 1:1 so authentic Sheikh Mishary Alafasy audio plays cleanly.
     */
    private fun enrichBismillahWithMisharyMetadata(window: List<ArabicWordToken>): List<ArabicWordToken> {
        if (window.size < 2 || window.any { it.surahNumber in 1..114 }) return window
        val normalized = window.map { normalizeArabicSkeleton(it.text) }
        for (startPos in 0..(BISMILLAH_CORE_TOKENS.size - window.size)) {
            val slice = BISMILLAH_CORE_TOKENS.subList(startPos, startPos + window.size)
            if (normalized == slice) {
                return window.mapIndexed { idx, tok ->
                    tok.copy(
                        surahNumber = 1,
                        ayahNumber = 1,
                        ayahWordIndex = startPos + idx,
                        ayahWordCount = 4
                    )
                }
            }
        }
        return window
    }

    private fun normalizeArabicSkeleton(word: String): String {
        return word
            .replace(ARABIC_DIACRITICS_REGEX, "")
            .replace('ٱ', 'ا')
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .trim()
    }

    fun stopAndDismiss() {
        sessionCounter.incrementAndGet()
        pendingInvocation = null
        cancelOngoingAudioInternals()
        abandonAudioFocus()
        _state.value = RecitationWindowState()
    }

    private fun cancelOngoingAudioInternals() {
        activeRecitationJob?.cancel()
        activeRecitationJob = null
        fallbackCadenceJob?.cancel()
        fallbackCadenceJob = null
        releaseActiveMediaPlayer()
        runCatching { tts?.stop() }
    }

    private fun releaseActiveMediaPlayer() {
        val mp = activeMediaPlayer
        activeMediaPlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
        }
    }

    // =========================================================================
    // AUTHENTIC SHEIKH MISHARY RASHID ALAFASY AUDIO (QURAN + OFFLINE CACHE)
    // =========================================================================

    private suspend fun playQuranWindowWithMisharyAlafasy(
        app: Context,
        sessionId: Int,
        window: List<ArabicWordToken>
    ): Boolean {
        // Group consecutive tokens in the 5-word window by (surahNumber, ayahNumber)
        data class AyahSpan(
            val surah: Int,
            val ayah: Int,
            val windowPositions: List<Int>,
            val tokensInAyah: List<ArabicWordToken>
        )

        val spans = mutableListOf<AyahSpan>()
        window.forEachIndexed { pos, tok ->
            if (tok.surahNumber !in 1..114 ||
                tok.ayahNumber <= 0 || tok.ayahWordIndex < 0
            ) return false
            val last = spans.lastOrNull()
            if (last != null && last.surah == tok.surahNumber && last.ayah == tok.ayahNumber) {
                spans[spans.lastIndex] = last.copy(
                    windowPositions = last.windowPositions + pos,
                    tokensInAyah = last.tokensInAyah + tok
                )
            } else {
                spans.add(
                    AyahSpan(
                        surah = tok.surahNumber,
                        ayah = tok.ayahNumber,
                        windowPositions = listOf(pos),
                        tokensInAyah = listOf(tok)
                    )
                )
            }
        }
        if (spans.isEmpty()) return false

        // Pre-resolve / cache all Ayahs needed for this window (typically just 1 Ayah!)
        val resolvedAssets = withContext(Dispatchers.IO) {
            spans.map { span ->
                getOrFetchMisharyAyahAsset(app, span.surah, span.ayah)
            }
        }
        if (sessionCounter.get() != sessionId) return true
        if (resolvedAssets.any { it == null }) {
            return false
        }

        // Silently pre-cache next 2 Ayahs in the background for instant offline reading
        val lastSpan = spans.last()
        scope.launch(Dispatchers.IO) {
            for (nextAyah in (lastSpan.ayah + 1)..(lastSpan.ayah + 2)) {
                getOrFetchMisharyAyahAsset(app, lastSpan.surah, nextAyah)
            }
        }

        requestAudioFocus()

        for (spanIdx in spans.indices) {
            if (sessionCounter.get() != sessionId) return true
            val span = spans[spanIdx]
            val (mp3File, timings) = resolvedAssets[spanIdx] ?: return false

            val ok = playSingleMisharyAyahSegment(
                sessionId = sessionId,
                mp3File = mp3File,
                timings = timings,
                ayahTokens = span.tokensInAyah,
                windowPositions = span.windowPositions,
                isFirstSpan = spanIdx == 0,
                isLastSpan = spanIdx == spans.lastIndex
            )
            if (!ok) return false
        }

        if (sessionCounter.get() == sessionId) {
            abandonAudioFocus()
            _state.value = RecitationWindowState()
        }
        return true
    }

    private suspend fun playSingleMisharyAyahSegment(
        sessionId: Int,
        mp3File: File,
        timings: List<WordTiming>,
        ayahTokens: List<ArabicWordToken>,
        windowPositions: List<Int>,
        isFirstSpan: Boolean,
        isLastSpan: Boolean
    ): Boolean {
        if (!mp3File.exists() || mp3File.length() < 1500L || ayahTokens.isEmpty()) return false

        val mp = MediaPlayer()
        activeMediaPlayer = mp
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(mp3File.absolutePath)
            withContext(Dispatchers.IO) {
                mp.prepare()
            }
            if (sessionCounter.get() != sessionId) {
                runCatching { mp.release() }
                if (activeMediaPlayer === mp) activeMediaPlayer = null
                return true
            }

            val totalDurationMs = mp.duration.coerceAtLeast(800)
            val totalAyahWords = ayahTokens.first().ayahWordCount.coerceAtLeast(ayahTokens.last().ayahWordIndex + 1)

            // Build [startMs, endMs] for each token in this Ayah
            val perTokenRange: List<WordTiming> = buildPerTokenTimings(
                timings = timings,
                ayahTokens = ayahTokens,
                totalAyahWords = totalAyahWords,
                totalDurationMs = totalDurationMs
            )

            // Only seek into the middle of the MP3 if we have verified Quran.com segment timings
            // and the user tapped a word after the first word of the Ayah. Never cut off before the end of the Ayah!
            val hasVerifiedTimings = timings.isNotEmpty()
            val rawStartMs = if (hasVerifiedTimings && ayahTokens.first().ayahWordIndex > 0) {
                perTokenRange.first().startMs
            } else {
                0
            }
            val preRoll = if (rawStartMs > 0) 35 else 0
            val clipStartMs = (rawStartMs - preRoll).coerceIn(0, (totalDurationMs - 400).coerceAtLeast(0))
            val clipEndMs = totalDurationMs

            return suspendCancellableCoroutine { cont ->
                var finished = false
                fun finish(success: Boolean) {
                    if (finished) return
                    finished = true
                    releaseActiveMediaPlayer()
                    if (cont.isActive) cont.resume(success)
                }

                cont.invokeOnCancellation {
                    finished = true
                    releaseActiveMediaPlayer()
                }

                mp.setOnCompletionListener {
                    finish(true)
                }
                mp.setOnErrorListener { _, _, _ ->
                    finish(false)
                    true
                }

                runCatching {
                    if (clipStartMs > 30) {
                        mp.seekTo(clipStartMs)
                    }
                    mp.start()
                }.onFailure {
                    finish(false)
                    return@suspendCancellableCoroutine
                }

                // Smoothly track playback position to advance inline golden word highlight in strict sequential order
                scope.launch {
                    while (!finished && isActive && sessionCounter.get() == sessionId) {
                        val posMs = runCatching { mp.currentPosition }.getOrDefault(clipEndMs)
                        var matchedWindowPos = windowPositions.last()
                        for (i in perTokenRange.indices) {
                            val wt = perTokenRange[i]
                            if (posMs <= wt.endMs || i == perTokenRange.lastIndex) {
                                matchedWindowPos = windowPositions[i]
                                break
                            }
                        }
                        val cur = _state.value
                        if (cur.activePosInWindow != matchedWindowPos && cur.words.isNotEmpty()) {
                            _state.value = cur.copy(activePosInWindow = matchedWindowPos, isPlaying = true)
                        }

                        if (posMs >= clipEndMs - 15) {
                            finish(true)
                            break
                        }
                        val isPlayingNow = runCatching { mp.isPlaying }.getOrDefault(false)
                        if (!isPlayingNow && posMs > clipStartMs + 150) {
                            finish(true)
                            break
                        }
                        delay(30L)
                    }
                }
            }
        } catch (_: Throwable) {
            releaseActiveMediaPlayer()
            return false
        }
    }

    private fun buildPerTokenTimings(
        timings: List<WordTiming>,
        ayahTokens: List<ArabicWordToken>,
        totalAyahWords: Int,
        totalDurationMs: Int
    ): List<WordTiming> {
        if (timings.isNotEmpty()) {
            val segCount = timings.size
            return ayahTokens.map { tok ->
                val segIdx = if (segCount == totalAyahWords) {
                    tok.ayahWordIndex.coerceIn(0, segCount - 1)
                } else {
                    ((tok.ayahWordIndex.toFloat() / totalAyahWords.toFloat()) * segCount)
                        .toInt()
                        .coerceIn(0, segCount - 1)
                }
                timings[segIdx]
            }
        }

        // Weighted proportional fallback across the active tokens from 0..totalDurationMs
        val usableStart = (totalDurationMs * 0.02f).roundToInt()
        val usableEnd = (totalDurationMs * 0.97f).roundToInt().coerceAtLeast(usableStart + 300)
        val spanMs = (usableEnd - usableStart).coerceAtLeast(300)
        val weights = ayahTokens.map { tok ->
            tok.text.count { isArabicCoreLetter(it) }.coerceAtLeast(1).toFloat()
        }
        val totalWeight = weights.sum().coerceAtLeast(1f)
        var accWeight = 0f
        return ayahTokens.mapIndexed { idx, _ ->
            val startFrac = accWeight / totalWeight
            accWeight += weights[idx]
            val endFrac = accWeight / totalWeight
            WordTiming(
                startMs = usableStart + (spanMs * startFrac).roundToInt(),
                endMs = usableStart + (spanMs * endFrac).roundToInt()
            )
        }
    }

    private fun getOrFetchMisharyAyahAsset(
        app: Context,
        surah: Int,
        ayah: Int
    ): Pair<File, List<WordTiming>>? {
        val cacheDir = File(app.filesDir, "mishary_alafasy_cache").apply {
            if (!exists()) mkdirs()
        }
        val key = String.format(Locale.US, "%03d%03d", surah, ayah)
        val mp3File = File(cacheDir, "$key.mp3")
        val segFile = File(cacheDir, "${key}_seg.json")

        val hasMp3 = mp3File.exists() && mp3File.length() > 1500L
        if (hasMp3) {
            val cachedTimings = readCachedSegments(segFile)
            return mp3File to cachedTimings
        }

        if (!isNetworkAvailable(app)) {
            return null
        }

        var audioUrl: String? = null
        var timings: List<WordTiming> = emptyList()

        // 1. Query Quran.com API v4 (recitation ID 7 = Mishary Rashid Alafasy Murattal)
        runCatching {
            val apiUrl = "https://api.quran.com/api/v4/verses/by_key/$surah:$ayah?audio=7"
            val req = Request.Builder().url(apiUrl).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    if (body.isNotEmpty()) {
                        val verseObj = JSONObject(body).optJSONObject("verse")
                        val audioObj = verseObj?.optJSONObject("audio")
                        if (audioObj != null) {
                            val rawUrl = audioObj.optString("url", "").trim()
                            if (rawUrl.isNotEmpty()) {
                                audioUrl = when {
                                    rawUrl.startsWith("http://") || rawUrl.startsWith("https://") -> rawUrl
                                    rawUrl.startsWith("//") -> "https:$rawUrl"
                                    rawUrl.startsWith("/") -> "https://verses.quran.com$rawUrl"
                                    else -> "https://verses.quran.com/$rawUrl"
                                }
                            }
                            timings = parseQuranComSegments(audioObj.optJSONArray("segments"))
                        }
                    }
                }
            }
        }

        if (timings.isNotEmpty()) {
            writeCachedSegments(segFile, timings)
        }

        // 2. Download MP3 atomically (primary URL from Quran.com, fallback to EveryAyah Alafasy_128kbps)
        val candidateUrls = buildList {
            audioUrl?.let { add(it) }
            add("https://everyayah.com/data/Alafasy_128kbps/$key.mp3")
        }.distinct()

        for (url in candidateUrls) {
            val ok = downloadFileAtomically(url, mp3File)
            if (ok && mp3File.exists() && mp3File.length() > 1500L) {
                return mp3File to timings
            }
        }

        return null
    }

    private fun parseQuranComSegments(arr: JSONArray?): List<WordTiming> {
        if (arr == null || arr.length() == 0) return emptyList()
        data class IndexedTiming(val wordIdx: Int, val startMs: Int, val endMs: Int)
        val parsed = ArrayList<IndexedTiming>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONArray(i) ?: continue
            when {
                item.length() == 3 -> {
                    val w = item.optInt(0, -1)
                    val s = item.optInt(1, -1)
                    val e = item.optInt(2, -1)
                    if (w >= 0 && s >= 0 && e > s) parsed.add(IndexedTiming(w, s, e))
                }
                item.length() >= 4 -> {
                    val w = item.optInt(0, -1)
                    val s = item.optInt(2, -1)
                    val e = item.optInt(3, -1)
                    if (w >= 0 && s >= 0 && e > s) parsed.add(IndexedTiming(w, s, e))
                }
            }
        }
        if (parsed.isEmpty()) return emptyList()
        val sorted = parsed.sortedWith(compareBy<IndexedTiming> { it.wordIdx }.thenBy { it.startMs })
        // Merge duplicate segments referencing the same word position if any
        val merged = ArrayList<WordTiming>(sorted.size)
        var prevWordIdx = -1
        for (entry in sorted) {
            if (entry.wordIdx == prevWordIdx && merged.isNotEmpty()) {
                val last = merged.last()
                merged[merged.lastIndex] = WordTiming(
                    startMs = minOf(last.startMs, entry.startMs),
                    endMs = maxOf(last.endMs, entry.endMs)
                )
            } else {
                merged.add(WordTiming(entry.startMs, entry.endMs))
                prevWordIdx = entry.wordIdx
            }
        }
        return merged
    }

    private fun writeCachedSegments(file: File, timings: List<WordTiming>) {
        runCatching {
            val root = JSONArray()
            timings.forEach { t ->
                root.put(JSONArray().put(t.startMs).put(t.endMs))
            }
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(root.toString())
            if (file.exists()) file.delete()
            tmp.renameTo(file)
        }
    }

    private fun readCachedSegments(file: File): List<WordTiming> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            val out = ArrayList<WordTiming>(arr.length())
            for (i in 0 until arr.length()) {
                val pair = arr.optJSONArray(i) ?: continue
                if (pair.length() >= 2) {
                    val s = pair.optInt(0, -1)
                    val e = pair.optInt(1, -1)
                    if (s >= 0 && e > s) out.add(WordTiming(s, e))
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun downloadFileAtomically(url: String, target: File): Boolean {
        return runCatching {
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return false
                val body = resp.body ?: return false
                val tmp = File(target.parentFile, "${target.name}.tmp")
                body.byteStream().use { input ->
                    tmp.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 16 * 1024)
                    }
                }
                if (tmp.length() < 1500L) {
                    tmp.delete()
                    return false
                }
                if (target.exists()) target.delete()
                tmp.renameTo(target)
            }
        }.getOrDefault(false)
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    // =========================================================================
    // SMOOTH CONTINUOUS ("MUSALSAL") TAJWEED-AWARE ARABIC TTS FALLBACK
    // (For Duas, Ziyarats, and offline uncached Quran Ayahs)
    // =========================================================================

    private fun launchContinuousTajweedTts(
        app: Context,
        sessionId: Int,
        window: List<ArabicWordToken>
    ) {
        if (!isTtsReady || tts == null) {
            pendingInvocation = {
                if (sessionCounter.get() == sessionId) {
                    speakContinuousPhraseInternal(app, sessionId, window)
                }
            }
            ensureInitialized(app)
            return
        }
        speakContinuousPhraseInternal(app, sessionId, window)
    }

    private fun speakContinuousPhraseInternal(
        app: Context,
        sessionId: Int,
        window: List<ArabicWordToken>
    ) {
        val engine = tts
        if (engine == null || !isTtsReady) {
            runVisualFallbackCadence(sessionId, window)
            return
        }
        if (!selectedVoiceIsConfirmedMale || !hasArabicTtsVoice) {
            // Re-check installed voices in case engine populated voices lazily after onInit
            configureMisharyStyleVoice(engine)
        }
        if (!hasArabicTtsVoice) {
            runVisualFallbackCadence(sessionId, window)
            return
        }

        val (joinedPhrase, wordSpans) = buildTajweedConnectedPhrase(window)
        if (joinedPhrase.isBlank() || wordSpans.isEmpty()) {
            runVisualFallbackCadence(sessionId, window)
            return
        }

        // Synthesize the connected Arabic window with warm Qira'at EQ & Masjid acoustic tone,
        // falling back seamlessly to direct native TTS if file synthesis is unavailable on the device.
        playTonedArabicWindow(app, engine, sessionId, window, joinedPhrase)
    }

    private fun playTonedArabicWindow(
        app: Context,
        engine: TextToSpeech,
        sessionId: Int,
        window: List<ArabicWordToken>,
        joinedPhrase: String
    ) {
        activeRecitationJob = scope.launch {
            val cacheDir = File(app.cacheDir, "arabic_tone_window_cache").apply {
                if (!exists()) mkdirs()
            }
            val cacheKey = sha256Short("tone_v2_${TARTIL_SPEECH_RATE}_${CLEAR_MALE_PITCH}_$joinedPhrase")
            val tonedWav = File(cacheDir, "w_$cacheKey.wav")

            var wavReady = tonedWav.exists() && tonedWav.length() > 1500L
            if (!wavReady) {
                val rawWav = File(cacheDir, "raw_${System.nanoTime()}.wav")
                val tmpToned = File(cacheDir, "tmp_${System.nanoTime()}.wav")
                try {
                    val synthOk = synthesizePhraseToWav(
                        engine = engine,
                        phrase = joinedPhrase,
                        outWav = rawWav,
                        timeoutMs = 3000L
                    )
                    if (sessionCounter.get() != sessionId) return@launch
                    if (synthOk && rawWav.exists() && rawWav.length() > 1024L) {
                        val dspOk = withContext(Dispatchers.Default) {
                            transformWavToMaleBaritone(rawWav, tmpToned, 1.0f)
                        }
                        if (dspOk && tmpToned.exists() && tmpToned.length() > 1500L) {
                            if (tonedWav.exists()) tonedWav.delete()
                            wavReady = tmpToned.renameTo(tonedWav) || runCatching {
                                tmpToned.copyTo(tonedWav, overwrite = true)
                                true
                            }.getOrDefault(false)
                            trimWindowWavCache(cacheDir, maxFiles = 40)
                        }
                    }
                } finally {
                    runCatching { rawWav.delete() }
                    runCatching { tmpToned.delete() }
                }
            }

            if (sessionCounter.get() != sessionId) return@launch

            if (wavReady && tonedWav.exists() && tonedWav.length() > 1500L) {
                val played = playTonedWavWithWordTracking(sessionId, tonedWav, window)
                if (played) {
                    if (sessionCounter.get() == sessionId) {
                        abandonAudioFocus()
                        _state.value = RecitationWindowState()
                    }
                    return@launch
                }
            }

            // Fallback to direct native Arabic TTS if file synthesis or MediaPlayer failed
            if (sessionCounter.get() == sessionId) {
                speakDirectNativeTts(engine, sessionId, window)
            }
        }
    }

    private suspend fun synthesizePhraseToWav(
        engine: TextToSpeech,
        phrase: String,
        outWav: File,
        timeoutMs: Long
    ): Boolean {
        val uttId = "arabic_tone_win_${System.nanoTime()}"
        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Boolean> { cont ->
                var done = false
                fun finish(ok: Boolean) {
                    if (done) return
                    done = true
                    if (cont.isActive) cont.resume(ok)
                }

                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == uttId) finish(true)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId == uttId) finish(false)
                    }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (utteranceId == uttId) finish(false)
                    }
                })

                runCatching {
                    engine.stop()
                    engine.setPitch(if (selectedVoiceIsConfirmedMale) CLEAR_MALE_PITCH else CLEAR_DEFAULT_PITCH)
                    engine.setSpeechRate(TARTIL_SPEECH_RATE)
                }

                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                }
                val res = engine.synthesizeToFile(phrase, params, outWav, uttId)
                if (res != TextToSpeech.SUCCESS) {
                    finish(false)
                }

                cont.invokeOnCancellation {
                    done = true
                    runCatching { engine.stop() }
                }
            }
        } ?: false
    }

    private suspend fun playTonedWavWithWordTracking(
        sessionId: Int,
        wavFile: File,
        window: List<ArabicWordToken>
    ): Boolean {
        if (!wavFile.exists() || wavFile.length() < 1500L || window.isEmpty()) return false
        requestAudioFocus()

        val mp = MediaPlayer()
        activeMediaPlayer = mp
        return try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(wavFile.absolutePath)
            withContext(Dispatchers.IO) { mp.prepare() }

            if (sessionCounter.get() != sessionId) {
                releaseActiveMediaPlayer()
                return true
            }

            val totalDurationMs = mp.duration.coerceAtLeast(500)
            // Exclude the 420ms Masjid hall reverb decay tail when mapping active spoken word highlights
            val spokenDurationMs = (totalDurationMs - 420).coerceAtLeast((totalDurationMs * 0.78f).roundToInt())
            val weights = window.map { tok ->
                val core = tok.text.count { isArabicCoreLetter(it) }.coerceAtLeast(1)
                val madd = if (tok.text.contains('آ') || tok.text.contains('ٓ') || tok.text.contains('ٰ')) 2.0f else 0f
                val shaddah = if (tok.text.contains('ّ')) 0.9f else 0f
                val pause = if (tok.hasTrailingPause) 1.5f else 0f
                core.toFloat() + 1.4f + madd + shaddah + pause
            }
            val totalWeight = weights.sum().coerceAtLeast(1f)
            val endMsPerWord = IntArray(window.size)
            var accWeight = 0f
            for (i in window.indices) {
                accWeight += weights[i]
                endMsPerWord[i] = (spokenDurationMs * (accWeight / totalWeight)).roundToInt()
            }

            suspendCancellableCoroutine { cont ->
                var finished = false
                fun finish(success: Boolean) {
                    if (finished) return
                    finished = true
                    releaseActiveMediaPlayer()
                    if (cont.isActive) cont.resume(success)
                }

                cont.invokeOnCancellation {
                    finished = true
                    releaseActiveMediaPlayer()
                }

                mp.setOnCompletionListener { finish(true) }
                mp.setOnErrorListener { _, _, _ ->
                    finish(false)
                    true
                }

                runCatching { mp.start() }.onFailure {
                    finish(false)
                    return@suspendCancellableCoroutine
                }

                scope.launch {
                    while (!finished && isActive && sessionCounter.get() == sessionId) {
                        val posMs = runCatching { mp.currentPosition }.getOrDefault(totalDurationMs)
                        var activeIdx = window.lastIndex
                        for (i in endMsPerWord.indices) {
                            if (posMs <= endMsPerWord[i]) {
                                activeIdx = i
                                break
                            }
                        }
                        val cur = _state.value
                        if (cur.activePosInWindow != activeIdx && activeIdx in cur.words.indices) {
                            _state.value = cur.copy(activePosInWindow = activeIdx, isPlaying = true)
                        }
                        val playingNow = runCatching { mp.isPlaying }.getOrDefault(false)
                        if (!playingNow && posMs >= totalDurationMs - 120) {
                            finish(true)
                            break
                        }
                        delay(30L)
                    }
                }
            }
        } catch (_: Throwable) {
            releaseActiveMediaPlayer()
            false
        }
    }

    private fun trimWindowWavCache(cacheDir: File, maxFiles: Int) {
        runCatching {
            val files = cacheDir.listFiles()?.filter { it.name.startsWith("w_") } ?: return
            if (files.size > maxFiles) {
                files.sortedBy { it.lastModified() }
                    .take(files.size - maxFiles)
                    .forEach { it.delete() }
            }
        }
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return buildString(16) {
            for (i in 0 until 8) {
                append(String.format(Locale.US, "%02x", digest[i]))
            }
        }
    }

    private data class OrderedClauseBatch(
        val globalStartIdx: Int,
        val tokens: List<ArabicWordToken>,
        val phraseText: String,
        val wordSpans: List<PhraseWordSpan>
    )

    private fun partitionTokensIntoOrderedClauses(window: List<ArabicWordToken>): List<OrderedClauseBatch> {
        if (window.isEmpty()) return emptyList()
        if (window.size <= 10) {
            val (phrase, localSpans) = buildTajweedConnectedPhrase(window)
            if (phrase.isBlank() || localSpans.isEmpty()) return emptyList()
            return listOf(
                OrderedClauseBatch(
                    globalStartIdx = 0,
                    tokens = window,
                    phraseText = phrase,
                    wordSpans = localSpans
                )
            )
        }
        val batches = mutableListOf<OrderedClauseBatch>()
        var chunkStart = 0
        var idx = 0
        while (idx < window.size) {
            val countInChunk = idx - chunkStart + 1
            val tok = window[idx]
            val isNaturalBreak = tok.hasTrailingPause || WAQF_PAUSE_MARKS_REGEX.containsMatchIn(tok.text)
            val isLast = idx == window.lastIndex
            if (isLast || (isNaturalBreak && countInChunk >= 6) || countInChunk >= 16) {
                val sub = window.subList(chunkStart, idx + 1)
                val (phrase, localSpans) = buildTajweedConnectedPhrase(sub)
                if (phrase.isNotBlank() && localSpans.isNotEmpty()) {
                    val globalSpans = localSpans.map { span ->
                        PhraseWordSpan(
                            posInWindow = chunkStart + span.posInWindow,
                            startOffset = span.startOffset,
                            endOffset = span.endOffset
                        )
                    }
                    batches.add(
                        OrderedClauseBatch(
                            globalStartIdx = chunkStart,
                            tokens = sub,
                            phraseText = phrase,
                            wordSpans = globalSpans
                        )
                    )
                }
                chunkStart = idx + 1
            }
            idx++
        }
        return batches
    }

    private fun speakDirectNativeTts(
        engine: TextToSpeech,
        sessionId: Int,
        window: List<ArabicWordToken>
    ) {
        val batches = partitionTokensIntoOrderedClauses(window)
        if (batches.isEmpty()) {
            runVisualFallbackCadence(sessionId, window)
            return
        }

        requestAudioFocus()
        runCatching { engine.stop() }
        runCatching {
            engine.setPitch(if (selectedVoiceIsConfirmedMale) CLEAR_MALE_PITCH else CLEAR_DEFAULT_PITCH)
            engine.setSpeechRate(TARTIL_SPEECH_RATE)
        }

        activeRecitationJob = scope.launch {
            for ((batchIdx, batch) in batches.withIndex()) {
                if (sessionCounter.get() != sessionId) break

                val cur = _state.value
                if (cur.words.isNotEmpty() && batch.globalStartIdx in cur.words.indices) {
                    _state.value = cur.copy(
                        activePosInWindow = batch.globalStartIdx,
                        isPlaying = true
                    )
                }

                val uttId = "mishary_phrase_${sessionId}_$batchIdx"
                val ok = speakSingleOrderedBatch(
                    engine = engine,
                    sessionId = sessionId,
                    uttId = uttId,
                    batch = batch
                )
                if (!ok && sessionCounter.get() == sessionId) {
                    runVisualFallbackCadence(sessionId, window)
                    return@launch
                }
            }

            if (sessionCounter.get() == sessionId) {
                fallbackCadenceJob?.cancel()
                fallbackCadenceJob = null
                abandonAudioFocus()
                _state.value = RecitationWindowState()
            }
        }
    }

    private suspend fun speakSingleOrderedBatch(
        engine: TextToSpeech,
        sessionId: Int,
        uttId: String,
        batch: OrderedClauseBatch
    ): Boolean = suspendCancellableCoroutine { cont ->
        var finished = false
        var rangeStartObserved = false

        fun complete(success: Boolean) {
            if (finished) return
            finished = true
            fallbackCadenceJob?.cancel()
            fallbackCadenceJob = null
            if (cont.isActive) cont.resume(success)
        }

        cont.invokeOnCancellation {
            finished = true
            fallbackCadenceJob?.cancel()
            fallbackCadenceJob = null
            runCatching { engine.stop() }
        }

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId != uttId) return
                scope.launch {
                    if (sessionCounter.get() == sessionId && !rangeStartObserved) {
                        runProportionalVisualHighlightForBatch(
                            sessionId = sessionId,
                            batch = batch,
                            shouldStopEarly = { rangeStartObserved || finished }
                        )
                    }
                }
            }

            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                if (utteranceId != uttId) return
                rangeStartObserved = true
                val mid = (start + end) / 2
                val matched = batch.wordSpans.firstOrNull { mid in it.startOffset..it.endOffset }
                    ?: batch.wordSpans.minByOrNull { abs(((it.startOffset + it.endOffset) / 2) - mid) }
                    ?: return
                scope.launch {
                    if (sessionCounter.get() == sessionId && !finished) {
                        val cur = _state.value
                        if (matched.posInWindow in cur.words.indices && cur.activePosInWindow != matched.posInWindow) {
                            _state.value = cur.copy(
                                activePosInWindow = matched.posInWindow,
                                isPlaying = true
                            )
                        }
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId != uttId) return
                complete(true)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId != uttId) return
                complete(false)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                if (utteranceId != uttId) return
                complete(false)
            }
        })

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        val res = engine.speak(batch.phraseText, TextToSpeech.QUEUE_FLUSH, params, uttId)
        if (res != TextToSpeech.SUCCESS) {
            complete(false)
        }
    }

    /**
     * Parses a 16-bit PCM WAV file and performs studio-clean full-bandwidth mastering
     * (DC-offset removal, gentle 95 Hz sub-bass rumble cut, and clean peak normalization
     * with click-free 8ms fade-in/out) to [outputWav].
     */
    private fun transformWavToMaleBaritone(
        inputWav: File,
        outputWav: File,
        pitchAndFormantScale: Float = 1.0f
    ): Boolean {
        val bytes = runCatching { inputWav.readBytes() }.getOrNull() ?: return false
        if (bytes.size < 44) return false
        if (bytes[0] != 'R'.code.toByte() || bytes[1] != 'I'.code.toByte() ||
            bytes[2] != 'F'.code.toByte() || bytes[3] != 'F'.code.toByte() ||
            bytes[8] != 'W'.code.toByte() || bytes[9] != 'A'.code.toByte() ||
            bytes[10] != 'V'.code.toByte() || bytes[11] != 'E'.code.toByte()
        ) {
            return false
        }

        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var pos = 12
        var audioFormat = -1
        var channels = 0
        var sampleRate = 0
        var bitsPerSample = 0
        var dataOffset = -1
        var dataSize = 0

        while (pos + 8 <= bytes.size) {
            val id0 = bytes[pos].toInt().toChar()
            val id1 = bytes[pos + 1].toInt().toChar()
            val id2 = bytes[pos + 2].toInt().toChar()
            val id3 = bytes[pos + 3].toInt().toChar()
            val chunkSize = bb.getInt(pos + 4)
            val chunkDataPos = pos + 8
            if (chunkSize < 0 || chunkDataPos + chunkSize > bytes.size) break

            if (id0 == 'f' && id1 == 'm' && id2 == 't' && id3 == ' ' && chunkSize >= 16) {
                audioFormat = bb.getShort(chunkDataPos).toInt() and 0xFFFF
                channels = bb.getShort(chunkDataPos + 2).toInt() and 0xFFFF
                sampleRate = bb.getInt(chunkDataPos + 4)
                bitsPerSample = bb.getShort(chunkDataPos + 14).toInt() and 0xFFFF
            } else if (id0 == 'd' && id1 == 'a' && id2 == 't' && id3 == 'a') {
                dataOffset = chunkDataPos
                dataSize = chunkSize
                break
            }
            pos = chunkDataPos + chunkSize + (chunkSize and 1)
        }

        if (audioFormat != 1 || bitsPerSample != 16 || channels !in 1..2 ||
            sampleRate !in 8000..96000 || dataOffset < 0 || dataSize < 128
        ) {
            return false
        }

        val totalFrames = dataSize / (2 * channels)
        if (totalFrames < 128) return false

        // Decode 16-bit PCM (downmix stereo to mono if needed)
        val mono = FloatArray(totalFrames)
        var readPos = dataOffset
        var dcSum = 0.0
        if (channels == 1) {
            for (i in 0 until totalFrames) {
                val s = bb.getShort(readPos).toFloat() / 32768f
                mono[i] = s
                dcSum += s
                readPos += 2
            }
        } else {
            for (i in 0 until totalFrames) {
                val l = bb.getShort(readPos).toFloat()
                val r = bb.getShort(readPos + 2).toFloat()
                val s = (l + r) / 65536f
                mono[i] = s
                dcSum += s
                readPos += 4
            }
        }

        val dcOffset = (dcSum / totalFrames).toFloat()
        // Stage 1: Clean 145 Hz 1-pole high-pass filter to trim heavy bass chestiness for a lighter, slimmer voice
        val hpAlpha = (1.0f - (2.0f * PI.toFloat() * 145.0f / sampleRate.toFloat())).coerceIn(0.92f, 0.985f)
        var prevIn = 0f
        var prevHp = 0f
        for (i in 0 until totalFrames) {
            val centered = mono[i] - dcOffset
            val hp = hpAlpha * (prevHp + centered - prevIn)
            prevIn = centered
            prevHp = hp
            mono[i] = hp
        }

        // Stage 2: Light Tenor Arabic Qira'at Studio EQ (reduce heavy low-mid thickness + crisp bright Arabic articulation)
        applyPeakingBiquadInPlace(mono, sampleRate, centerHz = 200f, gainDb = -2.5f, q = 0.90f)
        applyPeakingBiquadInPlace(mono, sampleRate, centerHz = 2800f, gainDb = 2.8f, q = 1.00f)
        applyPeakingBiquadInPlace(mono, sampleRate, centerHz = 4200f, gainDb = 1.5f, q = 0.90f)
        applyHighShelfBiquadInPlace(mono, sampleRate, cutoffHz = 6500f, gainDb = -1.8f, q = 0.707f)

        // Stage 3: Velvet Masjid / Tilawat Hall Acoustics (early reflections + 4-comb damped Schroeder reverb + 2 all-pass diffusers)
        val tailFrames = (sampleRate * 0.42f).toInt().coerceAtLeast(1)
        val outLen = totalFrames + tailFrames
        val output = FloatArray(outLen)

        // Early reflections simulating warm Masjid prayer hall acoustics
        val er1 = (sampleRate * 0.018f).toInt().coerceAtLeast(1)
        val er2 = (sampleRate * 0.034f).toInt().coerceAtLeast(1)
        val er3 = (sampleRate * 0.056f).toInt().coerceAtLeast(1)

        // 4 prime-spaced damped comb filters for smooth, non-metallic hall resonance
        val combDelays = intArrayOf(
            (sampleRate * 0.0317f).toInt().coerceAtLeast(32),
            (sampleRate * 0.0373f).toInt().coerceAtLeast(37),
            (sampleRate * 0.0439f).toInt().coerceAtLeast(43),
            (sampleRate * 0.0511f).toInt().coerceAtLeast(51)
        )
        val combBufs = Array(4) { FloatArray(combDelays[it]) }
        val combIdx = IntArray(4)
        val combLp = FloatArray(4)
        val combFeedback = 0.58f
        val combDamp = 0.42f
        val combDampInv = 1f - combDamp

        // 2 cascaded all-pass diffusers for silky Masjid dome diffusion
        val ap1Len = (sampleRate * 0.0053f).toInt().coerceAtLeast(11)
        val ap2Len = (sampleRate * 0.0019f).toInt().coerceAtLeast(7)
        val ap1Buf = FloatArray(ap1Len)
        val ap2Buf = FloatArray(ap2Len)
        var ap1Idx = 0
        var ap2Idx = 0
        val ap1Gain = 0.50f
        val ap2Gain = 0.48f

        var peak = 0.001f
        for (i in 0 until outLen) {
            val dry = if (i < totalFrames) mono[i] else 0f

            // Early reflections sum
            var early = 0f
            val i1 = i - er1
            if (i1 in 0 until totalFrames) early += mono[i1] * 0.14f
            val i2 = i - er2
            if (i2 in 0 until totalFrames) early += mono[i2] * 0.11f
            val i3 = i - er3
            if (i3 in 0 until totalFrames) early += mono[i3] * 0.08f

            // Parallel low-pass damped comb bank
            var combSum = 0f
            for (c in 0 until 4) {
                val buf = combBufs[c]
                val idx = combIdx[c]
                val delayed = buf[idx]
                combSum += delayed
                val lp = delayed * combDampInv + combLp[c] * combDamp
                combLp[c] = lp
                buf[idx] = dry + lp * combFeedback
                combIdx[c] = if (idx + 1 < buf.size) idx + 1 else 0
            }
            var wet = combSum * 0.25f

            // All-pass diffuser 1
            val ap1Out = ap1Buf[ap1Idx]
            val ap1Val = -wet * ap1Gain + ap1Out
            ap1Buf[ap1Idx] = wet + ap1Out * ap1Gain
            ap1Idx = if (ap1Idx + 1 < ap1Len) ap1Idx + 1 else 0
            wet = ap1Val

            // All-pass diffuser 2
            val ap2Out = ap2Buf[ap2Idx]
            val ap2Val = -wet * ap2Gain + ap2Out
            ap2Buf[ap2Idx] = wet + ap2Out * ap2Gain
            ap2Idx = if (ap2Idx + 1 < ap2Len) ap2Idx + 1 else 0
            wet = ap2Val

            val mixed = dry * 0.84f + early * 0.26f + wet * 0.21f
            output[i] = mixed
            val a = abs(mixed)
            if (a > peak) peak = a
        }

        // Stage 4: Warm normalization + soft-knee limiting + click-free fade-in & smooth reverb tail fade-out
        val gain = (0.90f / peak).coerceIn(0.45f, 2.2f)
        val fadeInSamples = (sampleRate * 0.010f).toInt().coerceAtMost(outLen / 8)
        val fadeOutSamples = (sampleRate * 0.070f).toInt().coerceAtMost(outLen / 4)

        val pcmByteSize = outLen * 2
        val outBuffer = ByteBuffer.allocate(44 + pcmByteSize).order(ByteOrder.LITTLE_ENDIAN)
        outBuffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        outBuffer.putInt(36 + pcmByteSize)
        outBuffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        outBuffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        outBuffer.putInt(16)
        outBuffer.putShort(1) // PCM
        outBuffer.putShort(1) // Mono
        outBuffer.putInt(sampleRate)
        outBuffer.putInt(sampleRate * 2)
        outBuffer.putShort(2)
        outBuffer.putShort(16)
        outBuffer.put("data".toByteArray(Charsets.US_ASCII))
        outBuffer.putInt(pcmByteSize)

        for (i in 0 until outLen) {
            var env = 1f
            if (fadeInSamples > 0 && i < fadeInSamples) {
                env = i.toFloat() / fadeInSamples
            } else if (fadeOutSamples > 0 && i > outLen - fadeOutSamples) {
                env = (outLen - i).toFloat() / fadeOutSamples
            }
            var s = output[i] * gain * env
            // Gentle studio soft-knee saturation for warm analog tone without harsh digital clipping
            if (abs(s) > 0.85f) {
                s = (0.85f + 0.14f * tanh(((abs(s) - 0.85f) / 0.14f).toDouble()).toFloat()) *
                    if (s >= 0f) 1f else -1f
            }
            val clamped = s.coerceIn(-0.99f, 0.99f)
            outBuffer.putShort((clamped * 32767f).roundToInt().toShort())
        }

        outputWav.writeBytes(outBuffer.array())
        return true
    }

    private fun applyPeakingBiquadInPlace(
        samples: FloatArray,
        sampleRate: Int,
        centerHz: Float,
        gainDb: Float,
        q: Float
    ) {
        if (centerHz >= sampleRate * 0.44f || q <= 0f) return
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * centerHz / sampleRate
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)

        val b0 = 1.0 + alpha * a
        val b1 = -2.0 * cosW0
        val b2 = 1.0 - alpha * a
        val a0 = 1.0 + alpha / a
        val a1 = -2.0 * cosW0
        val a2 = 1.0 - alpha / a

        val nb0 = (b0 / a0).toFloat()
        val nb1 = (b1 / a0).toFloat()
        val nb2 = (b2 / a0).toFloat()
        val na1 = (a1 / a0).toFloat()
        val na2 = (a2 / a0).toFloat()

        var x1 = 0f
        var x2 = 0f
        var y1 = 0f
        var y2 = 0f
        for (i in samples.indices) {
            val x0 = samples[i]
            val y0 = nb0 * x0 + nb1 * x1 + nb2 * x2 - na1 * y1 - na2 * y2
            x2 = x1
            x1 = x0
            y2 = y1
            y1 = y0
            samples[i] = y0
        }
    }

    private fun applyHighShelfBiquadInPlace(
        samples: FloatArray,
        sampleRate: Int,
        cutoffHz: Float,
        gainDb: Float,
        q: Float
    ) {
        if (cutoffHz >= sampleRate * 0.44f || q <= 0f) return
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * cutoffHz / sampleRate
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha

        val b0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)
        val b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
        val b2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)
        val a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
        val a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
        val a2 = (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha

        val nb0 = (b0 / a0).toFloat()
        val nb1 = (b1 / a0).toFloat()
        val nb2 = (b2 / a0).toFloat()
        val na1 = (a1 / a0).toFloat()
        val na2 = (a2 / a0).toFloat()

        var x1 = 0f
        var x2 = 0f
        var y1 = 0f
        var y2 = 0f
        for (i in samples.indices) {
            val x0 = samples[i]
            val y0 = nb0 * x0 + nb1 * x1 + nb2 * x2 - na1 * y1 - na2 * y2
            x2 = x1
            x1 = x0
            y2 = y1
            y1 = y0
            samples[i] = y0
        }
    }

    /**
     * Converts an ordered sequence of Arabic words into a clean, connected Classical Arabic phrase
     * with authentic Arabic Waqf (pause) cadence on clause/phrase endings while preserving standard
     * Arabic dictionary orthography so Android's Arabic TTS reads every word with rich Arabic tone.
     */
    private fun buildTajweedConnectedPhrase(
        window: List<ArabicWordToken>
    ): Pair<String, List<PhraseWordSpan>> {
        if (window.isEmpty()) return "" to emptyList()

        val hadStrongWaqfFlags = BooleanArray(window.size) { idx ->
            idx < window.lastIndex && (
                window[idx].hasTrailingPause ||
                    WAQF_PAUSE_MARKS_REGEX.containsMatchIn(window[idx].text)
                )
        }

        val normalizedWords = Array(window.size) { idx ->
            val isStartOfClause = idx == 0 || hadStrongWaqfFlags[idx - 1]
            val isEndOfClause = idx == window.lastIndex || hadStrongWaqfFlags[idx]
            val base = normalizeWordWithTajweedRules(window[idx].text, isPhraseStart = isStartOfClause)
            if (isEndOfClause && base.isNotEmpty()) applyClassicalArabicWaqf(base) else base
        }

        val sb = StringBuilder()
        val spans = ArrayList<PhraseWordSpan>(window.size)

        for (idx in normalizedWords.indices) {
            val spokenWord = normalizedWords[idx]
            if (spokenWord.isNotEmpty()) {
                if (sb.isNotEmpty()) {
                    sb.append(' ')
                }
                val start = sb.length
                sb.append(spokenWord)
                val end = sb.length
                spans.add(PhraseWordSpan(posInWindow = idx, startOffset = start, endOffset = end))
                if (hadStrongWaqfFlags[idx]) {
                    sb.append(" ،")
                }
            }
        }
        // Sentence-final Arabic full stop gives natural falling Classical Arabic melodic cadence
        if (sb.isNotEmpty()) {
            sb.append('.')
        }
        return sb.toString() to spans
    }

    /**
     * Applies authentic Classical Arabic Waqf (pause) rules to the final word of a clause or phrase
     * without mutating Arabic dictionary letters:
     * - Taa Marbutah (ة) drops trailing vowel/tanween so Arabic TTS naturally stops with soft Ha.
     * - Tanween Fath (اً / ًى) becomes Madd al-'Iwad (ا / ى).
     * - 3+ letter words ending in a short vowel or Tanween Damm/Kasr settle cleanly onto Sukoon (ْ).
     */
    private fun applyClassicalArabicWaqf(word: String): String {
        val trimmed = word.trim()
        if (trimmed.isEmpty()) return trimmed

        // 1. Taa Marbutah at Waqf: strip trailing short vowels/tanween (keep ة dictionary spelling)
        if (TRAILING_TAA_MARBUTAH_WAQF_REGEX.containsMatchIn(trimmed)) {
            return trimmed.replace(TRAILING_TAA_MARBUTAH_WAQF_REGEX, "ة")
        }

        // 2. Madd al-'Iwad: Tanween Fath before final Alif or Alif Maqsurah (عَلِيمًا -> عَلِيمَا)
        if (TRAILING_TANWEEN_FATH_ALIF_REGEX.containsMatchIn(trimmed)) {
            return trimmed.replace(TRAILING_TANWEEN_FATH_ALIF_REGEX, "\u064E$1")
        }
        if (TRAILING_ALIF_TANWEEN_FATH_REGEX.containsMatchIn(trimmed)) {
            return trimmed.replace(TRAILING_ALIF_TANWEEN_FATH_REGEX, "ا")
        }

        // 3. Regular 3+ core-letter Arabic word ending in short vowel / Tanween Damm / Tanween Kasr -> Waqf Sukoon
        val coreLetters = trimmed.count { isArabicCoreLetter(it) }
        if (coreLetters < 3) return trimmed

        val lastChar = trimmed.last()
        val isDroppableFinalVowel = lastChar == '\u064E' || // Fatha
            lastChar == '\u064F' || // Damma
            lastChar == '\u0650' || // Kasra
            lastChar == '\u064C' || // Tanween Damm
            lastChar == '\u064D'    // Tanween Kasr
        if (!isDroppableFinalVowel) return trimmed

        val withoutVowel = trimmed.dropLast(1)
        if (withoutVowel.isEmpty()) return trimmed
        val prevChar = withoutVowel.last()

        // If the final consonant carries a Shaddah, drop only the trailing short vowel cleanly
        if (prevChar == '\u0651') {
            return withoutVowel
        }
        // Do not place Sukoon on weak/long-vowel letters (ا ى و ي)
        if (!isArabicCoreLetter(prevChar) || prevChar == 'ا' || prevChar == 'ى' || prevChar == 'و' || prevChar == 'ي') {
            return trimmed
        }
        return "$withoutVowel\u0652"
    }

    private fun normalizeWordWithTajweedRules(rawWord: String, isPhraseStart: Boolean): String {
        var w = rawWord
            .replace(WAQF_PAUSE_MARKS_REGEX, "")
            .trim()
        if (w.isEmpty()) return ""

        // 0. Normalize Farsi/Urdu Arabic codepoints used in Dua & Ziyarat JSONs to canonical Arabic letters
        w = w
            .replace("\uFDF2", "اللَّه")
            .replace('\u06CC', '\u064A') // Farsi Yeh ی -> Arabic Ya ي
            .replace('\u06A9', '\u0643') // Keheh ک -> Arabic Kaf ك
            .replace('\u06C1', '\u0647') // Heh Goal ہ -> Arabic Ha ه
            .replace('\u06BE', '\u0647') // Heh Doachashmee ھ -> Arabic Ha ه
            .replace('\u06C3', '\u0629') // Teh Marbuta Goal ۃ -> Arabic Taa Marbutah ة
            .replace('\u0672', '\u0623') // Alef with wavy hamza ٲ -> أ
            .replace('\uFE7E', '\u0652') // Presentation form Sukoon -> standard Sukoon ْ

        // Ensure Shaddah precedes its vowel/tanween when typed in reverse order
        if (w.contains('\u0651')) {
            w = w.replace(VOWEL_BEFORE_SHADDAH_REGEX, "\u0651$1")
        }

        // 1. Check Huruf al-Muqatta'at (disconnected Quranic initials like الٓمٓ, كٓهيعٓصٓ, يسٓ, طه)
        if (w.contains('ٓ') || w == "طه" || w == "طس" || w == "حم" || w == "الر" || w == "المر") {
            val bareLetters = w.replace(ARABIC_DIACRITICS_REGEX, "")
            val muqattaatExpanded = HURUF_MUQATTAAT_MAP[bareLetters]
            if (muqattaatExpanded != null && (w.contains('ٓ') || bareLetters == "طه" || bareLetters == "الر" || bareLetters == "المر")) {
                return muqattaatExpanded
            }
        }

        // 2. Convert Uthmani Sukoon (\u06E1 ۡ) to standard Sukoon (\u0652 ْ) before stripping ornaments
        w = w.replace('\u06E1', '\u0652')

        // 2b. Strip Indo-Pak explicit Sukoon (\u0652 ْ) from long-vowel Madd letters (ـُوْ, ـِيْ, ـَاْ)
        //     so TTS holds full 2-harakah Madd vowels (e.g. رَسُوْلِ -> رَسُولِ, الرَّحِيْمِ -> الرَّحِيمِ, إِنِّيْ -> إِنِّي)
        w = w
            .replace("\u064F\u0648\u0652", "\u064F\u0648")
            .replace("\u0650\u064A\u0652", "\u0650\u064A")
            .replace("\u064E\u0627\u0652", "\u064E\u0627")

        // 3. Uthmani Seen-over-Sad (\u06DC ۜ / \u06E3 ۣ) -> pronounced as Seen (س)
        w = w
            .replace("ص\u06DC", "س")
            .replace("ص\u06E3", "س")

        // 4. Uthmani Iqlab small Meem (\u06E2 ۢ): Noon Sakinah or Tanween before Ba turns into Meem Sakinah (مْ)
        if (w.contains('\u06E2')) {
            w = w
                .replace("ن\u0652\u06E2", "مْ")
                .replace("ن\u06E2\u0652", "مْ")
                .replace("ن\u06E2", "مْ")
                .replace("\u064B\u06E2", "\u064Eمْ")
                .replace("\u064C\u06E2", "\u064Fمْ")
                .replace("\u064D\u06E2", "\u0650مْ")
                .replace("\u06E2", "")
        }

        // 5. Uthmani Silent Letters marked with Sifr Mustadir (\u06DF ۟) or Sifr Mustatil (\u06E0 ۠)
        if (w.contains('\u06DF') || w.contains('\u06E0')) {
            w = w
                .replace("أُو\u06DF", "أُو")
                .replace("ا۟", "")
                .replace("و\u06DF", "")
                .replace("أَنَا\u06E0", if (isPhraseStart) "أَنَا" else "أَنَ")
                .replace("\u06DF", "")
                .replace("\u06E0", "")
        }

        // 6. Strip remaining non-phonetic Uthmani ornaments & tatweel
        w = w
            .replace(SILENT_UTHMANI_MARKS_REGEX, "")
            .replace("\u06DC", "")
            .replace("\u06E3", "")
            .trim()
        if (w.isEmpty()) return ""

        // 7. Normalize Uthmani detached/chairless Hamza combinations
        w = w
            .replace("ـَٔا", "آ")
            .replace("ءَا", "آ")
            .replace("ءَآ", "آ")
            .replace("ـَٔ", "أَ")
            .replace("ـِٔ", "إِ")
            .replace("ـُٔ", "أُ")
            .replace("ـْٔ", "أْ")
            .replace("يْـٔ", "يْئ")
            .replace("ىْـٔ", "يْئ")
            .replace("ِءُ", "ِئُ")
            .replace("ِءَ", "ِئَ")
            .replace("ِءِ", "ِئِ")

        // 8. Canonical Standard Arabic spellings for core dictionary words with Standing Fatha (ٰ),
        //    Standing Kasra (ٖ), and Inverted Damma (ٗ) so Arabic TTS recognizes every word natively!
        w = w
            .replace("لَّٰه", "لَّه")
            .replace("لّٰه", "لَّه")
            .replace("لّٰه", "لَّه")
            .replace("رَّحْمَٰن", "رَّحْمَن")
            .replace("رَّحْمٰن", "رَّحْمَن")
            .replace("إِلَٰه", "إِلَه")
            .replace("إِلٰه", "إِلَه")
            .replace("اِلٰه", "إِلَه")
            .replace("ذَٰلِك", "ذَلِك")
            .replace("ذٰلِك", "ذَلِك")
            .replace("هَٰذَا", "هَذَا")
            .replace("هٰذَا", "هَذَا")
            .replace("هَٰذِه", "هَذِه")
            .replace("هٰذِه", "هَذِه")
            .replace("هَٰؤُلَا", "هَؤُلَا")
            .replace("هٰٓؤُلَا", "هَؤُلَا")
            .replace("هٰؤُلَا", "هَؤُلَا")
            .replace("لَٰكِن", "لَكِن")
            .replace("لٰكِن", "لَكِن")
            .replace("أُولَٰئِك", "أُولَئِك")
            .replace("أُولٰئِك", "أُولَئِك")
            .replace("سَمَٰوَٰت", "سَمَاوَات")
            .replace("سَمٰوٰت", "سَمَاوَات")
            .replace("سَمَٰوَات", "سَمَاوَات")
            .replace("سَمٰوَات", "سَمَاوَات")
            .replace("صَلَوٰة", "صَلَاة")
            .replace("صَلٰوة", "صَلَاة")
            .replace("زَكَوٰة", "زَكَاة")
            .replace("زَكٰوة", "زَكَاة")
            .replace("حَيَوٰة", "حَيَاة")
            .replace("حَيٰوة", "حَيَاة")
            .replace("غَدَوٰة", "غَدَاة")
            .replace("مِشْكَوٰة", "مِشْكَاة")
            .replace("مَنَوٰة", "مَنَاة")
            .replace("رِّبَوٰا", "رِّبَا")
            .replace("رَبَوٰا", "رَبَا")
            .replace("وَٰة", "اة")
            .replace("وٰة", "اة")
            .replace(DAGGER_ALIF_BEFORE_MAQSURAH_REGEX, "\u064E\u0649") // عَلٰى -> عَلَى, مُوسٰى -> مُوسَى
            .replace("ىٰٓ", "ى")
            .replace("ىٰ", "ى")
            .replace("ا\u064E\u0670", "آ")
            .replace("اٰ", "آ")
            .replace(STANDING_FATHA_WITH_OR_WITHOUT_FATHA_REGEX, "\u064E\u0627") // سُبْحٰنَ -> سُبْحَانَ, مَلٰئِكَة -> مَلَائِكَة
            .replace(STANDING_KASRA_REGEX, "\u0650") // بِهٖ -> بِهِ, رَبِّهٖ -> رَبِّهِ
            .replace(INVERTED_DAMMA_REGEX, "\u064F") // لَهٗ -> لَهُ, عَبْدُهٗ -> عَبْدُهُ
            .replace("\u064E\u0622", "\u064E\u0627") // الْبَلَآءُ -> الْبَلَاءُ, جَآءَ -> جَاءَ
            .replace("ۥ", "و")
            .replace("ۦ", "ي")
            .replace("\u0653", "")
            .replace("اا", "ا")

        // 9. Fix Uthmani dotless Ya (ى \u0649) where standard Arabic requires dotted Ya (ي \u064A)
        w = w
            .replace("\u0650\u0649", "\u0650\u064A")
            .replace(DOTLESS_YA_WITH_VOWEL_REGEX, "\u064A$1")

        // 9b. Fix Indo-Pak definite article اَل -> ال and explicit erroneous Sukoon on Lam Shamsiyyah (الْطَاهِرِين -> الطَّاهِرِين)
        w = w
            .replace(PROCLITIC_AL_FATHA_REGEX, "$1ال")
            .replace(LAM_SHAMSIYYAH_ERRONEOUS_SUKOON_REGEX, "$1ال$2\u0651")

        // 9c. Fix Indo-Pak chairless initial اِ and اُ in Duas & Ziyarats
        if (w.startsWith("ا\u0650")) {
            w = if (!isPhraseStart && INDO_PAK_WASL_PREFIXES.any { w.startsWith(it) }) {
                "ا" + w.substring(2)
            } else {
                "إِ" + w.substring(2)
            }
        } else if (w.startsWith("ا\u064F")) {
            w = if (!isPhraseStart && hasDammaOnThirdCoreLetter(w)) {
                "ا" + w.substring(2)
            } else {
                "أُ" + w.substring(2)
            }
        }

        // 10. Apply Hamzat al-Wasl (ٱ) normalization
        if (w.contains('ٱ')) {
            w = w.replace("لِٱل", "لِل")
            if (isPhraseStart && w.startsWith('ٱ')) {
                w = when {
                    w.startsWith("ٱل") -> "ال" + w.substring(2)
                    HAMZAT_WASL_NOMINAL_KASRA.any { w.startsWith(it) } -> "إِ" + w.substring(1)
                    hasDammaOnThirdCoreLetter(w) -> "أُ" + w.substring(1)
                    else -> "إِ" + w.substring(1)
                }
            }
            w = w.replace('ٱ', 'ا')
        }

        // 11. Restore explicit Sukoon on Uthmani unvoweled medial Noon Sakinah before Ikhfa'/Izhar consonants
        w = w.replace(UNVOWELED_MEDIAL_NOON_IKHFA_REGEX, "$1نْ")

        // 12. Collapse any duplicate consecutive diacritics (e.g. \u0651\u0651 -> \u0651) and re-normalize Shaddah order
        if (w.contains('\u0651')) {
            w = w.replace(VOWEL_BEFORE_SHADDAH_REGEX, "\u0651$1")
        }
        w = w.replace(DUPLICATE_DIACRITIC_REGEX, "$1")

        return w.trim()
    }

    /**
     * Checks whether an initial Hamzat al-Wasl verb has an original Damma (\u064F) on its 3rd core letter
     * (e.g. ٱعْبُدُوا, ٱسْجُدُوا, ٱذْكُرُوا, ٱسْكُنْ, ٱدْعُ, ٱنظُرْ, ٱتْلُ), requiring "أُ" on Ibtida'.
     */
    private fun hasDammaOnThirdCoreLetter(word: String): Boolean {
        var coreIdx = 0
        var i = 0
        while (i < word.length) {
            val ch = word[i]
            if (isArabicCoreLetter(ch)) {
                coreIdx++
                if (coreIdx == 3) {
                    var j = i + 1
                    while (j < word.length && !isArabicCoreLetter(word[j])) {
                        if (word[j] == '\u064F') return true
                        j++
                    }
                    return false
                }
            }
            i++
        }
        return false
    }

    private fun runProportionalVisualHighlightForBatch(
        sessionId: Int,
        batch: OrderedClauseBatch,
        shouldStopEarly: () -> Boolean
    ) {
        fallbackCadenceJob?.cancel()
        fallbackCadenceJob = scope.launch {
            for (localIdx in batch.tokens.indices) {
                if (sessionCounter.get() != sessionId || shouldStopEarly()) return@launch
                val globalPos = batch.globalStartIdx + localIdx
                val cur = _state.value
                if (cur.words.isNotEmpty() && globalPos in cur.words.indices) {
                    _state.value = cur.copy(activePosInWindow = globalPos, isPlaying = true)
                }
                val durationMs = estimateArabicWordDurationMs(batch.tokens[localIdx].text)
                delay(durationMs)
            }
        }
    }

    private fun runVisualFallbackCadence(
        sessionId: Int,
        window: List<ArabicWordToken>
    ) {
        fallbackCadenceJob?.cancel()
        fallbackCadenceJob = scope.launch {
            for (idx in window.indices) {
                if (sessionCounter.get() != sessionId) return@launch
                _state.value = _state.value.copy(
                    activePosInWindow = idx,
                    isPlaying = true
                )
                delay(estimateArabicWordDurationMs(window[idx].text))
            }
            if (sessionCounter.get() == sessionId) {
                _state.value = RecitationWindowState()
            }
        }
    }

    private fun estimateArabicWordDurationMs(word: String): Long {
        val coreCount = word.count { isArabicCoreLetter(it) }.coerceAtLeast(1)
        val hasMadd = word.contains('آ') || word.contains('ٓ') || word.contains('ٰ')
        val hasShaddah = word.contains('ّ')
        // Calibrated to match TARTIL_SPEECH_RATE (0.67f) natural recitation speed
        return (410L + coreCount * 78L + (if (hasMadd) 168L else 0L) + (if (hasShaddah) 78L else 0L))
            .coerceIn(470L, 1250L)
    }

    private fun requestAudioFocus() {
        val ctx = appContext ?: return
        runCatching {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setOnAudioFocusChangeListener { change ->
                        if (change == AudioManager.AUDIOFOCUS_LOSS) {
                            stopAndDismiss()
                        }
                    }
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonAudioFocus() {
        val ctx = appContext ?: return
        runCatching {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
    }

    /**
     * Produces a crystal-clear, connected Tartil WAV file for a standalone Arabic paragraph
     * (used as exact text-aligned recitation for multi-paragraph Duas lacking verified per-paragraph
     * timestamps). Media3 ExoPlayer plays, caches, pauses, and resumes the generated WAV cleanly.
     */
    suspend fun synthesizeParagraphMaleBaritoneWav(
        context: Context,
        arabicParagraph: String,
        targetWavFile: File
    ): Boolean {
        val app = context.applicationContext
        appContext = app

        if (!isTtsReady || tts == null) {
            ensureInitialized(app)
            var waited = 0
            while ((!isTtsReady || tts == null) && waited < 4000) {
                delay(80L)
                waited += 80
            }
        }
        val engine = tts ?: return false
        if (!selectedVoiceIsConfirmedMale || !hasArabicTtsVoice) {
            configureMisharyStyleVoice(engine)
        }
        if (!hasArabicTtsVoice) return false

        val tokens = tokenizeArabicWords(arabicParagraph)
        if (tokens.isEmpty()) return false
        val (fullPhrase, _) = buildTajweedConnectedPhrase(tokens)
        if (fullPhrase.isBlank()) return false

        // Keep synthesis bounded to clean clause chunks so TTS synthesis never times out on long paragraphs
        val clauses = splitArabicPhraseIntoClauses(fullPhrase, maxCharsPerClause = 240)
        if (clauses.isEmpty()) return false

        val tempDir = File(app.cacheDir, "mishary_tts_dsp").apply { if (!exists()) mkdirs() }
        val rawChunkWavs = mutableListOf<File>()
        try {
            for ((idx, clause) in clauses.withIndex()) {
                val rawWav = File(tempDir, "para_${System.nanoTime()}_$idx.wav")
                val uttId = "para_synth_${System.nanoTime()}_$idx"
                val ok = withTimeoutOrNull(7_000L) {
                    suspendCancellableCoroutine<Boolean> { cont ->
                        var done = false
                        fun complete(res: Boolean) {
                            if (done) return
                            done = true
                            if (cont.isActive) cont.resume(res)
                        }
                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {}
                            override fun onDone(utteranceId: String?) {
                                if (utteranceId == uttId) complete(true)
                            }
                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                if (utteranceId == uttId) complete(false)
                            }
                            override fun onError(utteranceId: String?, errorCode: Int) {
                                if (utteranceId == uttId) complete(false)
                            }
                        })
                        runCatching {
                            engine.stop()
                            engine.setPitch(if (selectedVoiceIsConfirmedMale) CLEAR_MALE_PITCH else CLEAR_DEFAULT_PITCH)
                            engine.setSpeechRate(TARTIL_SPEECH_RATE)
                        }
                        val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f) }
                        if (engine.synthesizeToFile(clause, params, rawWav, uttId) != TextToSpeech.SUCCESS) {
                            complete(false)
                        }
                        cont.invokeOnCancellation {
                            done = true
                            runCatching { engine.stop() }
                        }
                    }
                } ?: false
                if (!ok || !rawWav.exists() || rawWav.length() < 1024L) {
                    return false
                }
                rawChunkWavs.add(rawWav)
            }

            val mergedRaw = File(tempDir, "para_merged_${System.nanoTime()}.wav")
            try {
                if (!mergePcmWavs(rawChunkWavs, mergedRaw)) return false
                return withContext(Dispatchers.Default) {
                    transformWavToMaleBaritone(mergedRaw, targetWavFile, 1.0f)
                }
            } finally {
                runCatching { mergedRaw.delete() }
            }
        } finally {
            rawChunkWavs.forEach { runCatching { it.delete() } }
        }
    }

    private fun splitArabicPhraseIntoClauses(phrase: String, maxCharsPerClause: Int): List<String> {
        if (phrase.length <= maxCharsPerClause) return listOf(phrase)
        val out = mutableListOf<String>()
        var remaining = phrase.trim()
        while (remaining.length > maxCharsPerClause) {
            var splitAt = -1
            for (i in maxCharsPerClause downTo (maxCharsPerClause / 3)) {
                val ch = remaining[i]
                if (ch == '،' || ch == '؛' || ch == '.') {
                    splitAt = i + 1
                    break
                }
                if (splitAt < 0 && ch.isWhitespace()) {
                    splitAt = i
                }
            }
            if (splitAt <= 0) splitAt = maxCharsPerClause
            out.add(remaining.substring(0, splitAt).trim())
            remaining = remaining.substring(splitAt).trim()
        }
        if (remaining.isNotEmpty()) out.add(remaining)
        return out
    }

    private fun mergePcmWavs(parts: List<File>, outputWav: File): Boolean {
        if (parts.isEmpty()) return false
        if (parts.size == 1) {
            parts.first().copyTo(outputWav, overwrite = true)
            return true
        }
        var sampleRate = 0
        var channels = 0
        var bitsPerSample = 0
        val pcmChunks = mutableListOf<ByteArray>()
        var totalPcmBytes = 0

        for ((partIdx, file) in parts.withIndex()) {
            val bytes = runCatching { file.readBytes() }.getOrNull() ?: return false
            if (bytes.size < 44) return false
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            var pos = 12
            var fmtRate = 0
            var fmtCh = 0
            var fmtBits = 0
            var dataOff = -1
            var dataLen = 0
            while (pos + 8 <= bytes.size) {
                val tag = String(bytes, pos, 4, Charsets.US_ASCII)
                val size = bb.getInt(pos + 4)
                val dataPos = pos + 8
                if (size < 0 || dataPos + size > bytes.size) break
                if (tag == "fmt " && size >= 16) {
                    fmtCh = bb.getShort(dataPos + 2).toInt() and 0xFFFF
                    fmtRate = bb.getInt(dataPos + 4)
                    fmtBits = bb.getShort(dataPos + 14).toInt() and 0xFFFF
                } else if (tag == "data") {
                    dataOff = dataPos
                    dataLen = size
                    break
                }
                pos = dataPos + size + (size and 1)
            }
            if (dataOff < 0 || dataLen <= 0 || fmtRate <= 0 || fmtBits != 16) return false
            if (sampleRate == 0) {
                sampleRate = fmtRate
                channels = fmtCh
                bitsPerSample = fmtBits
            } else if (fmtRate != sampleRate || fmtCh != channels || fmtBits != bitsPerSample) {
                return false
            }
            val chunk = bytes.copyOfRange(dataOff, dataOff + dataLen)
            pcmChunks.add(chunk)
            totalPcmBytes += chunk.size

            // Add a natural 140ms breath pause between clause chunks
            if (partIdx < parts.lastIndex) {
                val pauseFrames = (sampleRate * 0.14f).toInt()
                val silenceBytes = ByteArray(pauseFrames * channels * 2)
                pcmChunks.add(silenceBytes)
                totalPcmBytes += silenceBytes.size
            }
        }

        if (totalPcmBytes <= 0 || sampleRate <= 0) return false
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + totalPcmBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(sampleRate * channels * 2)
            putShort((channels * 2).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(totalPcmBytes)
        }
        outputWav.outputStream().use { out ->
            out.write(header.array())
            pcmChunks.forEach { out.write(it) }
        }
        return true
    }
}
