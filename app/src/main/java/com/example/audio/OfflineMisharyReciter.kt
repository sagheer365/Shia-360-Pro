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
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sqrt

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
    val ayahWordCount: Int = 0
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

    // Quranic meta-ornaments & silent marks (keeps Harakaat, Shaddah, Sukoon, Tanween, Madda intact!)
    private val WAQF_PAUSE_MARKS_REGEX = Regex("[\\u06D6\\u06D7\\u06D8\\u06DA]") // ۖ ۗ ۘ ۚ
    private val SILENT_UTHMANI_MARKS_REGEX = Regex("[\\u06D9\\u06DB-\\u06E4\\u06E7-\\u06ED\\u06DD\\u06DE\\u06E9\\uFD3E\\uFD3F\\uFFFC\\u2060\\u200E\\u200F\\u0640]")
    private val PURE_NON_LETTER_REGEX = Regex("^[\\s\\p{Punct}\\d٠-٩۰-۹\\u06D6-\\u06ED\\u06DD\\u06DE\\u06E9\\uFD3E\\uFD3F\\uFFFC\\u2060\\u200E\\u200F،؛؟]+$")
    private val HAMZAT_WASL_NOMINAL_KASRA = listOf("ٱبْن", "ٱبْنَت", "ٱثْن", "ٱمْر", "ٱسْم")
    private val IMPERATIVE_DAMMA_REGEX = Regex("^ٱ[\\u0621-\\u064A]\\u0652[\\u0621-\\u064A]\\u064F")

    fun registerExternalAudioStopper(stopper: () -> Unit) {
        onExternalAudioStopCallback = stopper
    }

    /**
     * Tokenizes Mushaf Arabic text into genuine Arabic words while skipping embedded oval
     * Ayah/Dua marker placeholders (`\uFFFC`), standalone waqf marks, and digits.
     */
    fun tokenizeArabicWords(plainText: String): List<ArabicWordToken> {
        if (plainText.isEmpty()) return emptyList()
        val result = ArrayList<ArabicWordToken>(32)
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
                    result.add(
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
        return result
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
            ch == '(' ||
            ch == ')' ||
            code == 0x06DD ||
            code == 0x06DE
    }

    private fun isArabicCoreLetter(ch: Char): Boolean {
        val c = ch.code
        return (c in 0x0621..0x063A) ||
            (c in 0x0641..0x064A) ||
            c == 0x0671 || // Alef Wasla
            (c in 0x067E..0x06D3)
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
                Locale("ar", "KW"),
                Locale("ar", "SA"),
                Locale("ar", "AE"),
                Locale("ar", "QA"),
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

            // Strongly prefer offline installed male Gulf/Saudi Arabic voices above any female voice
            val bestVoice = usableArabicVoices.maxByOrNull { scoreVoiceForMisharyStyle(it) }

            if (bestVoice != null) {
                engine.voice = bestVoice
                hasArabicTtsVoice = true
                selectedVoiceIsConfirmedMale = isLikelyMaleArabicVoice(bestVoice.name)
                selectedVoiceIsConfirmedFemale = isLikelyFemaleArabicVoice(bestVoice.name)
                engine.setPitch(if (selectedVoiceIsConfirmedMale) 0.86f else 1.0f)
                engine.setSpeechRate(if (selectedVoiceIsConfirmedMale) 0.85f else 0.92f)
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
                engine.setPitch(if (selectedVoiceIsConfirmedMale) 0.86f else 1.0f)
                engine.setSpeechRate(if (selectedVoiceIsConfirmedMale) 0.85f else 0.92f)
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
            "KW" -> 65
            "SA" -> 60
            "AE", "QA", "BH" -> 52
            "EG", "JO", "LB", "" -> 35
            else -> 25
        }
        if (isLikelyMaleArabicVoice(voice.name)) {
            score += 650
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
     * Smoothly recites the 5-word RTL window (`2 right -> selected -> 2 left`) continuously
     * without popping up any preview bar. Uses authentic Sheikh Mishary Rashid Alafasy audio
     * for Quran (cached offline per Ayah) and smooth single-utterance connected Tajweed male
     * baritone synthesis for offline uncached Quran, Duas, and Ziyarats.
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
        val rawWindow = tokens.subList(startIdx, endIdx + 1).toList()
        val window = enrichBismillahWithMisharyMetadata(rawWindow)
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

        val isQuranWindow = window.any { it.surahNumber in 1..114 && it.ayahNumber > 0 && it.ayahWordIndex >= 0 }
        if (isQuranWindow) {
            activeRecitationJob = scope.launch {
                val playedRealMishary = playQuranWindowWithMisharyAlafasy(app, sessionId, window)
                if (!playedRealMishary && sessionCounter.get() == sessionId) {
                    launchContinuousTajweedTts(app, sessionId, window)
                }
            }
        } else {
            launchContinuousTajweedTts(app, sessionId, window)
        }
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

            // Build exact [startMs, endMs] for each token in this span
            val perTokenRange: List<WordTiming> = buildPerTokenTimings(
                timings = timings,
                ayahTokens = ayahTokens,
                totalAyahWords = totalAyahWords,
                totalDurationMs = totalDurationMs
            )

            val rawStartMs = perTokenRange.first().startMs
            val rawEndMs = perTokenRange.last().endMs

            // Subtle pre-roll & tail decay so Tajweed consonants & Madd vowels are never clipped
            val preRoll = if (isFirstSpan) 45 else 20
            val tailDecay = if (isLastSpan) 125 else 30
            val clipStartMs = (rawStartMs - preRoll).coerceIn(0, (totalDurationMs - 250).coerceAtLeast(0))
            val clipEndMs = (rawEndMs + tailDecay).coerceIn(clipStartMs + 280, totalDurationMs)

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

                // Smoothly track playback position to advance inline golden word highlight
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
                        if (!isPlayingNow && posMs > clipStartMs + 120) {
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

        // Proportional fallback weighted by token character/diacritic length when segments JSON unavailable
        val usableStart = (totalDurationMs * 0.03f).roundToInt()
        val usableEnd = (totalDurationMs * 0.96f).roundToInt().coerceAtLeast(usableStart + 300)
        val spanMs = (usableEnd - usableStart).coerceAtLeast(300)
        return ayahTokens.map { tok ->
            val startFrac = tok.ayahWordIndex.toFloat() / totalAyahWords.toFloat()
            val endFrac = (tok.ayahWordIndex + 1).toFloat() / totalAyahWords.toFloat()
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

        // If a confirmed native male Arabic voice is active, speak directly with zero latency.
        if (selectedVoiceIsConfirmedMale) {
            speakDirectNativeTts(engine, sessionId, window, joinedPhrase, wordSpans)
            return
        }

        // Otherwise (device/emulator only has female or unknown Arabic voice like ar-xa-x-arz-local):
        // synthesize offline to WAV and run fast WSOLA + vocal-tract formant lowering to produce
        // a genuine, warm, natural male Qari baritone voice completely offline!
        activeRecitationJob = scope.launch {
            val playedTransformed = synthesizeAndPlayMaleBaritoneWav(
                app = app,
                engine = engine,
                sessionId = sessionId,
                window = window,
                joinedPhrase = joinedPhrase
            )
            if (!playedTransformed && sessionCounter.get() == sessionId) {
                speakDirectNativeTts(engine, sessionId, window, joinedPhrase, wordSpans)
            }
        }
    }

    private fun speakDirectNativeTts(
        engine: TextToSpeech,
        sessionId: Int,
        window: List<ArabicWordToken>,
        joinedPhrase: String,
        wordSpans: List<PhraseWordSpan>
    ) {
        requestAudioFocus()
        runCatching { engine.stop() }
        runCatching {
            engine.setPitch(if (selectedVoiceIsConfirmedMale) 0.86f else 0.72f)
            engine.setSpeechRate(0.85f)
        }

        val uttId = "mishary_phrase_$sessionId"
        var rangeStartObserved = false

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId != uttId) return
                scope.launch {
                    if (sessionCounter.get() == sessionId && !rangeStartObserved) {
                        runProportionalVisualHighlight(
                            sessionId = sessionId,
                            window = window,
                            shouldStopEarly = { rangeStartObserved }
                        )
                    }
                }
            }

            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                if (utteranceId != uttId) return
                rangeStartObserved = true
                val mid = (start + end) / 2
                val matched = wordSpans.firstOrNull { mid in it.startOffset..it.endOffset }
                    ?: wordSpans.minByOrNull { abs(((it.startOffset + it.endOffset) / 2) - mid) }
                    ?: return
                scope.launch {
                    if (sessionCounter.get() == sessionId) {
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
                scope.launch {
                    if (sessionCounter.get() == sessionId) {
                        fallbackCadenceJob?.cancel()
                        fallbackCadenceJob = null
                        abandonAudioFocus()
                        _state.value = RecitationWindowState()
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleSpeechError(sessionId, window)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleSpeechError(sessionId, window)
            }
        })

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        val res = engine.speak(joinedPhrase, TextToSpeech.QUEUE_FLUSH, params, uttId)
        if (res != TextToSpeech.SUCCESS) {
            runVisualFallbackCadence(sessionId, window)
        }
    }

    private suspend fun synthesizeAndPlayMaleBaritoneWav(
        app: Context,
        engine: TextToSpeech,
        sessionId: Int,
        window: List<ArabicWordToken>,
        joinedPhrase: String
    ): Boolean {
        val tempDir = File(app.cacheDir, "mishary_tts_dsp").apply {
            if (!exists()) mkdirs()
        }
        val rawWav = File(tempDir, "raw_$sessionId.wav")
        val maleWav = File(tempDir, "male_$sessionId.wav")
        try {
            // Synthesize clean un-shifted phrase at natural cadence so WSOLA + formant scaling stays crisp
            val uttId = "mishary_synth_$sessionId"
            val synthSuccess = withTimeoutOrNull(6_000L) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    var done = false
                    fun complete(ok: Boolean) {
                        if (done) return
                        done = true
                        if (cont.isActive) cont.resume(ok)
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
                        engine.setPitch(1.0f)
                        engine.setSpeechRate(0.90f)
                    }
                    val params = Bundle().apply {
                        putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                    }
                    val rc = engine.synthesizeToFile(joinedPhrase, params, rawWav, uttId)
                    if (rc != TextToSpeech.SUCCESS) {
                        complete(false)
                    }
                    cont.invokeOnCancellation {
                        done = true
                        runCatching { engine.stop() }
                    }
                }
            } ?: false

            if (!synthSuccess || sessionCounter.get() != sessionId || !rawWav.exists() || rawWav.length() < 1024L) {
                return false
            }

            // Shift both pitch and vocal-tract formants into deep, warm male baritone range on background CPU
            val shiftFactor = if (selectedVoiceIsConfirmedFemale) 0.69f else 0.74f
            val transformed = withContext(Dispatchers.Default) {
                transformWavToMaleBaritone(rawWav, maleWav, shiftFactor)
            }
            if (!transformed || sessionCounter.get() != sessionId || !maleWav.exists() || maleWav.length() < 1024L) {
                return false
            }

            requestAudioFocus()
            val played = playTransformedWavWithWordTracking(sessionId, maleWav, window)
            if (played && sessionCounter.get() == sessionId) {
                abandonAudioFocus()
                _state.value = RecitationWindowState()
            }
            return played
        } catch (_: Throwable) {
            return false
        } finally {
            runCatching { rawWav.delete() }
            runCatching { maleWav.delete() }
        }
    }

    private suspend fun playTransformedWavWithWordTracking(
        sessionId: Int,
        wavFile: File,
        window: List<ArabicWordToken>
    ): Boolean {
        val mp = MediaPlayer()
        activeMediaPlayer = mp
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(wavFile.absolutePath)
            withContext(Dispatchers.IO) {
                mp.prepare()
            }
            if (sessionCounter.get() != sessionId) {
                runCatching { mp.release() }
                if (activeMediaPlayer === mp) activeMediaPlayer = null
                return true
            }

            val totalMs = mp.duration.coerceAtLeast(600)
            val weights = window.map { estimateArabicWordDurationMs(it.text).toFloat() }
            val totalWeight = weights.sum().coerceAtLeast(1f)
            var accWeight = 0f
            val wordEndMs = weights.map { w ->
                accWeight += w
                ((accWeight / totalWeight) * totalMs).roundToInt()
            }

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
                        val posMs = runCatching { mp.currentPosition }.getOrDefault(totalMs)
                        var matchedPos = window.lastIndex
                        for (i in wordEndMs.indices) {
                            if (posMs <= wordEndMs[i] || i == wordEndMs.lastIndex) {
                                matchedPos = i
                                break
                            }
                        }
                        val cur = _state.value
                        if (cur.activePosInWindow != matchedPos && cur.words.isNotEmpty()) {
                            _state.value = cur.copy(activePosInWindow = matchedPos, isPlaying = true)
                        }
                        val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                        if (!playing && posMs > 80) {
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

    /**
     * Parses a 16-bit PCM WAV file, converts female/high TTS speech into a rich male baritone voice
     * via WSOLA time-scale compression + Catmull-Rom cubic formant-lowering resampling + subtle chest
     * warmth and early acoustic reflection, and writes the resulting WAV to [outputWav].
     */
    private fun transformWavToMaleBaritone(
        inputWav: File,
        outputWav: File,
        pitchAndFormantScale: Float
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
        if (channels == 1) {
            for (i in 0 until totalFrames) {
                mono[i] = bb.getShort(readPos).toFloat() / 32768f
                readPos += 2
            }
        } else {
            for (i in 0 until totalFrames) {
                val l = bb.getShort(readPos).toFloat()
                val r = bb.getShort(readPos + 2).toFloat()
                mono[i] = (l + r) / 65536f
                readPos += 4
            }
        }

        // 1. WSOLA time-scale compression by pitchAndFormantScale (e.g. 0.69x duration, same pitch)
        val compressed = wsolaTimeScale(mono, sampleRate, pitchAndFormantScale)
        if (compressed.size < 64) return false

        // 2. Catmull-Rom 4-tap cubic resampling at step = pitchAndFormantScale
        // Restores original duration while lowering BOTH pitch F0 and vocal tract formants!
        val outLen = (compressed.size / pitchAndFormantScale).toInt().coerceAtLeast(64)
        val resampled = FloatArray(outLen)
        val maxIdx = compressed.lastIndex
        for (i in 0 until outLen) {
            val srcPos = i * pitchAndFormantScale
            val idx1 = srcPos.toInt().coerceIn(0, maxIdx)
            val t = srcPos - idx1
            val p0 = compressed[(idx1 - 1).coerceAtLeast(0)]
            val p1 = compressed[idx1]
            val p2 = compressed[(idx1 + 1).coerceAtMost(maxIdx)]
            val p3 = compressed[(idx1 + 2).coerceAtMost(maxIdx)]
            val t2 = t * t
            val t3 = t2 * t
            resampled[i] = 0.5f * (
                (2f * p1) +
                    (-p0 + p2) * t +
                    (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
                    (-p0 + 3f * p1 - 3f * p2 + p3) * t3
                )
        }

        // 3. Warm male baritone shaping (gentle 180Hz chest warmth + 5.2kHz air smoothness + 18ms mosque warmth)
        val alphaChest = (2f * PI.toFloat() * 185f / sampleRate).coerceIn(0.01f, 0.25f)
        val alphaSmooth = (2f * PI.toFloat() * 5200f / sampleRate).coerceIn(0.25f, 0.92f)
        val reflectionDelay = (sampleRate * 0.018f).toInt().coerceIn(64, 1024)
        var chestLp = 0f
        var highLp = 0f
        val shaped = FloatArray(outLen)
        var peak = 0.001f

        for (i in 0 until outLen) {
            val x = resampled[i]
            chestLp += alphaChest * (x - chestLp)
            val warmed = x + 0.18f * chestLp
            highLp += alphaSmooth * (warmed - highLp)
            val earlyRef = if (i >= reflectionDelay) resampled[i - reflectionDelay] * 0.08f else 0f
            val y = highLp + earlyRef
            shaped[i] = y
            val a = abs(y)
            if (a > peak) peak = a
        }

        val gain = (0.90f / peak).coerceAtMost(1.8f)
        val fadeSamples = (sampleRate * 0.010f).toInt().coerceAtMost(outLen / 4)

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
            if (i < fadeSamples) {
                env = i.toFloat() / fadeSamples
            } else if (i > outLen - fadeSamples) {
                env = (outLen - i).toFloat() / fadeSamples
            }
            val sample = (shaped[i] * gain * env).coerceIn(-0.99f, 0.99f)
            outBuffer.putShort((sample * 32767f).roundToInt().toShort())
        }

        outputWav.writeBytes(outBuffer.array())
        return true
    }

    private fun wsolaTimeScale(
        input: FloatArray,
        sampleRate: Int,
        alpha: Float
    ): FloatArray {
        val rawFrame = (sampleRate * 0.026f).toInt().coerceIn(256, 1536)
        val frameSize = rawFrame and 1.inv() // Strictly even so 50% overlap Hann sums to 1.0
        val synHop = frameSize / 2
        val anaHop = (synHop / alpha).roundToInt().coerceAtLeast(1)
        val tolerance = (sampleRate * 0.006f).toInt().coerceIn(24, 220)

        if (input.size <= frameSize + tolerance) return input

        val hann = FloatArray(frameSize) { i ->
            0.5f * (1f - cos(2f * PI.toFloat() * i / frameSize))
        }

        val estOutLen = (input.size * alpha * 1.35f).toInt() + frameSize * 4
        val output = FloatArray(estOutLen)

        // Seed first frame directly
        for (i in 0 until frameSize) {
            output[i] = input[i] * hann[i]
        }

        var outPos = synHop
        var naturalAnaPos = anaHop

        while (naturalAnaPos + frameSize < input.size && outPos + frameSize < output.size) {
            val searchStart = (naturalAnaPos - tolerance).coerceAtLeast(0)
            val searchEnd = (naturalAnaPos + tolerance).coerceAtMost(input.size - frameSize)
            var bestOffset = naturalAnaPos
            var bestCorr = -1f

            var cand = searchStart
            while (cand <= searchEnd) {
                var num = 0f
                var eRef = 0f
                var eCand = 0f
                var j = 0
                while (j < synHop) {
                    val r = output[outPos + j]
                    val c = input[cand + j]
                    num += r * c
                    eRef += r * r
                    eCand += c * c
                    j += 2
                }
                val denom = sqrt((eRef * eCand).toDouble()).toFloat() + 1e-6f
                val corr = num / denom
                if (corr > bestCorr) {
                    bestCorr = corr
                    bestOffset = cand
                }
                cand += 2
            }

            for (i in 0 until frameSize) {
                output[outPos + i] += input[bestOffset + i] * hann[i]
            }

            outPos += synHop
            naturalAnaPos = bestOffset + anaHop
        }

        val actualLen = (outPos + synHop).coerceIn(1, output.size)
        return output.copyOf(actualLen)
    }

    /**
     * Converts a 5-word Uthmani/Dua window into ONE continuous connected Classical Arabic phrase
     * following Tajweed rules:
     * - Hamzat al-Wasl (ٱ): pronounced cleanly at phrase start (Al- / I- / U-) and elided in
     *   connected speech (Wasl) for subsequent words so "بِسْمِ ٱللَّهِ" flows seamlessly.
     * - Dagger Alif (ٰ), small Waw (ۥ), small Ya (ۦ) expanded into full phonetic lengthening.
     * - Harakaat (Fatha, Kasra, Damma, Sukoon, Shaddah, Tanween) & Madda preserved intact.
     * - Only natural Waqf punctuation retained when mid-phrase; zero synthetic silence gaps.
     */
    private fun buildTajweedConnectedPhrase(
        window: List<ArabicWordToken>
    ): Pair<String, List<PhraseWordSpan>> {
        val sb = StringBuilder()
        val spans = ArrayList<PhraseWordSpan>(window.size)

        window.forEachIndexed { idx, token ->
            val raw = token.text
            val hadStrongWaqf = idx < window.lastIndex && WAQF_PAUSE_MARKS_REGEX.containsMatchIn(raw)
            val spokenWord = normalizeWordWithTajweedRules(raw, isPhraseStart = idx == 0)
            if (spokenWord.isNotEmpty()) {
                if (sb.isNotEmpty()) sb.append(' ')
                val start = sb.length
                sb.append(spokenWord)
                val end = sb.length
                spans.add(PhraseWordSpan(posInWindow = idx, startOffset = start, endOffset = end))
                if (hadStrongWaqf) {
                    sb.append('،')
                }
            }
        }
        return sb.toString() to spans
    }

    private fun normalizeWordWithTajweedRules(rawWord: String, isPhraseStart: Boolean): String {
        var w = rawWord
            .replace(WAQF_PAUSE_MARKS_REGEX, "")
            .replace(SILENT_UTHMANI_MARKS_REGEX, "")
            .trim()
        if (w.isEmpty()) return ""

        // Canonical Uthmani Tajweed expansions (Dagger Alif, Allah, Rahman, Madd)
        w = w
            .replace("لَّٰه", "لَّاه")
            .replace("لّٰه", "لَّاه")
            .replace("رَّحْمَٰن", "رَّحْمَان")
            .replace("رَّحْمٰن", "رَّحْمَان")
            .replace("إِلَٰه", "إِلَاه")
            .replace("ذَٰلِك", "ذَالِك")
            .replace("هَٰذَا", "هَاذَا")
            .replace("هَٰذِه", "هَاذِه")
            .replace("سَمَٰوَات", "سَمَاوَات")
            .replace("صَلَوٰة", "صَلَاة")
            .replace("زَكَوٰة", "زَكَاة")
            .replace("حَيَوٰة", "حَيَاة")
            .replace("ٰ", "ا")
            .replace("ۥ", "و")
            .replace("ۦ", "ي")

        // Apply Hamzat al-Wasl (ٱ) Tajweed rules:
        if (w.contains('ٱ')) {
            if (isPhraseStart && w.startsWith('ٱ')) {
                w = when {
                    w.startsWith("ٱل") -> "أَل" + w.substring(2) // Definite article Al- takes Fatha
                    HAMZAT_WASL_NOMINAL_KASRA.any { w.startsWith(it) } -> "إِ" + w.substring(1)
                    IMPERATIVE_DAMMA_REGEX.containsMatchIn(w) -> "أُ" + w.substring(1)
                    else -> "إِ" + w.substring(1)
                }
            } else {
                // Connected speech (Wasl): Hamzat al-Wasl is dropped in pronunciation
                w = w.replace("ٱ", "")
            }
        }

        // Remove silent final Alif after Waw Jama'ah (e.g. آمَنُوا۟ -> آمَنُوا without glitching TTS)
        w = w.replace("۟", "")
        return w.trim()
    }

    private fun handleSpeechError(sessionId: Int, window: List<ArabicWordToken>) {
        scope.launch {
            if (sessionCounter.get() == sessionId) {
                abandonAudioFocus()
                runVisualFallbackCadence(sessionId, window)
            }
        }
    }

    private fun runProportionalVisualHighlight(
        sessionId: Int,
        window: List<ArabicWordToken>,
        shouldStopEarly: () -> Boolean
    ) {
        fallbackCadenceJob?.cancel()
        fallbackCadenceJob = scope.launch {
            for (idx in window.indices) {
                if (sessionCounter.get() != sessionId || shouldStopEarly()) return@launch
                val cur = _state.value
                if (cur.words.isNotEmpty()) {
                    _state.value = cur.copy(activePosInWindow = idx, isPlaying = true)
                }
                val durationMs = estimateArabicWordDurationMs(window[idx].text)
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
        return (310L + coreCount * 58L + (if (hasMadd) 140L else 0L) + (if (hasShaddah) 65L else 0L))
            .coerceIn(390L, 960L)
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
     * Produces a smooth, connected male Qari baritone WAV file for a standalone Arabic paragraph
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
        val clauses = splitArabicPhraseIntoClauses(fullPhrase, maxCharsPerClause = 320)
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
                            engine.setPitch(if (selectedVoiceIsConfirmedMale) 0.94f else 1.0f)
                            engine.setSpeechRate(0.88f)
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
                val shiftFactor = when {
                    selectedVoiceIsConfirmedMale -> 0.90f
                    selectedVoiceIsConfirmedFemale -> 0.69f
                    else -> 0.74f
                }
                return withContext(Dispatchers.Default) {
                    transformWavToMaleBaritone(mergedRaw, targetWavFile, shiftFactor)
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
            for (i in maxCharsPerClause downTo (maxCharsPerClause / 2)) {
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

        for (file in parts) {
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
