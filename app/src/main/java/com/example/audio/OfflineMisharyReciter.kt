package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaPlayer
import android.media.PlaybackParams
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
import java.io.File
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Selectable TTS Speech Voice Model:
 * - [MALE]: Our custom-coded locked Male Arabic Tajweed TTS model (`pitch = 1.0f`, `speed = 0.67f`).
 * - [FEMALE]: Grok's `speak-arabic.ts` + `tajweed-speech.ts` model with dynamic Madd speed (`0.58f` / `0.70f` / `0.86f`).
 */
enum class TtsVoiceGender {
    MALE,
    FEMALE;

    companion object {
        fun fromKey(key: String?): TtsVoiceGender {
            return if (key.equals("FEMALE", ignoreCase = true)) FEMALE else MALE
        }
    }
}

/**
 * Single Arabic word token with its exact character span inside a Mushaf/Dua block
 * and optional Surah/Ayah/word metadata for fluent word-by-word Quran recitation.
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
 * Spoken word descriptor (ported from speak-arabic.ts `SpokenWord`).
 */
data class SpokenWord(
    val text: String,
    val surah: Int? = null,
    val ayah: Int? = null,
    val word: Int? = null
)

/**
 * Live state for inline Arabic word highlighting across the active window.
 */
data class RecitationWindowState(
    val sourceKey: String = "",
    val words: List<ArabicWordToken> = emptyList(),
    val selectedPosInWindow: Int = -1,
    val activePosInWindow: Int = -1,
    val isPlaying: Boolean = false
)

/**
 * Dual-Engine Arabic Reciter supporting both:
 * 1. **MALE Mode** (`TtsVoiceGender.MALE`):
 *    Our custom-coded locked Male Arabic Tajweed TTS model (`ar-xa-x-are` / `ar-xa-x-arz`,
 *    comprehensive Classical Arabic + Indo-Pak Tajweed normalization, `pitch = 1.0f`, `speed = 0.67f`).
 * 2. **FEMALE Mode** (`TtsVoiceGender.FEMALE`):
 *    Grok's `speak-arabic.ts` + `tajweed-speech.ts` model (`TajweedSpeechShaper.shapeTajweedPhrase`
 *    with dynamic Madd speed `0.58f` / `0.70f` / `0.86f`, QuranCDN WBW silence-trimmed 18ms crossfade,
 *    Google Translate female Arabic TTS MP3, and female Arabic Android TTS offline fallback).
 */
object OfflineMisharyReciter {

    private data class DecodedPcmClip(
        val samples: FloatArray,
        val sampleRate: Int
    )

    private data class JoinedPcmPhrase(
        val samples: FloatArray,
        val sampleRate: Int,
        val wordEndMs: IntArray
    )

    private data class PhraseWordSpan(
        val posInWindow: Int,
        val startOffset: Int,
        val endOffset: Int
    )

    private data class OrderedClauseBatch(
        val globalStartIdx: Int,
        val tokens: List<ArabicWordToken>,
        val phraseText: String,
        val wordSpans: List<PhraseWordSpan>
    )

    private const val PREFS_NAME = "noor_tts_voice_prefs"
    private const val KEY_VOICE_GENDER = "tts_voice_gender"

    private val _state = MutableStateFlow(RecitationWindowState())
    val state: StateFlow<RecitationWindowState> = _state.asStateFlow()

