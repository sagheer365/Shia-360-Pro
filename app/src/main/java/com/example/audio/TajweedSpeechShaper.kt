package com.example.audio

/**
 * Shapes Uthmani / Indo-Pak Arabic text so an Arabic voice holds Madd and keeps short vowels short.
 * Kotlin port of tajweed-speech.ts.
 */
object TajweedSpeechShaper {

    private const val FATHA = '\u064E'
    private const val KASRA = '\u0650'
    private const val DAMMA = '\u064F'
    private const val SUKUN = '\u0652'
    private const val SHADDA = '\u0651'
    private const val FATHATAN = '\u064B'
    private const val DAMMATAN = '\u064C'
    private const val KASRATAN = '\u064D'
    private const val MADDAH = '\u0653'
    private const val INVERTED_DAMMA = '\u0657'
    private const val DAGGER = '\u0670'
    private const val QURAN_SUKUN = '\u06E1'
    private const val ALEF = '\u0627'
    private const val ALEF_MAKSURA = '\u0649'
    private const val WAW = '\u0648'
    private const val YA = '\u064A'
    private const val WASLA = '\u0671'
    private const val ALEF_MADDA = '\u0622'

    private val HAMZA = setOf('\u0621', '\u0623', '\u0625', '\u0624', '\u0626', ALEF_MADDA)

    data class Cluster(val base: Char, var marks: String = "")
    data class ShapedWord(val text: String, val counts: Int)
    data class ShapedPhrase(val text: String, val rate: Float)

    private fun isSpokenMark(cp: Int): Boolean {
        return (cp in 0x064B..0x0653) ||
            cp == 0x0657 ||
            cp == 0x0670 ||
            cp == 0x06E1 ||
            cp == 0x0651
    }

    private fun isCombining(cp: Int): Boolean {
        return (cp in 0x064B..0x065F) ||
            cp == 0x0670 ||
            (cp in 0x06D6..0x06ED)
    }

    private fun normalizeUrduScriptLetters(input: String): String {
        return input
            .replace("\uFDF2", "اللَّه")
            .replace('\u06CC', YA)
            .replace('\u06A9', '\u0643')
            .replace('\u06C1', '\u0647')
            .replace('\u06BE', '\u0647')
            .replace('\u06C3', '\u0629')
            .replace('\u0672', '\u0623')
            .replace('\uFE7E', SUKUN)
    }

    private fun clustersOf(word: String): List<Cluster> {
        val out = ArrayList<Cluster>(word.length)
        for (ch in word) {
            val cp = ch.code
            if (isCombining(cp)) {
                if (out.isNotEmpty() && isSpokenMark(cp)) {
                    out[out.lastIndex].marks += ch
                }
                continue
            }
            out.add(Cluster(base = ch, marks = ""))
        }
        return out
    }

    private fun vowelOf(marks: String): String {
        var vowel = ""
        for (ch in marks) {
            when (ch) {
                FATHA, FATHATAN -> vowel = "a"
                KASRA, KASRATAN -> vowel = "i"
                DAMMA, DAMMATAN, INVERTED_DAMMA -> vowel = "u"
            }
        }
        return vowel
    }

    private fun hasSukun(marks: String): Boolean {
        return marks.contains(SUKUN) || marks.contains(QURAN_SUKUN)
    }

    private fun spokenMarks(marks: String): String {
        var vowel = ""
        var shadda = ""
        var sukun = ""
        for (ch in marks) {
            if (ch == DAGGER) continue
            if (ch == SHADDA) {
                shadda = SHADDA.toString()
            } else if (ch == SUKUN || ch == QURAN_SUKUN) {
                sukun = SUKUN.toString()
            } else if (
                ch == FATHA || ch == KASRA || ch == DAMMA ||
                ch == FATHATAN || ch == DAMMATAN || ch == KASRATAN ||
                ch == INVERTED_DAMMA || ch == MADDAH
            ) {
                vowel = when (ch) {
                    INVERTED_DAMMA -> DAMMA.toString()
                    MADDAH -> ""
                    else -> ch.toString()
                }
            }
        }
        return shadda + vowel + sukun
    }

