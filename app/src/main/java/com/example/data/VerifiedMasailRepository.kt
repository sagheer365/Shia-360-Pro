package com.example.data

import android.content.Context
import org.json.JSONArray

data class VerifiedMasalaItem(
    val id: String,
    val originalQuestion: String,
    val verifiedAnswer: String,
    val category: String,
    val sourceName: String,
    val bookName: String,
    val chapter: String,
    val masalaNumber: String,
    val pageNumber: Int,
    val officialSourceUrl: String,
    val verificationStatus: String,
    val searchAliases: String = ""
)

object VerifiedMasailRepository {
    private const val VERIFIED_MASAIL_ASSET = "data/verified_masail.json"
    const val UNVERIFIED_FALLBACK_MESSAGE_UR =
        "معذرت، اس سوال کا مستند جواب فی الحال ہماری Offline Library میں موجود نہیں۔ براہ کرم اصل شرعی ماخذ سے رجوع کریں۔"

    @Volatile
    private var cachedMasail: List<VerifiedMasalaItem>? = null

    fun loadAllVerifiedMasail(context: Context): List<VerifiedMasalaItem> {
        cachedMasail?.let { return it }
        synchronized(this) {
            cachedMasail?.let { return it }
            val result = ArrayList<VerifiedMasalaItem>(110)
            val seenIds = HashSet<String>()

            // 1. Load curated verified Masail (Traveler's fast, Qasr prayer, Wudu, Ghusl, Fasting invalidators, etc.)
            runCatching {
                val jsonText = context.assets.open(VERIFIED_MASAIL_ASSET)
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                val arr = JSONArray(jsonText)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val status = obj.optString("verificationStatus", "Verified").trim()
                    if (!status.equals("Verified", ignoreCase = true)) continue
                    val id = obj.optString("id", "verified_masala_$i")
                    if (seenIds.add(id)) {
                        result.add(
                            VerifiedMasalaItem(
                                id = id,
                                originalQuestion = obj.optString("originalQuestion", "").trim(),
                                verifiedAnswer = obj.optString("verifiedAnswer", "").trim(),
                                category = obj.optString("category", "فقہی مسائل").trim(),
                                sourceName = obj.optString(
                                    "sourceName",
                                    "دفترِ حضرت آیت اللہ العظمیٰ سید علی حسینی سیستانی (دام ظلہ)"
                                ).trim(),
                                bookName = obj.optString(
                                    "bookName",
                                    "توضیح المسائل (اردو) — آیت اللہ العظمیٰ سید علی حسینی سیستانی"
                                ).trim(),
                                chapter = obj.optString("chapter", "").trim(),
                                masalaNumber = obj.optString("masalaNumber", "").trim(),
                                pageNumber = obj.optInt("pageNumber", 16).coerceIn(1, AmalTozihRepository.TOTAL_PDF_PAGES),
                                officialSourceUrl = obj.optString("officialSourceUrl", "https://www.sistani.org/urdu/").trim(),
                                verificationStatus = "Verified",
                                searchAliases = obj.optString("searchAliases", "").trim()
                            )
                        )
                    }
                }
            }

            // 2. Also include all 85 verbatim extracted Masail from pages 16-30 of Tozih ul Masail PDF
            val amalItems = AmalTozihRepository.loadAllItems(context)
            for (item in amalItems) {
                if (!item.id.startsWith("masalah_")) continue
                val numPart = item.id.removePrefix("masalah_")
                val masalaId = "tozih_masala_$numPart"
                if (seenIds.add(masalaId)) {
                    result.add(
                        VerifiedMasalaItem(
                            id = masalaId,
                            originalQuestion = item.question,
                            verifiedAnswer = item.answer,
                            category = item.category,
                            sourceName = "دفترِ حضرت آیت اللہ العظمیٰ سید علی حسینی سیستانی (دام ظلہ)",
                            bookName = "توضیح المسائل (اردو) — آیت اللہ العظمیٰ سید علی حسینی سیستانی",
                            chapter = item.title,
                            masalaNumber = "مسئلہ نمبر $numPart",
                            pageNumber = item.pdfPageNumber,
                            officialSourceUrl = "https://www.sistani.org/urdu/",
                            verificationStatus = "Verified",
                            searchAliases = buildRomanAliasesForChapter(item.title, numPart)
                        )
                    )
                }
            }

            cachedMasail = result
            return result
        }
    }

    fun findById(context: Context, id: String): VerifiedMasalaItem? {
        return loadAllVerifiedMasail(context).firstOrNull { it.id == id }
    }

    private fun buildRomanAliasesForChapter(titleUr: String, numPart: String): String = when {
        titleUr.contains("تقلید") -> "masala $numPart taqleed taqlid mujtahid aalam fatwa ihtiyat احتیاط واجب مجتہد اعلم تقلید"
        titleUr.contains("مطلق") || titleUr.contains("مضاف") -> "masala $numPart mutlaq muzaf pani water taharat طہارت مطلق مضاف پانی"
        titleUr.contains("کُر") -> "masala $numPart kur pani kurr water miqdar کُر پانی"
        titleUr.contains("قلیل") -> "masala $numPart qaleel pani qalil water قلیل پانی"
        titleUr.contains("جاری") -> "masala $numPart jari pani running water chashma جاری پانی"
        titleUr.contains("بارش") -> "masala $numPart barish ka pani rain water pak نجس چیز بارش سے پاک"
        titleUr.contains("کنویں") -> "masala $numPart kunwain ka pani well water کنویں کا پانی"
        titleUr.contains("پانی کے احکام") -> "masala $numPart pani ke ahkam water rulings jhoota پانی کے احکام"
        titleUr.contains("بیتُ الخلاء") || titleUr.contains("رفع حاجت") -> "masala $numPart baitul khala toilet washroom qibla taharat بیت الخلاء رفع حاجت"
        titleUr.contains("اِستِبراء") -> "masala $numPart istibra mazi wadi wazi shak رطوبت استبراء"
        titleUr.contains("نجاسات") || titleUr.contains("پیشاب") -> "masala $numPart najasat najis cheezain peshab pakhana khoon نجاسات پیشاب پاخانہ"
        else -> "masala $numPart"
    }
}