    private val _voiceGenderState = MutableStateFlow(TtsVoiceGender.MALE)
    val voiceGenderState: StateFlow<TtsVoiceGender> = _voiceGenderState.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val seqCounter = AtomicInteger(0)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val clipCacheLock = Any()
    private val clipCache = object : LinkedHashMap<String, DecodedPcmClip>(96, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, DecodedPcmClip>?): Boolean {
            return size > 120
        }
    }

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var voicesReady: Boolean = false

    @Volatile
    private var isTtsInitializing: Boolean = false

    @Volatile
    private var hasArabicTtsVoice: Boolean = false

    @Volatile
    private var lockedMaleVoice: Voice? = null

    @Volatile
    private var lockedFemaleVoice: Voice? = null

    @Volatile
    private var lockedOfflineMaleVoice: Voice? = null

    @Volatile
    private var lockedOfflineFemaleVoice: Voice? = null

    @Volatile
    private var audioFocusRequest: AudioFocusRequest? = null

    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null

    @Volatile
    private var onExternalAudioStopCallback: (() -> Unit)? = null

    private var activeJob: Job? = null
    private var fallbackCadenceJob: Job? = null
    private var pendingMaleInvocation: (() -> Unit)? = null

    private var lastSourceKey: String = ""
    private var lastHitIndex: Int = -1

    // MALE Model parameters (our custom-coded locked Male Arabic Tajweed TTS)
    private const val MALE_TARTIL_SPEECH_RATE = 0.67f
    private const val MALE_CLEAR_PITCH = 1.0f

    // FEMALE Model parameters (Grok's speak-arabic.ts + tajweed-speech.ts)
    private const val FEMALE_FALLBACK_TTS_RATE = 0.68f
    private const val FEMALE_FALLBACK_TTS_PITCH = 1.0f

    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private val BISMILLAH_SKELETON = listOf("بسم", "الله", "الرحمن", "الرحيم")
    private val ARABIC_DIACRITICS_REGEX =
        Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u200C-\\u200F\\u2060]")
    private val WAQF_PAUSE_MARKS_REGEX = Regex("[\\u06D6\\u06D7\\u06D8\\u06DA]")
    private val SILENT_UTHMANI_MARKS_REGEX =
        Regex("[\\u06D9\\u06DB\\u06DD\\u06DE\\u06E4\\u06E7-\\u06ED\\u06E9\\uFD3E\\uFD3F\\uFFFC\\u2060\\u200E\\u200F\\u0640]")
    private val PURE_NON_LETTER_REGEX =
        Regex("^[\\s\\p{Punct}\\d٠-٩۰-۹\\u06D6-\\u06ED\\u06DD\\u06DE\\u06E9\\uFD3E\\uFD3F\\uFFFC\\u2060\\u200E\\u200F،؛؟]+$")
    private val HAMZAT_WASL_NOMINAL_KASRA = listOf("ٱبْن", "ٱبْنَت", "ٱثْن", "ٱمْر", "ٱسْم")
    private val INDO_PAK_WASL_PREFIXES = listOf(
        "اِسْتَ", "اِنْك", "اِنْف", "اِنْق", "اِنْص", "اِنْت", "اِنْش", "اِنْه",
        "اِفْتَ", "اِقْتَ", "اِجْتَ", "اِحْتَ", "اِعتَ", "اِتَّ",
        "اِغْفِر", "اِرْحَم", "اِشْفَع", "اِقْضِ", "اِجْعَل", "اِهْدِ", "اِكْفِ",
        "اِعْصِم", "اِحْفَظ", "اِفْتَح", "اِصْرِف", "اِرزُق", "اِرْزُق",
        "اِسْمُ", "اِسْمِ", "اِسْمَ", "اِبْنُ", "اِبْنِ", "اِبْنَ"
    )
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
     * Updates the active TTS voice model ([TtsVoiceGender.MALE] vs [TtsVoiceGender.FEMALE]),
     * persists it immediately, stops any active recitation, and re-locks the Android TTS voice.
     */
    fun setVoiceGender(context: Context, gender: TtsVoiceGender) {
        val app = context.applicationContext
        appContext = app
        val changed = _voiceGenderState.value != gender
        _voiceGenderState.value = gender
        runCatching {
            app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_VOICE_GENDER, gender.name)
                .apply()
        }
        if (changed) {
            stopAndDismiss()
            onExternalAudioStopCallback?.invoke()
            tts?.let { applyVoiceForActiveGender(it) }
        }
    }

    fun setVoiceGenderByKey(context: Context, key: String) {
        setVoiceGender(context, TtsVoiceGender.fromKey(key))
    }

    fun syncVoiceGenderFromPreferences(context: Context, key: String) {
        val app = context.applicationContext
        appContext = app
        val target = TtsVoiceGender.fromKey(key)
        if (_voiceGenderState.value != target) {
            _voiceGenderState.value = target
            runCatching {
                app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_VOICE_GENDER, target.name)
                    .apply()
            }
            tts?.let { applyVoiceForActiveGender(it) }
        }
    }

    /**
     * Tokenizes Mushaf/Dua/Ziyarat Arabic text into genuine Arabic word tokens while skipping
     * embedded oval Ayah/Dua marker placeholders (`\uFFFC`), standalone waqf signs, and digits.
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
        return ch == '،' || ch == '؛' || ch == '؟' ||
            ch == '.' || ch == ',' || ch == ';' ||
            ch == '?' || ch == '!' || ch == ':' ||
            ch == '\n' || ch == '\r' || ch == '—' || ch == '–' ||
            ch == '\uFFFC' || code == 0x06DD || code == 0x06DE ||
            (code in 0x06D6..0x06DA)
    }

    private fun isSkippableBoundaryChar(ch: Char): Boolean {
        val code = ch.code
        return ch.isWhitespace() ||
            ch == '\u00A0' || ch == '\u2060' ||
            ch == '\u200C' || ch == '\u200D' ||
            ch == '\u200E' || ch == '\u200F' ||
            ch == '\uFFFC' || ch == '\uFD3E' || ch == '\uFD3F' ||
            ch == '،' || ch == '؛' || ch == '؟' ||
            ch == '.' || ch == ',' || ch == ';' || ch == ':' ||
            ch == '!' || ch == '?' || ch == '—' || ch == '–' ||
            ch == '(' || ch == ')' || ch == '[' || ch == ']' ||
            ch == '«' || ch == '»' || ch == '"' ||
            code == 0x06DD || code == 0x06DE
    }

    private fun isArabicCoreLetter(ch: Char): Boolean {
        val c = ch.code
        return (c in 0x0621..0x063A) ||
            (c in 0x0641..0x064A) ||
            c == 0x0671 ||
            c == 0x0672 ||
            (c in 0x067E..0x06D3) ||
            c == 0xFDF2
    }

    /**
     * Warms Android TTS Arabic voices and loads persisted Male/Female voice preference.
     */
    fun ensureInitialized(context: Context) {
        val app = context.applicationContext
        appContext = app

        runCatching {
            val saved = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_VOICE_GENDER, null)
            if (saved != null) {
                _voiceGenderState.value = TtsVoiceGender.fromKey(saved)
            }
        }

        if (voicesReady && tts != null) return
        if (isTtsInitializing) return

        isTtsInitializing = true
        runCatching {
            var engineRef: TextToSpeech? = null
            engineRef = TextToSpeech(app) { status ->
                isTtsInitializing = false
                val activeEngine = engineRef
                if (status == TextToSpeech.SUCCESS && activeEngine != null) {
                    tts = activeEngine
                    configureArabicTtsVoices(activeEngine)
                    voicesReady = true
                    val queued = pendingMaleInvocation
                    pendingMaleInvocation = null
                    queued?.invoke()
                } else {
                    voicesReady = false
                    hasArabicTtsVoice = false
                    val queued = pendingMaleInvocation
                    pendingMaleInvocation = null
                    queued?.invoke()
                }
            }
        }.onFailure {
            isTtsInitializing = false
            voicesReady = false
        }
    }

    fun stopAndDismiss() {
        seqCounter.incrementAndGet()
        pendingMaleInvocation = null
        cancelOngoingAudioInternals()
        abandonAudioFocus()
        _state.value = RecitationWindowState()
    }

    private fun cancelOngoingAudioInternals() {
        activeJob?.cancel()
        activeJob = null
        fallbackCadenceJob?.cancel()
        fallbackCadenceJob = null
        releaseActiveMediaPlayer()
        runCatching { tts?.stop() }
    }

    private fun releaseActiveMediaPlayer() {
        val mp = activeMediaPlayer
        activeMediaPlayer = null
        if (mp != null) {
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
    }

    fun trimMemoryCache() {
        val busy = activeJob?.isActive == true || runCatching { activeMediaPlayer?.isPlaying == true }.getOrDefault(false)
        if (!busy) {
            synchronized(clipCacheLock) {
                clipCache.clear()
            }
        }
    }

    /**
     * Recites the 5-word RTL window (`2 right -> selected -> 2 left`) around the tapped word:
     * - When [TtsVoiceGender.MALE] is active: uses our custom-coded locked Male Arabic Tajweed TTS model
     *   (`pitch = 1.0f`, `speed = 0.67f`).
     * - When [TtsVoiceGender.FEMALE] is active: uses Grok's `speak-arabic.ts` + `tajweed-speech.ts` model
     *   (`TajweedSpeechShaper.shapeTajweedPhrase` with dynamic Madd speed `0.58f` / `0.70f` / `0.86f`).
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

        val cur = _state.value
        if (cur.isPlaying && lastSourceKey == sourceKey && lastHitIndex == hitIdx) {
            stopAndDismiss()
            return
        }

        val startIdx = (hitIdx - 2).coerceAtLeast(0)
        val endIdx = (hitIdx + 2).coerceAtMost(tokens.lastIndex)
        val rawWindow = tokens.subList(startIdx, endIdx + 1).toList()
        val window = enrichBismillahWindowIfApplicable(rawWindow)
        val selectedPos = hitIdx - startIdx

        lastSourceKey = sourceKey
        lastHitIndex = hitIdx

        when (_voiceGenderState.value) {
            TtsVoiceGender.MALE -> {
                reciteWithOurMaleModel(
                    app = app,
                    sourceKey = sourceKey,
                    window = window,
                    selectedPos = selectedPos
                )
            }
            TtsVoiceGender.FEMALE -> {
                val parts = window.map { tok ->
                    SpokenWord(
                        text = tok.text,
                        surah = tok.surahNumber.takeIf { it in 1..114 },
                        ayah = tok.ayahNumber.takeIf { it > 0 },
                        word = (tok.ayahWordIndex + 1).takeIf { tok.ayahWordIndex >= 0 }
                    )
                }
                reciteWithGrokFemaleModel(
                    context = app,
                    sourceKey = sourceKey,
                    window = window,
                    selectedPos = selectedPos,
                    parts = parts
                )
            }
        }
    }

    private fun enrichBismillahWindowIfApplicable(window: List<ArabicWordToken>): List<ArabicWordToken> {
        if (window.size !in 2..4 || window.any { it.surahNumber in 1..114 }) return window
        val skel = window.map {
            it.text
                .replace(ARABIC_DIACRITICS_REGEX, "")
                .replace('ٱ', 'ا')
                .replace('أ', 'ا')
                .replace('إ', 'ا')
                .trim()
        }
        for (startPos in 0..(BISMILLAH_SKELETON.size - window.size)) {
            if (skel == BISMILLAH_SKELETON.subList(startPos, startPos + window.size)) {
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

    // =========================================================================
    // VOICE CONFIGURATION (SEPARATE LOCKED MALE & FEMALE ARABIC VOICES)
    // =========================================================================

    private fun hasInternetConnection(context: Context?): Boolean {
        val ctx = context ?: appContext ?: return true
        return runCatching {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return@runCatching false
            val network = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    private fun buildTtsParams(forceOffline: Boolean): Bundle = Bundle().apply {
        putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        if (forceOffline) {
            putString(TextToSpeech.Engine.KEY_FEATURE_NETWORK_SYNTHESIS, "false")
        }
    }

    private fun configureArabicTtsVoices(engine: TextToSpeech) {
        runCatching {
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            val voices = runCatching { engine.voices }.getOrNull().orEmpty()
            val arabicVoices = voices.filter { v ->
                val lang = v.locale?.language?.lowercase(Locale.ROOT).orEmpty()
                val installed = !v.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
                (lang == "ar" || lang == "ara") && installed
            }
            val offlineArabicVoices = arabicVoices.filter { !it.isNetworkConnectionRequired }

            fun pickBestMale(pool: List<Voice>): Voice? {
                val confirmedMale = pool.filter {
                    isLikelyMaleArabicVoice(it.name) && !isLikelyFemaleArabicVoice(it.name)
                }
                val nonFemale = pool.filter { !isLikelyFemaleArabicVoice(it.name) }
                val candidates = when {
                    confirmedMale.isNotEmpty() -> confirmedMale
                    nonFemale.isNotEmpty() -> nonFemale
                    else -> pool
                }
                return candidates
                    .sortedWith(compareByDescending<Voice> { scoreMaleArabicVoice(it) }.thenBy { it.name })
                    .firstOrNull()
            }

            fun pickBestFemale(pool: List<Voice>): Voice? {
                val confirmedFemale = pool.filter { isLikelyFemaleArabicVoice(it.name) }
                val nonMale = pool.filter { !isLikelyMaleArabicVoice(it.name) }
                val candidates = when {
                    confirmedFemale.isNotEmpty() -> confirmedFemale
                    nonMale.isNotEmpty() -> nonMale
                    else -> pool
                }
                return candidates
                    .sortedWith(compareByDescending<Voice> { scoreFemaleArabicVoice(it) }.thenBy { it.name })
                    .firstOrNull()
            }

            // Always prefer installed offline voices when available so playback never stalls without internet
            lockedOfflineMaleVoice = pickBestMale(offlineArabicVoices)
            lockedOfflineFemaleVoice = pickBestFemale(offlineArabicVoices)
            lockedMaleVoice = lockedOfflineMaleVoice ?: pickBestMale(arabicVoices)
            lockedFemaleVoice = lockedOfflineFemaleVoice ?: pickBestFemale(arabicVoices)

            if (arabicVoices.isNotEmpty()) {
                hasArabicTtsVoice = true
            } else {
                val preferredLocales = listOf(
                    Locale("ar", "SA"),
                    Locale("ar", "XA"),
                    Locale("ar", "KW"),
                    Locale("ar", "EG"),
                    Locale("ar")
                )
                var langAvailable = false
                for (loc in preferredLocales) {
                    if (engine.isLanguageAvailable(loc) >= TextToSpeech.LANG_AVAILABLE) {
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
            }

            applyVoiceForActiveGender(engine, forceOffline = !hasInternetConnection(appContext))
        }
    }

    private fun applyVoiceForActiveGender(
        engine: TextToSpeech,
        customFemaleRate: Float? = null,
        forceOffline: Boolean = false
    ) {
        if (lockedMaleVoice == null && lockedFemaleVoice == null) {
            configureArabicTtsVoices(engine)
        }
        val preferOffline = forceOffline || !hasInternetConnection(appContext)
        runCatching {
            when (_voiceGenderState.value) {
                TtsVoiceGender.MALE -> {
                    val chosen = if (preferOffline) {
                        lockedOfflineMaleVoice ?: lockedMaleVoice
                    } else {
                        lockedMaleVoice ?: lockedOfflineMaleVoice
                    }
                    if (chosen != null && (!preferOffline || !chosen.isNetworkConnectionRequired)) {
                        engine.voice = chosen
                    } else if (chosen != null && !preferOffline) {
                        engine.voice = chosen
                    } else {
                        // Fall back cleanly to a local Arabic locale when only network voices were exposed
                        fallbackToOfflineArabicLocale(engine)
                    }
                    val activeName = runCatching { engine.voice?.name.orEmpty() }.getOrDefault("")
                    val isFemaleFallback = isLikelyFemaleArabicVoice(activeName)
                    engine.setPitch(if (isFemaleFallback) 0.86f else MALE_CLEAR_PITCH)
                    engine.setSpeechRate(MALE_TARTIL_SPEECH_RATE)
                }
                TtsVoiceGender.FEMALE -> {
                    val chosen = if (preferOffline) {
                        lockedOfflineFemaleVoice ?: lockedFemaleVoice
                    } else {
                        lockedFemaleVoice ?: lockedOfflineFemaleVoice
                    }
                    if (chosen != null && (!preferOffline || !chosen.isNetworkConnectionRequired)) {
                        engine.voice = chosen
                    } else if (chosen != null && !preferOffline) {
                        engine.voice = chosen
                    } else {
                        fallbackToOfflineArabicLocale(engine)
                    }
                    val activeName = runCatching { engine.voice?.name.orEmpty() }.getOrDefault("")
                    val isMaleFallback = isLikelyMaleArabicVoice(activeName) && !isLikelyFemaleArabicVoice(activeName)
                    engine.setPitch(if (isMaleFallback) 1.22f else FEMALE_FALLBACK_TTS_PITCH)
                    engine.setSpeechRate(customFemaleRate ?: FEMALE_FALLBACK_TTS_RATE)
                }
            }
        }
    }

    private fun fallbackToOfflineArabicLocale(engine: TextToSpeech) {
        val preferredLocales = listOf(
            Locale("ar", "SA"),
            Locale("ar", "XA"),
            Locale("ar", "KW"),
            Locale("ar", "EG"),
            Locale("ar")
        )
        for (loc in preferredLocales) {
            if (runCatching { engine.isLanguageAvailable(loc) >= TextToSpeech.LANG_AVAILABLE }.getOrDefault(false)) {
                runCatching { engine.language = loc }
                return
            }
        }
        runCatching { engine.setLanguage(Locale("ar", "SA")) }
    }

    private fun scoreMaleArabicVoice(voice: Voice): Int {
        var score = 0
        if (!voice.isNetworkConnectionRequired) score += 220
        val country = voice.locale?.country?.uppercase(Locale.ROOT).orEmpty()
        score += when (country) {
            "KW" -> 68
            "SA" -> 66
            "XA" -> 64
            "AE", "QA", "BH" -> 54
            else -> 30
        }
        val n = voice.name.lowercase(Locale.ROOT)
        if (isLikelyMaleArabicVoice(n) && !isLikelyFemaleArabicVoice(n)) {
            score += 1000
            score += when {
                n.contains("x-are") || n.contains("-are-") || n.endsWith("-are") -> 160
                n.contains("x-arz") || n.contains("-arz-") || n.endsWith("-arz") -> 120
                n.contains("x-arm") || n.contains("-arm-") || n.endsWith("-arm") -> 100
                else -> 50
            }
        } else if (isLikelyFemaleArabicVoice(n)) {
            score -= 1000
        }
        return score
    }

    private fun scoreFemaleArabicVoice(voice: Voice): Int {
        var score = 0
        if (!voice.isNetworkConnectionRequired) score += 220
        val country = voice.locale?.country?.uppercase(Locale.ROOT).orEmpty()
        score += when (country) {
            "SA" -> 68
            "XA" -> 66
            "KW", "AE", "EG" -> 54
            else -> 30
        }
        val n = voice.name.lowercase(Locale.ROOT)
        if (isLikelyFemaleArabicVoice(n)) {
            score += 1000
            score += when {
                n.contains("x-arc") || n.contains("-arc-") || n.endsWith("-arc") -> 160
                n.contains("x-ard") || n.contains("-ard-") || n.endsWith("-ard") -> 140
                else -> 60
            }
        } else if (isLikelyMaleArabicVoice(n)) {
            score -= 1000
        }
        return score
    }

    private fun isLikelyMaleArabicVoice(voiceName: String): Boolean {
        val n = voiceName.lowercase(Locale.ROOT)
        if (isLikelyFemaleArabicVoice(n)) return false
        return n.contains("male") ||
            n.contains("x-are") ||
            n.contains("x-arz") ||
            n.contains("x-arm") ||
            n.contains("x-arg") ||
            n.contains("-are-") ||
            n.contains("-arz-") ||
            n.contains("-arm-") ||
            n.endsWith("-are") ||
            n.endsWith("-arz") ||
            n.endsWith("-arm") ||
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
            n.contains("x-arc") ||
            n.contains("x-ard") ||
            n.contains("x-ari") ||
            n.contains("-arc-") ||
            n.contains("-ard-") ||
            n.endsWith("-arc") ||
            n.endsWith("-ard") ||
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

    // =========================================================================
    // MODEL 1: OUR CUSTOM-CODED LOCKED MALE ARABIC TAJWEED TTS MODEL
    // (Active when TtsVoiceGender.MALE is selected)
    // =========================================================================

    private fun reciteWithOurMaleModel(
        app: Context,
        sourceKey: String,
        window: List<ArabicWordToken>,
        selectedPos: Int
    ) {
        onExternalAudioStopCallback?.invoke()
        val sessionId = seqCounter.incrementAndGet()
        cancelOngoingAudioInternals()

        _state.value = RecitationWindowState(
            sourceKey = sourceKey,
            words = window,
            selectedPosInWindow = selectedPos,
            activePosInWindow = 0,
            isPlaying = true
        )

        if (!voicesReady || tts == null) {
            pendingMaleInvocation = {
                if (seqCounter.get() == sessionId) {
                    speakMaleContinuousPhraseInternal(sessionId, window)
                }
            }
            ensureInitialized(app)
            return
        }
        speakMaleContinuousPhraseInternal(sessionId, window)
    }

    private fun speakMaleContinuousPhraseInternal(
        sessionId: Int,
        window: List<ArabicWordToken>
    ) {
        val engine = tts
        if (engine == null || !voicesReady) {
            runVisualFallbackCadence(sessionId, window)
            return
        }
        if (lockedMaleVoice == null || !hasArabicTtsVoice) {
            configureArabicTtsVoices(engine)
        }
        if (!hasArabicTtsVoice) {
            runVisualFallbackCadence(sessionId, window)
            return
        }

        val batches = partitionTokensIntoMaleOrderedClauses(window)
        if (batches.isEmpty()) {
            runVisualFallbackCadence(sessionId, window)
            return
        }

        val forceOffline = !hasInternetConnection(appContext)
        requestAudioFocus()
        runCatching { engine.stop() }
        applyVoiceForActiveGender(engine, forceOffline = forceOffline)

        activeJob = scope.launch {
            for ((batchIdx, batch) in batches.withIndex()) {
                if (seqCounter.get() != sessionId) break

                val cur = _state.value
                if (cur.words.isNotEmpty() && batch.globalStartIdx in cur.words.indices) {
                    _state.value = cur.copy(
                        activePosInWindow = batch.globalStartIdx,
                        isPlaying = true
                    )
                }

                val uttId = "male_tajweed_${sessionId}_$batchIdx"
                var ok = speakSingleMaleOrderedBatch(
                    engine = engine,
                    sessionId = sessionId,
                    uttId = uttId,
                    batch = batch,
                    forceOffline = forceOffline
                )
                if (!ok && seqCounter.get() == sessionId && !forceOffline) {
                    ok = speakSingleMaleOrderedBatch(
                        engine = engine,
                        sessionId = sessionId,
                        uttId = "${uttId}_offline",
                        batch = batch,
                        forceOffline = true
                    )
                }
                if (!ok && seqCounter.get() == sessionId) {
                    runVisualFallbackCadence(sessionId, window)
                    return@launch
                }
            }

            finishSessionIfCurrent(sessionId)
        }
    }

    private fun partitionTokensIntoMaleOrderedClauses(window: List<ArabicWordToken>): List<OrderedClauseBatch> {
        if (window.isEmpty()) return emptyList()
        if (window.size <= 10) {
            val (phrase, localSpans) = buildOurMaleTajweedConnectedPhrase(window)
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
                val (phrase, localSpans) = buildOurMaleTajweedConnectedPhrase(sub)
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

    private suspend fun speakSingleMaleOrderedBatch(
        engine: TextToSpeech,
        sessionId: Int,
        uttId: String,
        batch: OrderedClauseBatch,
        forceOffline: Boolean
    ): Boolean = withTimeoutOrNull(18_000L) {
        suspendCancellableCoroutine<Boolean> { cont ->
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
                        if (seqCounter.get() == sessionId && !rangeStartObserved) {
                            runProportionalVisualHighlightForMaleBatch(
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
                        if (seqCounter.get() == sessionId && !finished) {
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

            applyVoiceForActiveGender(engine, forceOffline = forceOffline)
            val res = engine.speak(batch.phraseText, TextToSpeech.QUEUE_FLUSH, buildTtsParams(forceOffline), uttId)
            if (res != TextToSpeech.SUCCESS) {
                complete(false)
            }
        }
    } ?: false

    private fun runProportionalVisualHighlightForMaleBatch(
        sessionId: Int,
        batch: OrderedClauseBatch,
        shouldStopEarly: () -> Boolean
    ) {
        fallbackCadenceJob?.cancel()
        fallbackCadenceJob = scope.launch {
            for (localIdx in batch.tokens.indices) {
                if (seqCounter.get() != sessionId || shouldStopEarly()) return@launch
                val globalPos = batch.globalStartIdx + localIdx
                val cur = _state.value
                if (cur.words.isNotEmpty() && globalPos in cur.words.indices) {
                    _state.value = cur.copy(activePosInWindow = globalPos, isPlaying = true)
                }
                delay(estimateMaleArabicWordDurationMs(batch.tokens[localIdx].text))
            }
        }
    }

    private fun estimateMaleArabicWordDurationMs(word: String): Long {
        val coreCount = word.count { isArabicCoreLetter(it) }.coerceAtLeast(1)
        val hasMadd = word.contains('آ') || word.contains('ٓ') || word.contains('ٰ')
        val hasShaddah = word.contains('ّ')
        return (410L + coreCount * 78L + (if (hasMadd) 168L else 0L) + (if (hasShaddah) 78L else 0L))
            .coerceIn(470L, 1250L)
    }

    private fun buildOurMaleTajweedConnectedPhrase(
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
            normalizeWordWithOurMaleTajweedRules(window[idx].text, isPhraseStart = isStartOfClause)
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
        return sb.toString() to spans
    }

    private fun normalizeWordWithOurMaleTajweedRules(rawWord: String, isPhraseStart: Boolean): String {
        var w = rawWord
            .replace(WAQF_PAUSE_MARKS_REGEX, "")
            .trim()
        if (w.isEmpty()) return ""

        w = w
            .replace("\uFDF2", "اللَّه")
            .replace('\u06CC', '\u064A')
            .replace('\u06A9', '\u0643')
            .replace('\u06C1', '\u0647')
            .replace('\u06BE', '\u0647')
            .replace('\u06C3', '\u0629')
            .replace('\u0672', '\u0623')
            .replace('\uFE7E', '\u0652')

        if (w.contains('\u0651')) {
            w = w.replace(VOWEL_BEFORE_SHADDAH_REGEX, "\u0651$1")
        }

        if (w.contains('ٓ') || w == "طه" || w == "طس" || w == "حم" || w == "الر" || w == "المر") {
            val bareLetters = w.replace(ARABIC_DIACRITICS_REGEX, "")
            val muqattaatExpanded = HURUF_MUQATTAAT_MAP[bareLetters]
            if (muqattaatExpanded != null && (w.contains('ٓ') || bareLetters == "طه" || bareLetters == "الر" || bareLetters == "المر")) {
                return muqattaatExpanded
            }
        }

        w = w.replace('\u06E1', '\u0652')
        w = w
            .replace("\u064F\u0648\u0652", "\u064F\u0648")
            .replace("\u0650\u064A\u0652", "\u0650\u064A")
            .replace("\u064E\u0627\u0652", "\u064E\u0627")

        w = w
            .replace("ص\u06DC", "س")
            .replace("ص\u06E3", "س")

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

        if (w.contains('\u06DF') || w.contains('\u06E0')) {
            w = w
                .replace("أُو\u06DF", "أُو")
                .replace("ا۟", "")
                .replace("و\u06DF", "")
                .replace("أَنَا\u06E0", if (isPhraseStart) "أَنَا" else "أَنَ")
                .replace("\u06DF", "")
                .replace("\u06E0", "")
        }

        w = w
            .replace(SILENT_UTHMANI_MARKS_REGEX, "")
            .replace("\u06DC", "")
            .replace("\u06E3", "")
            .trim()
        if (w.isEmpty()) return ""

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
            .replace(DAGGER_ALIF_BEFORE_MAQSURAH_REGEX, "\u064E\u0649")
            .replace("ىٰٓ", "ى")
            .replace("ىٰ", "ى")
            .replace("ا\u064E\u0670", "آ")
            .replace("اٰ", "آ")
            .replace(STANDING_FATHA_WITH_OR_WITHOUT_FATHA_REGEX, "\u064E\u0627")
            .replace(STANDING_KASRA_REGEX, "\u0650")
            .replace(INVERTED_DAMMA_REGEX, "\u064F")
            .replace("\u064E\u0622", "\u064E\u0627")
            .replace("ۥ", "و")
            .replace("ۦ", "ي")
            .replace("\u0653", "")
            .replace("اا", "ا")

        w = w
            .replace("\u0650\u0649", "\u0650\u064A")
            .replace(DOTLESS_YA_WITH_VOWEL_REGEX, "\u064A$1")

        w = w
            .replace(PROCLITIC_AL_FATHA_REGEX, "$1ال")
            .replace(LAM_SHAMSIYYAH_ERRONEOUS_SUKOON_REGEX, "$1ال$2\u0651")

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

        w = w.replace(UNVOWELED_MEDIAL_NOON_IKHFA_REGEX, "$1نْ")

        if (w.contains('\u0651')) {
            w = w.replace(VOWEL_BEFORE_SHADDAH_REGEX, "\u0651$1")
        }
        w = w.replace(DUPLICATE_DIACRITIC_REGEX, "$1")

        return w.trim()
    }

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

    // =========================================================================
    // MODEL 2: GROK'S speak-arabic.ts + tajweed-speech.ts MODEL
    // (Active when TtsVoiceGender.FEMALE is selected)
    // =========================================================================

    fun reciteWithGrokFemaleModel(
        context: Context,
        sourceKey: String = "",
        window: List<ArabicWordToken> = emptyList(),
        selectedPos: Int = -1,
        parts: List<SpokenWord>
    ) {
        val app = context.applicationContext
        appContext = app
        onExternalAudioStopCallback?.invoke()

        val mine = seqCounter.incrementAndGet()
        cancelOngoingAudioInternals()
        if (!voicesReady) ensureInitialized(app)

        val phrase = parts
            .map { it.text.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (phrase.isEmpty()) {
            _state.value = RecitationWindowState()
            return
        }

        if (window.isNotEmpty()) {
            _state.value = RecitationWindowState(
                sourceKey = sourceKey,
                words = window,
                selectedPosInWindow = selectedPos,
                activePosInWindow = 0,
                isPlaying = true
            )
        }

        val recited = parts.filter { it.surah != null && it.ayah != null && it.word != null }
        val spoken = TajweedSpeechShaper.shapeTajweedPhrase(phrase)

        activeJob = scope.launch {
            if (mine != seqCounter.get()) return@launch

            // Tier 1: Seamless crossfade-joined Quran word-by-word real Qari recitation
            if (recited.size == parts.size && fluentRecitation(app, recited, mine, window)) {
                finishSessionIfCurrent(mine)
                return@launch
            }
            if (mine != seqCounter.get()) return@launch

            // Tier 2: Google Translate Female Arabic TTS MP3 with Tajweed-shaped text & dynamic Madd speed
            if (spoken.text.isNotEmpty()) {
                val clipPlayed = playGoogleTtsPhrase(app, spoken.text, spoken.rate, mine, window)
                if (mine != seqCounter.get()) return@launch
                if (clipPlayed) {
                    finishSessionIfCurrent(mine)
                    return@launch
                }
            }
            if (mine != seqCounter.get()) return@launch

            // Tier 3: Offline Android Female Arabic TTS fallback at Grok's dynamic Madd rate
            speakFemaleFallbackTtsAsync(
                app = app,
                wordOrPhrase = spoken.text.ifEmpty { phrase },
                dynamicRate = spoken.rate,
                token = mine,
                window = window
            )
            finishSessionIfCurrent(mine)
        }
    }

    private fun finishSessionIfCurrent(token: Int) {
        if (token == seqCounter.get()) {
            fallbackCadenceJob?.cancel()
            fallbackCadenceJob = null
            abandonAudioFocus()
            _state.value = RecitationWindowState()
        }
    }

    private fun wordAudioUrl(surah: Int, ayah: Int, word: Int): String {
        val s = String.format(Locale.US, "%03d", surah)
        val a = String.format(Locale.US, "%03d", ayah)
        val w = String.format(Locale.US, "%03d", word)
        return "https://audio.qurancdn.com/wbw/${s}_${a}_${w}.mp3"
    }

    private fun candidateGoogleTtsUrls(text: String): List<String> {
        val encoded = URLEncoder.encode(text, "UTF-8")
        return listOf(
            "https://translate.google.com/translate_tts?ie=UTF-8&client=tw-ob&tl=ar&q=$encoded",
            "https://translate.googleapis.com/translate_tts?ie=UTF-8&client=gtx&tl=ar&q=$encoded",
            "https://translate.google.com/translate_tts?ie=UTF-8&client=gtx&tl=ar&q=$encoded"
        )
    }

    private fun trimSilence(clip: DecodedPcmClip): DecodedPcmClip {
        val data = clip.samples
        if (data.isEmpty()) return clip
        val threshold = 0.018f
        var start = 0
        var end = data.lastIndex
        while (start < end && abs(data[start]) < threshold) start += 1
        while (end > start && abs(data[end]) < threshold) end -= 1
        val lead = (clip.sampleRate * 0.012f).toInt()
        val tail = (clip.sampleRate * 0.028f).toInt()
        start = (start - lead).coerceAtLeast(0)
        end = (end + tail).coerceAtMost(data.lastIndex)
        val length = (end - start + 1).coerceAtLeast(1)
        return DecodedPcmClip(
            samples = data.copyOfRange(start, start + length),
            sampleRate = clip.sampleRate
        )
    }

    private fun joinClips(clips: List<DecodedPcmClip>): JoinedPcmPhrase? {
        if (clips.isEmpty()) return null
        val rate = clips.first().sampleRate
        if (rate <= 0) return null

        val aligned = clips.map { clip ->
            if (clip.sampleRate == rate) clip.samples else resampleLinear(clip.samples, clip.sampleRate, rate)
        }

        val fade = (rate * 0.018f).toInt().coerceAtLeast(1)
        var total = aligned.sumOf { it.size } - fade * (aligned.size - 1)
        total = total.coerceAtLeast(1)
        val mixed = FloatArray(total)
        val wordEndMs = IntArray(aligned.size)

        var cursor = 0
        aligned.forEachIndexed { index, source ->
            val overlap = if (index == 0) 0 else min(fade, source.size / 2)
            for (sampleIdx in source.indices) {
                val at = cursor - overlap + sampleIdx
                if (at < 0 || at >= mixed.size) continue
                var gain = 1f
                if (overlap > 0 && sampleIdx < overlap) {
                    gain = sampleIdx.toFloat() / overlap.toFloat()
                }
                val remaining = source.size - sampleIdx
                if (index < aligned.lastIndex && remaining < fade) {
                    gain = min(gain, remaining.toFloat() / fade.toFloat())
                }
                mixed[at] += source[sampleIdx] * gain
            }
            val endSample = (cursor - overlap + source.size).coerceIn(1, total)
            wordEndMs[index] = ((endSample.toLong() * 1000L) / rate).toInt()
            cursor = endSample
        }

        return JoinedPcmPhrase(
            samples = mixed,
            sampleRate = rate,
            wordEndMs = wordEndMs
        )
    }

    private fun resampleLinear(input: FloatArray, fromRate: Int, toRate: Int): FloatArray {
        if (input.isEmpty() || fromRate <= 0 || toRate <= 0 || fromRate == toRate) return input
        val ratio = fromRate.toDouble() / toRate.toDouble()
        val outLen = ((input.size.toDouble() / ratio).roundToInt()).coerceAtLeast(1)
        val out = FloatArray(outLen)
        for (i in 0 until outLen) {
            val srcPos = i * ratio
            val idx = srcPos.toInt()
            val frac = (srcPos - idx).toFloat()
            val s0 = input[idx.coerceIn(0, input.lastIndex)]
            val s1 = input[(idx + 1).coerceIn(0, input.lastIndex)]
            out[i] = s0 + (s1 - s0) * frac
        }
        return out
    }

    private suspend fun fluentRecitation(
        app: Context,
        parts: List<SpokenWord>,
        token: Int,
        window: List<ArabicWordToken>
    ): Boolean {
        if (parts.isEmpty()) return false
        val urls = parts.map { wordAudioUrl(it.surah!!, it.ayah!!, it.word!!) }

        val mp3Files: List<File> = withContext(Dispatchers.IO) {
            try {
                coroutineScope {
                    urls.map { url ->
                        async { fetchCachedWbwMp3(app, url) }
                    }.awaitAll()
                }.map { it ?: return@withContext emptyList() }
            } catch (_: Throwable) {
                emptyList()
            }
        }

        if (token != seqCounter.get() || mp3Files.size != parts.size) return false

        val clips: List<DecodedPcmClip> = withContext(Dispatchers.Default) {
            val decodedList = ArrayList<DecodedPcmClip>(mp3Files.size)
            for (idx in mp3Files.indices) {
                if (token != seqCounter.get()) return@withContext emptyList()
                val url = urls[idx]
                val cachedClip = synchronized(clipCacheLock) { clipCache[url] }
                if (cachedClip != null) {
                    decodedList.add(cachedClip)
                } else {
                    val rawClip = decodeAudioFileToMonoPcm(mp3Files[idx]) ?: return@withContext emptyList()
                    val trimmed = trimSilence(rawClip)
                    synchronized(clipCacheLock) { clipCache[url] = trimmed }
                    decodedList.add(trimmed)
                }
            }
            decodedList
        }

        if (token != seqCounter.get()) return false

        if (clips.size == parts.size) {
            val joined = withContext(Dispatchers.Default) { joinClips(clips) }
            if (joined != null && token == seqCounter.get()) {
                val tempWav = withContext(Dispatchers.IO) {
                    val dir = File(app.cacheDir, "wbw_joined_tmp").apply { if (!exists()) mkdirs() }
                    dir.listFiles()?.forEach { old ->
                        if (System.currentTimeMillis() - old.lastModified() > 60_000L) runCatching { old.delete() }
                    }
                    val file = File(dir, "wbw_${System.nanoTime()}.wav")
                    if (writeMonoFloatPcmToWav(joined.samples, joined.sampleRate, file)) file else null
                }
                if (tempWav != null) {
                    try {
                        val played = playLocalAudioFile(
                            audioFile = tempWav,
                            token = token,
                            playbackRate = 1.0f,
                            window = window,
                            explicitWordEndMs = joined.wordEndMs
                        )
                        if (played) return true
                    } finally {
                        runCatching { tempWav.delete() }
                    }
                }
            }
        }

        return playWbwMp3ListSequentially(mp3Files, token, window)
    }

    private fun fetchCachedWbwMp3(app: Context, url: String): File? {
        val cacheDir = File(app.filesDir, "wbw_audio_cache").apply { if (!exists()) mkdirs() }
        val fileName = url.substringAfterLast('/').ifBlank { "${sha256Short(url)}.mp3" }
        val mp3File = File(cacheDir, fileName)
        if (mp3File.exists() && mp3File.length() > 350L) return mp3File
        if (!hasInternetConnection(app)) return null

        val ok = downloadUrlToFile(url, mp3File)
        return if (ok && mp3File.exists() && mp3File.length() > 350L) mp3File else null
    }

    private suspend fun playWbwMp3ListSequentially(
        mp3Files: List<File>,
        token: Int,
        window: List<ArabicWordToken>
    ): Boolean {
        if (mp3Files.isEmpty()) return false
        requestAudioFocus()
        for ((idx, file) in mp3Files.withIndex()) {
            if (token != seqCounter.get()) return false
            val cur = _state.value
            if (idx in cur.words.indices && cur.activePosInWindow != idx) {
                _state.value = cur.copy(activePosInWindow = idx, isPlaying = true)
            }
            val ok = playSingleMp3ClipRaw(file, token)
            if (!ok) return false
        }
        return token == seqCounter.get()
    }

    private suspend fun playSingleMp3ClipRaw(file: File, token: Int): Boolean {
        if (!file.exists() || file.length() < 350L) return false
        val mp = MediaPlayer()
        activeMediaPlayer = mp
        return try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(file.absolutePath)
            withContext(Dispatchers.IO) { mp.prepare() }
            if (token != seqCounter.get()) {
                releaseActiveMediaPlayer()
                return false
            }
            suspendCancellableCoroutine { cont ->
                var settled = false
                fun finish(ok: Boolean) {
                    if (settled) return
                    settled = true
                    releaseActiveMediaPlayer()
                    if (cont.isActive) cont.resume(ok && token == seqCounter.get())
                }
                cont.invokeOnCancellation {
                    settled = true
                    releaseActiveMediaPlayer()
                }
                mp.setOnCompletionListener { finish(true) }
                mp.setOnErrorListener { _, _, _ ->
                    finish(false)
                    true
                }
                runCatching { mp.start() }.onFailure { finish(false) }
            }
        } catch (_: Throwable) {
            releaseActiveMediaPlayer()
            false
        }
    }

    private suspend fun playGoogleTtsPhrase(
        app: Context,
        shapedText: String,
        rate: Float,
        token: Int,
        window: List<ArabicWordToken>
    ): Boolean {
        val cleanText = shapedText.trim()
        if (cleanText.isEmpty()) return false

        val chunks = splitTextForGoogleTts(cleanText, maxChars = 175)
        if (chunks.isEmpty()) return false

        if (chunks.size == 1) {
            val mp3File = withContext(Dispatchers.IO) { fetchCachedGoogleTtsMp3(app, chunks.first()) } ?: return false
            if (token != seqCounter.get()) return false
            return playLocalAudioFile(
                audioFile = mp3File,
                token = token,
                playbackRate = rate,
                window = window,
                explicitWordEndMs = null
            )
        }

        val mp3Files = withContext(Dispatchers.IO) {
            chunks.mapNotNull { chunk -> fetchCachedGoogleTtsMp3(app, chunk) }
        }
        if (token != seqCounter.get() || mp3Files.size != chunks.size) return false

        val clips = withContext(Dispatchers.Default) {
            mp3Files.mapNotNull { mp3 -> decodeAudioFileToMonoPcm(mp3)?.let { trimSilence(it) } }
        }
        if (clips.size == chunks.size) {
            val joined = withContext(Dispatchers.Default) { joinClips(clips) }
            if (joined != null && token == seqCounter.get()) {
                val tempWav = withContext(Dispatchers.IO) {
                    val dir = File(app.cacheDir, "gtts_joined_tmp").apply { if (!exists()) mkdirs() }
                    val file = File(dir, "gtts_${System.nanoTime()}.wav")
                    if (writeMonoFloatPcmToWav(joined.samples, joined.sampleRate, file)) file else null
                }
                if (tempWav != null) {
                    return try {
                        playLocalAudioFile(
                            audioFile = tempWav,
                            token = token,
                            playbackRate = rate,
                            window = window,
                            explicitWordEndMs = null
                        )
                    } finally {
                        runCatching { tempWav.delete() }
                    }
                }
            }
        }

        return playWbwMp3ListSequentially(mp3Files, token, window)
    }

    private fun fetchCachedGoogleTtsMp3(app: Context, arabicText: String): File? {
        val cacheDir = File(app.cacheDir, "gtts_arabic_cache").apply { if (!exists()) mkdirs() }
        val cached = File(cacheDir, "g2_${sha256Short(arabicText)}.mp3")
        if (cached.exists() && isValidMp3File(cached)) return cached
        if (!hasInternetConnection(app)) return null

        for (url in candidateGoogleTtsUrls(arabicText)) {
            val ok = downloadUrlToFile(url, cached)
            if (ok && cached.exists() && isValidMp3File(cached)) {
                trimDirectoryCache(cacheDir, maxFiles = 80)
                return cached
            }
            runCatching { cached.delete() }
        }
        return null
    }

    private fun isValidMp3File(file: File): Boolean {
        if (!file.exists() || file.length() < 350L) return false
        return runCatching {
            val header = ByteArray(4)
            file.inputStream().use { it.read(header) }
            val isId3 = header[0] == 'I'.code.toByte() &&
                header[1] == 'D'.code.toByte() &&
                header[2] == '3'.code.toByte()
            val isMpegSync = (header[0].toInt() and 0xFF) == 0xFF &&
                ((header[1].toInt() and 0xE0) == 0xE0)
            isId3 || isMpegSync
        }.getOrDefault(false)
    }

    private fun downloadUrlToFile(url: String, target: File): Boolean {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "audio/mpeg, audio/*;q=0.9, */*;q=0.8")
                .header("Referer", "https://translate.google.com/")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return false
                val body = resp.body ?: return false
                val tmp = File(target.parentFile, "${target.name}.${System.nanoTime()}.tmp")
                body.byteStream().use { input ->
                    tmp.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 16 * 1024)
                    }
                }
                if (tmp.length() < 350L) {
                    tmp.delete()
                    return false
                }
                if (target.exists()) target.delete()
                tmp.renameTo(target) || run {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                    true
                }
            }
        }.getOrDefault(false)
    }

    private suspend fun playLocalAudioFile(
        audioFile: File,
        token: Int,
        playbackRate: Float,
        window: List<ArabicWordToken>,
        explicitWordEndMs: IntArray?
    ): Boolean {
        if (!audioFile.exists() || audioFile.length() < 350L) return false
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
            mp.setDataSource(audioFile.absolutePath)
            withContext(Dispatchers.IO) { mp.prepare() }

            if (token != seqCounter.get()) {
                releaseActiveMediaPlayer()
                return false
            }

            val totalDurationMs = mp.duration.coerceAtLeast(350)
            val wordEndMs = explicitWordEndMs
                ?.takeIf { it.size == window.size }
                ?: buildWeightedWordEndMs(window, totalDurationMs)

            suspendCancellableCoroutine { cont ->
                var settled = false
                fun finish(ok: Boolean) {
                    if (settled) return
                    settled = true
                    releaseActiveMediaPlayer()
                    if (cont.isActive) cont.resume(token == seqCounter.get() && ok)
                }

                cont.invokeOnCancellation {
                    settled = true
                    releaseActiveMediaPlayer()
                }

                mp.setOnCompletionListener { finish(true) }
                mp.setOnErrorListener { _, _, _ ->
                    finish(false)
                    true
                }

                val safeRate = playbackRate.coerceIn(0.50f, 1.50f)
                val started = runCatching {
                    mp.start()
                    true
                }.getOrDefault(false)

                if (!started) {
                    finish(false)
                    return@suspendCancellableCoroutine
                }

                if (abs(safeRate - 1.0f) > 0.01f) {
                    runCatching {
                        mp.playbackParams = PlaybackParams()
                            .setSpeed(safeRate)
                            .setPitch(1.0f)
                    }
                }

                if (window.isNotEmpty() && wordEndMs.size == window.size) {
                    scope.launch {
                        while (!settled && isActive && token == seqCounter.get()) {
                            val posMs = runCatching { mp.currentPosition }.getOrDefault(totalDurationMs)
                            var activeIdx = window.lastIndex
                            for (i in wordEndMs.indices) {
                                if (posMs <= wordEndMs[i]) {
                                    activeIdx = i
                                    break
                                }
                            }
                            val cur = _state.value
                            if (cur.activePosInWindow != activeIdx && activeIdx in cur.words.indices) {
                                _state.value = cur.copy(activePosInWindow = activeIdx, isPlaying = true)
                            }
                            val playingNow = runCatching { mp.isPlaying }.getOrDefault(false)
                            if (!playingNow && posMs >= totalDurationMs - 100) {
                                finish(true)
                                break
                            }
                            delay(28L)
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            releaseActiveMediaPlayer()
            false
        }
    }

    private fun buildWeightedWordEndMs(window: List<ArabicWordToken>, totalDurationMs: Int): IntArray {
        if (window.isEmpty()) return IntArray(0)
        val weights = window.map { tok ->
            val core = tok.text.count { isArabicCoreLetter(it) }.coerceAtLeast(1)
            val madd = if (tok.text.contains('آ') || tok.text.contains('ٓ') || tok.text.contains('ٰ')) 1.8f else 0f
            core.toFloat() + 1.2f + madd
        }
        val sum = weights.sum().coerceAtLeast(1f)
        val out = IntArray(window.size)
        var acc = 0f
        for (i in window.indices) {
            acc += weights[i]
            out[i] = (totalDurationMs * (acc / sum)).roundToInt()
        }
        return out
    }

    private suspend fun speakFemaleFallbackTtsAsync(
        app: Context,
        wordOrPhrase: String,
        dynamicRate: Float,
        token: Int,
        window: List<ArabicWordToken>
    ) {
        if (token != seqCounter.get()) return
        if (!voicesReady || tts == null) {
            ensureInitialized(app)
            var waited = 0
            while ((!voicesReady || tts == null) && waited < 2500 && token == seqCounter.get()) {
                delay(75L)
                waited += 75
            }
        }
        val engine = tts ?: run {
            runVisualFallbackCadence(token, window)
            return
        }
        if (token != seqCounter.get()) return

        if (lockedFemaleVoice == null || !hasArabicTtsVoice) {
            configureArabicTtsVoices(engine)
        }
        val forceOffline = !hasInternetConnection(app)
        requestAudioFocus()
        runCatching {
            engine.stop()
            applyVoiceForActiveGender(engine, customFemaleRate = dynamicRate, forceOffline = forceOffline)
        }

        suspend fun attemptSpeak(attemptOffline: Boolean, suffix: String): Boolean {
            val uttId = "female_fallback_${token}_${suffix}_${System.nanoTime()}"
            return withTimeoutOrNull(15_000L) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    var settled = false
                    fun finish(ok: Boolean) {
                        if (settled) return
                        settled = true
                        fallbackCadenceJob?.cancel()
                        fallbackCadenceJob = null
                        if (cont.isActive) cont.resume(ok)
                    }

                    cont.invokeOnCancellation {
                        settled = true
                        fallbackCadenceJob?.cancel()
                        fallbackCadenceJob = null
                        runCatching { engine.stop() }
                    }

                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            if (utteranceId != uttId) return
                            scope.launch {
                                if (token == seqCounter.get() && !settled && window.isNotEmpty()) {
                                    runVisualFallbackCadence(token, window)
                                }
                            }
                        }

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
                        applyVoiceForActiveGender(engine, customFemaleRate = dynamicRate, forceOffline = attemptOffline)
                    }
                    if (engine.speak(wordOrPhrase, TextToSpeech.QUEUE_FLUSH, buildTtsParams(attemptOffline), uttId) != TextToSpeech.SUCCESS) {
                        finish(false)
                    }
                }
            } ?: false
        }

        var spokenOk = attemptSpeak(attemptOffline = forceOffline, suffix = "a")
        if (!spokenOk && !forceOffline && token == seqCounter.get()) {
            spokenOk = attemptSpeak(attemptOffline = true, suffix = "offline")
        }

        if (!spokenOk && token == seqCounter.get() && window.isNotEmpty()) {
            runVisualFallbackCadence(token, window)
        }
    }

    private fun runVisualFallbackCadence(token: Int, window: List<ArabicWordToken>) {
        if (window.isEmpty()) return
        fallbackCadenceJob?.cancel()
        fallbackCadenceJob = scope.launch {
            for (idx in window.indices) {
                if (token != seqCounter.get()) return@launch
                val cur = _state.value
                if (idx in cur.words.indices) {
                    _state.value = cur.copy(activePosInWindow = idx, isPlaying = true)
                }
                delay(estimateMaleArabicWordDurationMs(window[idx].text))
            }
            if (token == seqCounter.get()) {
                _state.value = RecitationWindowState()
            }
        }
    }

    // =========================================================================
    // DUA / ZIYARAT PARAGRAPH WAV SYNTHESIS (RESPECTS ACTIVE MALE / FEMALE MODEL)
    // =========================================================================

    suspend fun synthesizeParagraphMaleBaritoneWav(
        context: Context,
        arabicParagraph: String,
        targetWavFile: File
    ): Boolean {
        val app = context.applicationContext
        appContext = app

        return when (_voiceGenderState.value) {
            TtsVoiceGender.MALE -> synthesizeParagraphWithOurMaleModel(app, arabicParagraph, targetWavFile)
            TtsVoiceGender.FEMALE -> synthesizeParagraphWithGrokFemaleModel(app, arabicParagraph, targetWavFile)
        }
    }

    private suspend fun synthesizeParagraphWithOurMaleModel(
        app: Context,
        arabicParagraph: String,
        targetWavFile: File
    ): Boolean {
        if (!voicesReady || tts == null) {
            ensureInitialized(app)
            var waited = 0
            while ((!voicesReady || tts == null) && waited < 4000) {
                delay(80L)
                waited += 80
            }
        }
        val engine = tts ?: return false
        if (lockedMaleVoice == null || !hasArabicTtsVoice) {
            configureArabicTtsVoices(engine)
        }
        if (!hasArabicTtsVoice) return false

        val tokens = tokenizeArabicWords(arabicParagraph)
        if (tokens.isEmpty()) return false
        val (fullPhrase, _) = buildOurMaleTajweedConnectedPhrase(tokens)
        if (fullPhrase.isBlank()) return false

        val clauses = splitTextForGoogleTts(fullPhrase, maxChars = 240)
        if (clauses.isEmpty()) return false

        val forceOffline = !hasInternetConnection(app)
        val tempDir = File(app.cacheDir, "male_para_tts").apply { if (!exists()) mkdirs() }
        val rawChunkWavs = mutableListOf<File>()
        try {
            for ((idx, clause) in clauses.withIndex()) {
                val rawWav = File(tempDir, "m_para_${System.nanoTime()}_$idx.wav")
                suspend fun synthOnce(attemptOffline: Boolean, suffix: String): Boolean {
                    val uttId = "m_para_synth_${suffix}_${System.nanoTime()}_$idx"
                    return withTimeoutOrNull(9_000L) {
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
                                applyVoiceForActiveGender(engine, forceOffline = attemptOffline)
                            }
                            if (engine.synthesizeToFile(clause, buildTtsParams(attemptOffline), rawWav, uttId) != TextToSpeech.SUCCESS) {
                                complete(false)
                            }
                            cont.invokeOnCancellation {
                                done = true
                                runCatching { engine.stop() }
                            }
                        }
                    } ?: false
                }
                var ok = synthOnce(forceOffline, "a")
                if (!ok && !forceOffline) {
                    ok = synthOnce(true, "offline")
                }
                if (!ok || !rawWav.exists() || rawWav.length() < 1024L) return false
                rawChunkWavs.add(rawWav)
            }

            return withContext(Dispatchers.Default) {
                val clips = rawChunkWavs.mapNotNull { decodeAudioFileToMonoPcm(it)?.let { c -> trimSilence(c) } }
                if (clips.size != rawChunkWavs.size || clips.isEmpty()) return@withContext false
                val joined = joinClips(clips) ?: return@withContext false
                val cleanSamples = applyGentleDcSubBassClean(joined.samples, joined.sampleRate)
                writeMonoFloatPcmToWav(cleanSamples, joined.sampleRate, targetWavFile)
            }
        } finally {
            rawChunkWavs.forEach { runCatching { it.delete() } }
        }
    }

    private suspend fun synthesizeParagraphWithGrokFemaleModel(
        app: Context,
        arabicParagraph: String,
        targetWavFile: File
    ): Boolean {
        val shaped = TajweedSpeechShaper.shapeTajweedPhrase(arabicParagraph)
        if (shaped.text.isBlank()) return false

        val chunks = splitTextForGoogleTts(shaped.text, maxChars = 175)
        if (chunks.isEmpty()) return false

        // Primary path: Google Translate Female Arabic TTS MP3s decoded, silence-trimmed, and crossfade-joined
        val gttsSuccess = withContext(Dispatchers.IO) {
            try {
                val mp3Files = chunks.mapNotNull { chunk -> fetchCachedGoogleTtsMp3(app, chunk) }
                if (mp3Files.size != chunks.size || mp3Files.isEmpty()) return@withContext false
                val clips = mp3Files.mapNotNull { mp3 ->
                    decodeAudioFileToMonoPcm(mp3)?.let { trimSilence(it) }
                }
                if (clips.size != chunks.size || clips.isEmpty()) return@withContext false
                val joined = joinClips(clips) ?: return@withContext false
                writeMonoFloatPcmToWav(joined.samples, joined.sampleRate, targetWavFile)
            } catch (_: Throwable) {
                false
            }
        }
        if (gttsSuccess && targetWavFile.exists() && targetWavFile.length() > 1500L) {
            return true
        }

        // Offline fallback: Female Android TTS voice at Grok's dynamic Madd rate
        if (!voicesReady || tts == null) {
            ensureInitialized(app)
            var waited = 0
            while ((!voicesReady || tts == null) && waited < 3500) {
                delay(80L)
                waited += 80
            }
        }
        val engine = tts ?: return false
        if (lockedFemaleVoice == null || !hasArabicTtsVoice) {
            configureArabicTtsVoices(engine)
        }
        if (!hasArabicTtsVoice) return false
        val forceOffline = !hasInternetConnection(app)
        val tempDir = File(app.cacheDir, "female_para_tts").apply { if (!exists()) mkdirs() }
        val rawChunkWavs = mutableListOf<File>()
        try {
            for ((idx, chunk) in chunks.withIndex()) {
                val rawWav = File(tempDir, "f_para_${System.nanoTime()}_$idx.wav")
                suspend fun synthOnce(attemptOffline: Boolean, suffix: String): Boolean {
                    val uttId = "f_para_synth_${suffix}_${System.nanoTime()}_$idx"
                    return withTimeoutOrNull(9_000L) {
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
                                applyVoiceForActiveGender(
                                    engine,
                                    customFemaleRate = shaped.rate,
                                    forceOffline = attemptOffline
                                )
                            }
                            if (engine.synthesizeToFile(chunk, buildTtsParams(attemptOffline), rawWav, uttId) != TextToSpeech.SUCCESS) {
                                complete(false)
                            }
                            cont.invokeOnCancellation {
                                done = true
                                runCatching { engine.stop() }
                            }
                        }
                    } ?: false
                }
                var ok = synthOnce(forceOffline, "a")
                if (!ok && !forceOffline) {
                    ok = synthOnce(true, "offline")
                }
                if (!ok || !rawWav.exists() || rawWav.length() < 1024L) return false
                rawChunkWavs.add(rawWav)
            }

            return withContext(Dispatchers.Default) {
                val clips = rawChunkWavs.mapNotNull { decodeAudioFileToMonoPcm(it)?.let { c -> trimSilence(c) } }
                if (clips.size != rawChunkWavs.size || clips.isEmpty()) return@withContext false
                val joined = joinClips(clips) ?: return@withContext false
                writeMonoFloatPcmToWav(joined.samples, joined.sampleRate, targetWavFile)
            }
        } finally {
            rawChunkWavs.forEach { runCatching { it.delete() } }
        }
    }

    private fun applyGentleDcSubBassClean(samples: FloatArray, sampleRate: Int): FloatArray {
        if (samples.isEmpty() || sampleRate <= 0) return samples
        var dcSum = 0.0
        for (s in samples) dcSum += s
        val dcOffset = (dcSum / samples.size).toFloat()
        val hpAlpha = (1.0f - (2.0f * PI.toFloat() * 85.0f / sampleRate.toFloat())).coerceIn(0.94f, 0.988f)
        val out = FloatArray(samples.size)
        var prevIn = 0f
        var prevHp = 0f
        var peak = 0.001f
        for (i in samples.indices) {
            val centered = samples[i] - dcOffset
            val hp = hpAlpha * (prevHp + centered - prevIn)
            prevIn = centered
            prevHp = hp
            out[i] = hp
            val a = abs(hp)
            if (a > peak) peak = a
        }
        val gain = (0.92f / peak).coerceIn(0.5f, 1.8f)
        for (i in out.indices) {
            out[i] = (out[i] * gain).coerceIn(-0.99f, 0.99f)
        }
        return out
    }

    // =========================================================================
    // NATIVE ANDROID PCM DECODER (MediaExtractor + MediaCodec) & WAV WRITER
    // =========================================================================

    private fun decodeAudioFileToMonoPcm(audioFile: File): DecodedPcmClip? {
        if (!audioFile.exists() || audioFile.length() < 100L) return null

        if (audioFile.extension.equals("wav", ignoreCase = true)) {
            decodePcmWavFast(audioFile)?.let { return it }
        }

        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(audioFile.absolutePath)
            var audioTrackIndex = -1
            var trackFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    trackFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || trackFormat == null) return null

            extractor.selectTrack(audioTrackIndex)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                trackFormat.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(trackFormat, null, null, 0)
            codec.start()

            val chunks = ArrayList<FloatArray>(32)
            var totalSamples = 0
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var safetyCounter = 0

            while (!outputDone && safetyCounter < 4000) {
                safetyCounter++
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(
                                    inIdx,
                                    0,
                                    sampleSize,
                                    extractor.sampleTime.coerceAtLeast(0L),
                                    0
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortCount = bufferInfo.size / 2
                            val frameCount = shortCount / channels
                            if (frameCount > 0) {
                                val mono = FloatArray(frameCount)
                                val ordered = outBuf.slice().order(ByteOrder.LITTLE_ENDIAN)
                                if (channels == 1) {
                                    for (f in 0 until frameCount) {
                                        mono[f] = ordered.short.toFloat() / 32768f
                                    }
                                } else {
                                    for (f in 0 until frameCount) {
                                        val l = ordered.short.toFloat()
                                        val r = ordered.short.toFloat()
                                        mono[f] = (l + r) / 65536f
                                    }
                                }
                                chunks.add(mono)
                                totalSamples += frameCount
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = codec.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
                        }
                    }
                }
            }

            if (totalSamples <= 0 || sampleRate <= 0) return null
            val merged = FloatArray(totalSamples)
            var offset = 0
            for (chunk in chunks) {
                chunk.copyInto(merged, destinationOffset = offset)
                offset += chunk.size
            }
            return DecodedPcmClip(samples = merged, sampleRate = sampleRate)
        } catch (_: Throwable) {
            return null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun decodePcmWavFast(wavFile: File): DecodedPcmClip? {
        val bytes = runCatching { wavFile.readBytes() }.getOrNull() ?: return null
        if (bytes.size < 44) return null
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var pos = 12
        var audioFormat = -1
        var channels = 0
        var sampleRate = 0
        var bits = 0
        var dataOff = -1
        var dataSize = 0
        while (pos + 8 <= bytes.size) {
            val tag = String(bytes, pos, 4, Charsets.US_ASCII)
            val size = bb.getInt(pos + 4)
            val dataPos = pos + 8
            if (size < 0 || dataPos + size > bytes.size) break
            if (tag == "fmt " && size >= 16) {
                audioFormat = bb.getShort(dataPos).toInt() and 0xFFFF
                channels = bb.getShort(dataPos + 2).toInt() and 0xFFFF
                sampleRate = bb.getInt(dataPos + 4)
                bits = bb.getShort(dataPos + 14).toInt() and 0xFFFF
            } else if (tag == "data") {
                dataOff = dataPos
                dataSize = size
                break
            }
            pos = dataPos + size + (size and 1)
        }
        if (audioFormat != 1 || bits != 16 || channels !in 1..2 || sampleRate <= 0 || dataOff < 0 || dataSize <= 0) {
            return null
        }
        val frames = dataSize / (2 * channels)
        if (frames <= 0) return null
        val mono = FloatArray(frames)
        var readPos = dataOff
        if (channels == 1) {
            for (i in 0 until frames) {
                mono[i] = bb.getShort(readPos).toFloat() / 32768f
                readPos += 2
            }
        } else {
            for (i in 0 until frames) {
                val l = bb.getShort(readPos).toFloat()
                val r = bb.getShort(readPos + 2).toFloat()
                mono[i] = (l + r) / 65536f
                readPos += 4
            }
        }
        return DecodedPcmClip(samples = mono, sampleRate = sampleRate)
    }

    private fun writeMonoFloatPcmToWav(samples: FloatArray, sampleRate: Int, outFile: File): Boolean {
        if (samples.isEmpty() || sampleRate <= 0) return false
        return runCatching {
            val pcmByteSize = samples.size * 2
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
            for (s in samples) {
                val clamped = s.coerceIn(-0.99f, 0.99f)
                outBuffer.putShort((clamped * 32767f).roundToInt().toShort())
            }
            outFile.writeBytes(outBuffer.array())
            true
        }.getOrDefault(false)
    }

    private fun splitTextForGoogleTts(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val out = mutableListOf<String>()
        var remaining = text.trim()
        while (remaining.length > maxChars) {
            var splitAt = -1
            for (i in maxChars downTo (maxChars / 3)) {
                val ch = remaining[i]
                if (ch == '،' || ch == '؛' || ch == '.') {
                    splitAt = i + 1
                    break
                }
                if (splitAt < 0 && ch.isWhitespace()) {
                    splitAt = i
                }
            }
            if (splitAt <= 0) splitAt = maxChars
            out.add(remaining.substring(0, splitAt).trim())
            remaining = remaining.substring(splitAt).trim()
        }
        if (remaining.isNotEmpty()) out.add(remaining)
        return out
    }

    private fun trimDirectoryCache(dir: File, maxFiles: Int) {
        runCatching {
            val files = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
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
}