    private fun maddOf(cluster: Cluster, prev: String): String {
        if (cluster.base == WASLA) return ""
        val own = vowelOf(cluster.marks)
        if (own.isNotEmpty()) return ""
        if ((cluster.base == ALEF || cluster.base == ALEF_MAKSURA) && prev == "a") return "a"
        if (cluster.base == WAW && prev == "u") return "u"
        if (cluster.base == YA && prev == "i") return "i"
        return ""
    }

    private fun countsFor(next: Cluster?, sameWord: Boolean): Int {
        if (next == null) return 2
        if (HAMZA.contains(next.base)) return if (sameWord) 5 else 4
        if (hasSukun(next.marks) || next.marks.contains(SHADDA)) return 6
        return 2
    }

    private fun vowelLetter(vowel: String): Char {
        return when (vowel) {
            "u" -> WAW
            "i" -> YA
            else -> ALEF
        }
    }

    private fun shapeWord(
        word: String,
        nextWord: List<Cluster>?,
        phraseStart: Boolean
    ): ShapedWord {
        val clusters = clustersOf(word)
        val out = StringBuilder(word.length + 4)
        var prev = ""
        var longest = 1

        fun mark(counts: Int) {
            if (counts > longest) longest = counts
        }

        var index = 0
        while (index < clusters.size) {
            val cluster = clusters[index]
            val next = if (index + 1 < clusters.size) clusters[index + 1] else nextWord?.firstOrNull()
            val sameWord = index + 1 < clusters.size

            if (index == 0 && cluster.base == WASLA) {
                if (phraseStart) {
                    out.append(ALEF).append(FATHA)
                    prev = "a"
                }
                index++
                continue
            }

            if (cluster.marks.contains(INVERTED_DAMMA) && next?.base == ALEF_MAKSURA && sameWord) {
                out.append(cluster.base).append(FATHATAN).append(ALEF_MAKSURA)
                prev = ""
                index += 2
                continue
            }

            if (cluster.base == ALEF_MADDA) {
                val counts = countsFor(next, sameWord)
                mark(counts)
                out.append('\u0623').append(FATHA).append(ALEF)
                prev = ""
                index++
                continue
            }

            val kind = maddOf(cluster, prev)
            if (kind.isNotEmpty()) {
                val counts = countsFor(next, sameWord)
                mark(counts)
                out.append(vowelLetter(kind))
                prev = ""
                index++
                continue
            }

            if (cluster.marks.contains(DAGGER)) {
                val counts = countsFor(next, sameWord)
                mark(maxOf(counts, 2))
                val marks = spokenMarks(cluster.marks)
                val withFatha = if (marks.contains(FATHA) || marks.contains(FATHATAN)) {
                    marks
                } else {
                    "$marks$FATHA"
                }
                out.append(cluster.base).append(withFatha).append(ALEF)
                prev = ""
                index++
                continue
            }

            val base = if (cluster.base == WASLA) ALEF else cluster.base
            out.append(base).append(spokenMarks(cluster.marks))
            prev = vowelOf(cluster.marks)
            index++
        }

        return ShapedWord(text = out.toString(), counts = longest)
    }

    fun shapeTajweedPhrase(phrase: String): ShapedPhrase {
        val cleaned = normalizeUrduScriptLetters(phrase).trim()
        val words = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return ShapedPhrase(text = "", rate = 0.86f)

        var longest = 1
        val shaped = words.mapIndexed { index, word ->
            val next = if (index + 1 < words.size) clustersOf(words[index + 1]) else null
            val piece = shapeWord(word, next, index == 0)
            if (piece.counts > longest) longest = piece.counts
            piece.text
        }
        val text = shaped.joinToString(" ")
        val rate = when {
            longest >= 6 -> 0.58f
            longest >= 4 -> 0.70f
            else -> 0.86f
        }
        return ShapedPhrase(text = text, rate = rate)
    }
}
