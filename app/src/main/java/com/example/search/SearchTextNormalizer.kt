package com.example.search

import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

/**
 * High-speed, zero-regex-overhead offline multilingual normalizer, Arabic/Urdu affix stemmer,
 * phonetic skeleton mapper (catching typos like sbr/sabar/sabr, shadat/shehadat, gam/gham),
 * and zero-2D-array Damerau-Levenshtein comparator supporting Arabic, Urdu, English, and Roman Urdu.
 */
object SearchTextNormalizer {

    private val STOP_WORDS: Set<String> = setOf(
        "a", "an", "the", "of", "in", "on", "for", "to", "and", "or", "with", "from", "by",
        "is", "are", "was", "were", "be", "been", "being", "that", "this", "it", "at", "as",
        "about", "into", "unto", "can", "could", "may", "might", "shall", "should", "will", "would",
        "do", "does", "did", "i", "we", "you", "my", "our", "your", "while", "when", "during", "if",
        "ki", "ka", "ke", "ko", "se", "mein", "me", "main", "par", "pe",
        "aur", "liye", "liay", "k", "ya", "hai", "hain", "hn", "ho", "hon", "hoon", "hun",
        "tha", "thi", "the", "ne", "tu", "toh", "agar", "agr", "kya", "kia",
        "في", "من", "على", "إلى", "الى", "عن", "مع", "أن", "ان", "ما", "لا", "یا",
        "کا", "کی", "کے", "کو", "سے", "میں", "پر", "اور", "لئے", "لیے", "ہے", "ہیں", "ہو", "ہوں", "تو", "اگر", "کیا"
    )

    private val ROMAN_CANONICAL_SYNONYMS: Map<String, String> = mapOf(
        // Grief / Sorrow / Distress
        "gam" to "gham",
        "ghum" to "gham",
        "ghm" to "gham",
        "gumm" to "gham",
        "dukh" to "gham",
        "ranj" to "gham",
        "udasi" to "sadness",
        "udaasi" to "sadness",
        "udaas" to "sadness",
        "pareshan" to "pareshani",
        "preshani" to "pareshani",
        "preshan" to "pareshani",
        "parishani" to "pareshani",
        "prshani" to "pareshani",
        "musibat" to "museebat",
        "museebat" to "museebat",
        "mushkilat" to "mushkil",
        "mushkilaat" to "mushkil",
        "mushkal" to "mushkil",
        "mshkl" to "mushkil",
        "dushwari" to "mushkil",
        "takleef" to "mushkil",
        "taklif" to "mushkil",
        // Patience / Sabr
        "saber" to "sabr",
        "subr" to "sabr",
        "sabar" to "sabr",
        "sabir" to "sabr",
        "sbr" to "sabr",
        "saboor" to "sabr",
        "bardasht" to "sabr",
        "hausla" to "sabr",
        "istiqamat" to "sabr",
        // Shahadat / Martyrdom / Karbala
        "shehadat" to "shahadat",
        "shahaadat" to "shahadat",
        "shahadt" to "shahadat",
        "shadat" to "shahadat",
        "shhdt" to "shahadat",
        "shaheed" to "shahadat",
        "shahid" to "shahadat",
        "shuhada" to "shahadat",
        "shohada" to "shahadat",
        "gawahi" to "shahadat",
        "karbla" to "karbala",
        "kerbala" to "karbala",
        "krbla" to "karbala",
        "ashoora" to "ashura",
        "ashurah" to "ashura",
        "arbayeen" to "arbaeen",
        "arbain" to "arbaeen",
        "azadari" to "aza",
        // Forgiveness / Repentance
        "magfirat" to "maghfirat",
        "maghfirah" to "maghfirat",
        "maghfrat" to "maghfirat",
        "mgfrt" to "maghfirat",
        "mafi" to "maafi",
        "muafi" to "maafi",
        "bakhshish" to "maghfirat",
        "gunah" to "gunahon",
        "gunaho" to "gunahon",
        "gunaah" to "gunahon",
        "tauba" to "tawbah",
        "toba" to "tawbah",
        "istighfar" to "maghfirat",
        "astaghfar" to "maghfirat",
        // Names & Titles
        "husain" to "hussain",
        "husayn" to "hussain",
        "hosein" to "hussain",
        "hussayn" to "hussain",
        "hasn" to "hasan",
        "hassan" to "hasan",
        "mehdi" to "mahdi",
        "mahdee" to "mahdi",
        "mohammad" to "muhammad",
        "mohammed" to "muhammad",
        "muhammed" to "muhammad",
        "rasool" to "muhammad",
        "rasul" to "muhammad",
        "nabi" to "muhammad",
        "jaffer" to "jafar",
        "jafer" to "jafar",
        "jaafar" to "jafar",
        "kazem" to "kazim",
        "kadhim" to "kazim",
        "rida" to "reza",
        "ridha" to "reza",
        "raza" to "reza",
        "fatimah" to "fatima",
        "zehra" to "zahra",
        "zahraa" to "zahra",
        "zaynab" to "zainab",
        "masoom" to "masumeen",
        "masoomin" to "masumeen",
        "masumin" to "masumeen",
        "masoomeen" to "masumeen",
        "ahlulbayt" to "masumeen",
        "ahlebait" to "masumeen",
        // Quranic Prophets, Personalities, Nations & Historical Topics
        "namrood" to "namrood",
        "namrud" to "namrood",
        "nimrod" to "namrood",
        "nimrood" to "namrood",
        "namrod" to "namrood",
        "firaon" to "firaun",
        "firoun" to "firaun",
        "firawn" to "firaun",
        "feroun" to "firaun",
        "pharoah" to "pharaoh",
        "pharao" to "pharaoh",
        "moosa" to "musa",
        "moses" to "musa",
        "ibraheem" to "ibrahim",
        "ebrahim" to "ibrahim",
        "abraham" to "ibrahim",
        "sabaa" to "saba",
        "sheba" to "saba",
        "bilkees" to "bilqis",
        "balqis" to "bilqis",
        "qarun" to "qaroon",
        "karoon" to "qaroon",
        "korah" to "qaroon",
        "qaron" to "qaroon",
        "haaman" to "haman",
        "zulqarnayn" to "zulqarnain",
        "dhulqarnain" to "zulqarnain",
        "dhulqarnayn" to "zulqarnain",
        "zulkarnain" to "zulqarnain",
        "yajooj" to "yajooj",
        "majooj" to "majooj",
        "yousuf" to "yusuf",
        "yousaf" to "yusuf",
        "joseph" to "yusuf",
        "suleman" to "sulaiman",
        "sulayman" to "sulaiman",
        "solomon" to "sulaiman",
        "dawud" to "dawood",
        "david" to "dawood",
        "nooh" to "nuh",
        "noah" to "nuh",
        "younus" to "yunus",
        "jonah" to "yunus",
        "eesa" to "isa",
        "jesus" to "isa",
        "mariam" to "maryam",
        "mary" to "maryam",
        "ayub" to "ayyub",
        "ghadeer" to "ghadir",
        "mubahila" to "mubahala",
        "wilayat" to "wilayah",
        "ashaab" to "ashab",
        "meraj" to "miraj",
        "mairaj" to "miraj",
        "meraaj" to "miraj",
        "badar" to "badr",
        "badr" to "badr",
        "ohad" to "uhud",
        "ohud" to "uhud",
        "khandak" to "khandaq",
        "ahzaab" to "ahzab",
        "hunain" to "hunayn",
        "hudaibiya" to "hudaybiyyah",
        "hudaybiya" to "hudaybiyyah",
        "hudaibiyah" to "hudaybiyyah",
        "khizr" to "khidr",
        "khizar" to "khidr",
        "samri" to "samiri",
        "saamri" to "samiri",
        "taloot" to "talut",
        "jaloot" to "jalut",
        "habeel" to "habil",
        "qabeel" to "qabil",
        "kabeel" to "qabil",
        "hood" to "hud",
        "saleh" to "salih",
        "samood" to "thamud",
        "samud" to "thamud",
        "shoaib" to "shuaib",
        "shoeb" to "shuaib",
        "zakaria" to "zakariya",
        "zakariyya" to "zakariya",
        "lukman" to "luqman",
        "ukhdud" to "ukhdood",
        "abrahaa" to "abraha",
        "ababeel" to "ababil",
        "tufan" to "flood",
        "toofan" to "flood",
        "kashti" to "ark",
        "kishti" to "ark",
        // Duas / Ziyarat / Quran / Namaz / Amaal
        "ziarat" to "ziyarat",
        "ziyarah" to "ziyarat",
        "ziyaarat" to "ziyarat",
        "kumail" to "kumayl",
        "kumeil" to "kumayl",
        "komail" to "kumayl",
        "tawasul" to "tawassul",
        "tawassal" to "tawassul",
        "nudbah" to "nudba",
        "nudbahh" to "nudba",
        "duaa" to "dua",
        "duayen" to "dua",
        "duae" to "dua",
        "munajat" to "dua",
        "nmaz" to "namaz",
        "namaaz" to "namaz",
        "salah" to "salat",
        "salaat" to "salat",
        "wudhu" to "wudu",
        "wazu" to "wudu",
        "wuzu" to "wudu",
        "ghufaila" to "ghufayla",
        "ghufaylah" to "ghufayla",
        "koran" to "quran",
        "quraan" to "quran",
        "surah" to "surah",
        "sura" to "surah",
        "ayat" to "ayah",
        "aayat" to "ayah",
        "hadees" to "hadith",
        "hadis" to "hadith",
        "kissaa" to "kisa",
        "kissa" to "kisa",
        "kisaa" to "kisa",
        "warith" to "waris",
        "vares" to "waris",
        "mashlul" to "mashlool",
        "joshn" to "jawshan",
        "joshan" to "jawshan",
        "ahed" to "ahad",
        "ahd" to "ahad",
        "mayyat" to "mayyit",
        "mayit" to "mayyit",
        "wehshat" to "wahshat",
        // Rizq / Healing / Parents / Help / General Islamic Concepts
        "rizaq" to "rizq",
        "rzq" to "rizq",
        "rozi" to "rizq",
        "rozee" to "rizq",
        "barkat" to "barakah",
        "barakat" to "barakah",
        "qarz" to "debt",
        "karz" to "debt",
        "bimari" to "beemari",
        "bimaree" to "beemari",
        "beemaree" to "beemari",
        "marz" to "beemari",
        "shafaa" to "shifa",
        "shefa" to "shifa",
        "sehat" to "health",
        "sihat" to "health",
        "waliden" to "walidain",
        "waldain" to "walidain",
        "maa" to "parents",
        "baap" to "parents",
        "madadgar" to "madad",
        "hifazat" to "protection",
        "hifazet" to "protection",
        "panah" to "protection",
        "izafa" to "increase",
        "rehmat" to "rahmat",
        "rahmath" to "rahmat",
        "rehm" to "rahmat",
        "shukar" to "shukr",
        "shukriya" to "shukr",
        "tawakkal" to "tawakkul",
        "tawakul" to "tawakkul",
        "jannat" to "jannah",
        "behisht" to "jannah",
        "dozakh" to "jahannam",
        "jahannum" to "jahannam",
        "aakhirat" to "akhirat",
        "akhrat" to "akhirat",
        "qayamat" to "qiyamah",
        "roza" to "fasting",
        "rozah" to "fasting",
        "roze" to "fasting",
        "rozay" to "fasting",
        "rozy" to "fasting",
        "rza" to "fasting",
        "fast" to "fasting",
        "fasts" to "fasting",
        "ramzan" to "ramadan",
        "ramazan" to "ramadan",
        "safar" to "safar",
        "safr" to "safar",
        "sfr" to "safar",
        "musafir" to "safar",
        "musaafir" to "safar",
        "mosafer" to "safar",
        "travel" to "safar",
        "travelling" to "safar",
        "traveling" to "safar",
        "traveler" to "safar",
        "traveller" to "safar",
        "journey" to "safar",
        "qasr" to "qasr",
        "kasr" to "qasr",
        "taqleed" to "taqlid",
        "taqlid" to "taqlid",
        "mujtahid" to "taqlid",
        "sistani" to "taqlid",
        "taharat" to "taharat",
        "tahaarat" to "taharat",
        "kurr" to "kur",
        "qaleel" to "qalil",
        "muzaf" to "muzaf",
        "mutlaq" to "mutlaq",
        "istibra" to "istibra",
        "istibraa" to "istibra",
        "najasat" to "najasat",
        "najis" to "najasat",
        "peshab" to "peshab",
        "pakhana" to "pakhana",
        "ghusal" to "ghusl",
        "ghusl" to "ghusl",
        "janabat" to "janabat",
        "tayammum" to "tayammum",
        "tayamum" to "tayammum",
        "masala" to "masail",
        "masalah" to "masail",
        "masla" to "masail",
        "masail" to "masail",
        "masael" to "masail",
        "sadqa" to "sadaqah",
        "sadqah" to "sadaqah",
        "khairat" to "charity",
        "hidayat" to "guidance",
        "ilm" to "knowledge",
        "hikmat" to "wisdom",
        "taqwa" to "piety",
        "imaan" to "iman",
        "maut" to "death",
        "qabr" to "grave",
        "amaal" to "amal",
        "aamal" to "amal",
        // Normalized Urdu / Arabic variant forms
        "روزے" to "روزه",
        "روزون" to "روزه",
        "روزہ" to "روزه",
        "مسافرون" to "مسافر",
        "مسافروں" to "مسافر",
        "دعايي" to "دعا",
        "دعاي" to "دعا",
        "دعاون" to "دعا",
        "زيارتي" to "زيارت",
        "زياره" to "زيارت",
        "احاديث" to "حديث",
        "صلوه" to "صلاه",
        "كساء" to "كسا",
        "كربلاء" to "كربلا",
        "عاشوراء" to "عاشورا",
        "شهداء" to "شهدا",
        "شهيدون" to "شهيد",
        "شهادتين" to "شهادت",
        "زهراء" to "زهرا",
        "گناهون" to "گناه",
        "پريشانيون" to "پريشاني",
        "مشكلات" to "مشكل",
        "مشكلي" to "مشكل",
        "صبرون" to "صبر",
        "صابرين" to "صابر"
    )

    /**
     * Bidirectional cross-script equivalence groups (all entries normalized at init).
     * Maps Arabic <-> Urdu <-> English <-> Roman Urdu across the entire Islamic library.
     */
    private val MULTILINGUAL_EQUIVALENCE_GROUPS: List<Set<String>> = listOf(
        setOf("allah", "god", "lord", "الله", "خدا", "رب", "الهي", "اللهم"),
        setOf("ali", "علي", "مرتضي", "حيدر"),
        setOf("ya", "يا"),
        setOf("imam", "امام", "ائمه"),
        setOf("hussain", "husayn", "حسين", "ابا عبدالله", "سيد الشهدا"),
        setOf("hasan", "حسن", "مجتبي"),
        setOf("fatima", "فاطمه", "زهرا", "zahra", "بتول"),
        setOf("muhammad", "محمد", "رسول", "نبي", "مصطفي", "پيغمبر", "prophet"),
        setOf("mahdi", "مهدي", "قائم", "حجت", "صاحب الزمان", "منتظر"),
        setOf("sajjad", "سجاد", "زين العابدين"),
        setOf("baqir", "باقر"),
        setOf("sadiq", "صادق", "جعفر", "jafar"),
        setOf("kazim", "كاظم", "موسي", "musa"),
        setOf("reza", "رضا"),
        setOf("taqi", "تقي", "جواد", "jawad"),
        setOf("naqi", "نقي", "هادي", "hadi"),
        setOf("askari", "عسكري"),
        setOf("abbas", "عباس", "علمدار"),
        setOf("zainab", "زينب"),
        setOf("masumeen", "masoom", "infallibles", "معصومين", "معصوم", "اهل بيت", "ahlulbayt"),
        setOf("karbala", "كربلا", "نينوي", "طف"),
        setOf("ashura", "عاشورا", "محرم", "muharram"),
        setOf("arbaeen", "اربعين", "چهلم"),
        setOf("dua", "supplication", "supplicate", "invocation", "invoke", "beseech", "دعا", "دعاء", "مناجات", "التجا"),
        setOf("ziyarat", "زيارت", "زياره", "سلام"),
        setOf("tawassul", "توسل"),
        setOf("kumayl", "كميل"),
        setOf("nudba", "ندبه"),
        setOf("ahad", "عهد"),
        setOf("kisa", "كسا", "كساء"),
        setOf("hadith", "tradition", "saying", "حديث", "قول", "ارشاد"),
        setOf("mashlool", "مشلول"),
        setOf("jawshan", "جوشن", "كبير", "kabeer"),
        setOf("waris", "وارث"),
        setOf("faraj", "فرج"),
        setOf("sabah", "صباح"),
        setOf("simat", "سمات"),
        setOf("mujeer", "مجير"),
        setOf("yastasheer", "يستشير"),
        setOf("adeela", "عديله"),
        setOf("namaz", "salat", "prayer", "prayers", "نماز", "صلاه", "صلاة"),
        setOf("mayyit", "funeral", "ميت", "جنازه"),
        setOf("wahshat", "وحشت"),
        setOf("shab", "شب", "tahajjud", "تهجد", "ليل"),
        setOf("ghufayla", "غفيله"),
        setOf("jaffar", "جعفر طيار", "tayyar"),
        setOf("wudu", "ablution", "وضو"),
        setOf("amal", "deeds", "اعمال", "عمل"),
        setOf("quran", "قران", "surah", "سوره", "ayah", "آيت", "ايه", "آية"),
        setOf("yaseen", "yasin", "يس", "ياسين"),
        setOf("rahman", "رحمن", "الرحمن"),
        setOf("waqiah", "waqia", "واقعه"),
        setOf("mulk", "ملك"),
        setOf("kahf", "كهف"),
        setOf("qadr", "قدر"),
        setOf("ikhlas", "اخلاص", "توحيد"),
        setOf("fatiha", "فاتحه", "حمد"),
        setOf("sabr", "patience", "patient", "steadfast", "steadfastness", "perseverance", "persevere", "endure", "endurance", "صبر", "صبور", "صابر", "صابرين", "اصبر", "اصبروا", "شكيبايي", "برداشت", "استقامت", "حوصله"),
        setOf("shifa", "healing", "heal", "cure", "health", "wellness", "recovery", "شفا", "شافي", "اشف", "بيماري", "beemari", "صحت", "عافيت", "مرض", "تندرستي"),
        setOf("rizq", "sustenance", "provision", "provide", "livelihood", "abundance", "bounty", "barakah", "wealth", "رزق", "رازق", "ارزق", "ارزقنا", "يرزق", "روزي", "معاش", "بركت", "كشادگي", "وسعت"),
        setOf("maghfirat", "maafi", "forgiveness", "forgive", "pardon", "pardoner", "repentance", "repent", "tawbah", "sin", "sins", "gunahon", "مغفرت", "غفران", "غفر", "اغفر", "غفور", "توبه", "استغفار", "معافي", "بخشش", "گناه", "ذنب", "ذنوب", "خطا"),
        setOf("gham", "grief", "grieve", "grieving", "sorrow", "sad", "sadness", "mourn", "mourning", "anguish", "despair", "غم", "غمگين", "حزن", "حزين", "تحزن", "يحزنون", "اندوه", "رنج", "اداسي", "اداس", "عزا", "نوحه", "بكاء"),
        setOf("pareshani", "anxiety", "worry", "worried", "distress", "trouble", "affliction", "پريشاني", "پريشان", "اضطراب", "كرب", "هم", "بي چيني", "مصيبت", "museebat"),
        setOf("mushkil", "difficulty", "difficult", "hardship", "adversity", "trial", "trials", "burden", "مشكل", "مشكلات", "دشواري", "سختي", "عسر", "شدت", "تنگدستي", "آزمايش"),
        setOf("shahadat", "martyrdom", "martyr", "martyrs", "witness", "witnesses", "testify", "testimony", "شهادت", "شهاده", "شهيد", "شهدا", "شهداء", "اشهد", "شاهد", "گواه", "گواهي", "مظلوم"),
        setOf("walidain", "parents", "father", "mother", "والدين", "والد", "والده", "ابوين", "ماں", "باپ"),
        setOf("madad", "help", "aid", "succor", "protection", "protect", "refuge", "shelter", "guardian", "مدد", "نصرت", "نصر", "انصر", "پناه", "حفاظت", "حفظ", "امان", "عافيت", "اعوذ"),
        setOf("knowledge", "wisdom", "guidance", "guide", "light", "truth", "علم", "حكمت", "حكمه", "هدايت", "هدي", "نور", "حق"),
        setOf("rahmat", "mercy", "merciful", "compassion", "compassionate", "رحمت", "رحمه", "رحيم", "رحمان"),
        setOf("shukr", "gratitude", "grateful", "thankful", "thanks", "thankfulness", "شكر", "شاكر", "شكور"),
        setOf("tawakkul", "trust", "reliance", "rely", "توكل", "متوكل", "وكيل", "اعتماد"),
        setOf("jannah", "paradise", "heaven", "garden", "gardens", "جنت", "جنه", "فردوس", "بهشت"),
        setOf("jahannam", "hell", "hellfire", "fire", "جهنم", "نار", "دوزخ", "عذاب"),
        setOf("akhirat", "hereafter", "resurrection", "judgment", "qiyamah", "آخرت", "آخره", "قيامت", "قيامه"),
        setOf("fasting", "fast", "roza", "rozay", "roze", "ramadan", "روزه", "روزے", "روزون", "صوم", "صيام", "رمضان", "افطار"),
        setOf("safar", "musafir", "travel", "travelling", "traveling", "traveler", "traveller", "journey", "qasr", "سفر", "مسافر", "قصر", "وطن", "حد ترخص"),
        setOf("taqlid", "taqleed", "mujtahid", "aalam", "fatwa", "ihtiyat", "sistani", "تقلید", "مجتہد", "اعلم", "فتوی", "احتیاط", "سیستانی"),
        setOf("taharat", "water", "pani", "kur", "qalil", "mutlaq", "muzaf", "barish", "طہارت", "پانی", "کر", "قلیل", "مطلق", "مضاف", "جاری", "بارش", "کنویں"),
        setOf("najasat", "najis", "impure", "peshab", "pakhana", "istibra", "نجاسات", "نجس", "پاک", "پیشاب", "پاخانہ", "استبراء", "بیت الخلاء", "رفع حاجت"),
        setOf("ghusl", "ghusal", "janabat", "bath", "غسل", "جنابت", "ترتیبی", "ارتماسی"),
        setOf("charity", "alms", "zakat", "khums", "sadaqah", "زكاه", "زكات", "خمس", "صدقه", "خيرات", "انفاق"),
        setOf("justice", "just", "equity", "fair", "عدل", "عدالت", "قسط", "انصاف"),
        setOf("piety", "righteous", "righteousness", "godfearing", "تقوي", "متقين", "صالح", "نيك"),
        setOf("iman", "faith", "belief", "believe", "believer", "believers", "ايمان", "مومن", "مومنين", "امين"),
        setOf("death", "die", "grave", "موت", "وفات", "وصال", "قبر", "برزخ"),
        setOf("debt", "poverty", "قرض", "دين", "تنگدستي", "فقر"),
        // Quranic Personalities, Prophets, Nations & Historical References
        setOf("firaun", "firaon", "pharaoh", "فرعون", "فراعنه"),
        setOf("namrood", "nimrod", "نمرود", "النمرود"),
        setOf("saba", "sheba", "bilqis", "سبا", "سبأ", "بلقيس"),
        setOf("qaroon", "qarun", "korah", "قارون"),
        setOf("haman", "هامان", "ہامان"),
        setOf("musa", "moosa", "moses", "موسي", "موسی"),
        setOf("ibrahim", "ibraheem", "abraham", "ابراهيم", "ابراہیم"),
        setOf("zulqarnain", "dhulqarnayn", "ذوالقرنين", "ذو القرنين", "ذوالقرنین"),
        setOf("kahf", "cave", "كهف", "کہف", "اصحاب الكهف", "اصحاب کہف"),
        setOf("yusuf", "yousuf", "joseph", "يوسف"),
        setOf("sulaiman", "suleman", "solomon", "سليمان", "سلیمان"),
        setOf("dawood", "david", "داود", "داؤد", "داوود"),
        setOf("nuh", "nooh", "noah", "ark", "flood", "نوح", "طوفان", "كشتي", "کشتی", "سفينه", "جودي"),
        setOf("isa", "eesa", "jesus", "عيسي", "عیسی", "مسيح"),
        setOf("maryam", "mary", "مريم", "مریم"),
        setOf("yunus", "jonah", "whale", "يونس", "حوت", "مچھلی", "ذوالنون"),
        setOf("ayyub", "job", "ايوب", "ایوب"),
        setOf("lut", "lot", "لوط"),
        setOf("ismail", "ishmael", "اسماعيل", "اسماعیل", "ذبح", "قرباني", "قربانی"),
        setOf("yaqub", "jacob", "يعقوب"),
        setOf("harun", "haroon", "aaron", "هارون", "ہارون"),
        setOf("yajooj", "majooj", "gog", "magog", "ياجوج", "ماجوج"),
        setOf("abraha", "ababil", "elephant", "feel", "فيل", "فیل", "ابابيل", "ابابیل", "ابرهه", "ابرہہ"),
        setOf("ghadir", "ghadeer", "wilayah", "tabligh", "غدير", "غدیر", "ولايت", "ولایت", "تبليغ", "تبلیغ"),
        setOf("mubahala", "mubahila", "مباهله", "مباہلہ"),
        setOf("badr", "badar", "بدر"),
        setOf("uhud", "ohad", "احد", "أحد"),
        setOf("khandaq", "ahzab", "trench", "خندق", "احزاب"),
        setOf("hunayn", "hunain", "حنين", "حنین"),
        setOf("tabuk", "تبوك", "تبوک"),
        setOf("hudaybiyyah", "hudaibiya", "ridwan", "fath", "حديبيه", "حدیبیہ", "رضوان", "فتح"),
        setOf("miraj", "meraj", "isra", "معراج", "اسراء", "اسرا", "سدره"),
        setOf("hijrat", "hijrah", "migration", "mabit", "هجرت", "ہجرت", "مبيت", "مبیت", "غار"),
        setOf("ifk", "slander", "افك", "افک"),
        setOf("khidr", "khizr", "خضر", "مجمع البحرين"),
        setOf("samiri", "calf", "سامري", "سامری", "عجل", "بچھڑا"),
        setOf("talut", "jalut", "saul", "goliath", "طالوت", "جالوت"),
        setOf("adam", "iblis", "satan", "آدم", "ادم", "ابليس", "ابلیس", "شيطان", "شیطان"),
        setOf("habil", "qabil", "abel", "cain", "هابيل", "قابيل", "ہابیل", "قابیل"),
        setOf("hud", "aad", "هود", "ہود", "عاد", "ارم"),
        setOf("salih", "thamud", "naqah", "صالح", "ثمود", "ناقه", "اونٹنی"),
        setOf("shuaib", "madyan", "شعيب", "شعیب", "مدين", "مدین", "ايكه"),
        setOf("zakariya", "yahya", "zechariah", "john", "زكريا", "زکریا", "يحيي", "یحیی"),
        setOf("luqman", "لقمان"),
        setOf("ukhdood", "ukhdud", "اخدود", "أخدود"),
        setOf("sabt", "sabbath", "سبت", "اصحاب السبت"),
        setOf("uzair", "ezra", "عزير", "عزیر"),
        setOf("qamar", "moon", "شق القمر", "قمر", "چاند"),
        setOf("kursi", "آيت الكرسي", "ایت الکرسی", "كرسي", "کرسی"),
        setOf("tatheer", "purification", "تطهير", "تطہیر"),
        setOf("mawaddat", "kinship", "مودت", "مودة", "قربي", "قربی")
    )

    private val GENERIC_QUERY_MODIFIER_WORDS: Set<String> = setOf(
        "waqia", "waqiya", "waqiah", "waqea", "waqiat", "واقعه", "واقعہ", "واقعات",
        "qissa", "qissah", "قصه", "قصہ", "قصص",
        "zikr", "ziker", "zikar", "ذكر", "ذکر", "تذكره", "تذکرہ",
        "story", "stories", "incident", "event", "mention", "mentioned", "history", "account",
        "hazrat", "hazrath", "حضرت", "janab", "جناب",
        "ghazwa", "ghazwah", "jang", "battle", "غزوه", "غزوہ", "جنگ",
        "qaum", "qawm", "people", "nation", "قوم",
        // Natural language question framing & conversational verbs
        "rakh", "rakha", "rakhe", "rakhen", "rakhna", "rakhne", "رکھ", "رکھنا", "رکھنے",
        "sakty", "sakte", "sakta", "sakti", "saktein", "سکتے", "سکتا", "سکتی", "سکتیں",
        "kar", "kr", "karna", "karne", "karein", "karen", "کر", "کرنا", "کرنے", "کریں",
        "hukm", "hukam", "ahkam", "حکم", "احکام",
        "jaiz", "jayez", "جائز", "طور", "طرح", "کیسے", "کیوں", "کب",
        "what", "how", "why", "where", "ruling", "rulings", "allowed", "permissible", "perform"
    )

    /**
     * Strips generic query framing words (like "waqia", "zikr", "qissa", "story", "hazrat", "ghazwa")
     * when the query also contains specific subject words (e.g. "waqia karbala" -> ["karbala"],
     * "waqia badr" -> ["badr"], "musa ka zikr" -> ["musa"]), preventing "waqia <X>" from
     * falsely matching all 96 verses of Surah Al-Waqi'ah.
     */
    fun filterGenericQueryModifiers(tokens: List<String>): List<String> {
        if (tokens.size <= 1) return tokens
        val hasSurahKeyword = tokens.any { it == "surah" || it == "sura" || it == "سوره" || it == "سورہ" }
        if (hasSurahKeyword) return tokens
        val filtered = tokens.filterNot { GENERIC_QUERY_MODIFIER_WORDS.contains(it) }
        return filtered.ifEmpty { tokens }
    }

    private val TOKEN_TO_EQUIVALENTS: Map<String, Set<String>> = buildMap {
        for (group in MULTILINGUAL_EQUIVALENCE_GROUPS) {
            val normalizedGroup = group.map { normalizeForSearch(it) }.filter { it.isNotEmpty() }.toSet()
            for (token in normalizedGroup) {
                val existing = get(token) ?: emptySet()
                put(token, existing + normalizedGroup)
                // Also register canonical alias forms
                val canon = ROMAN_CANONICAL_SYNONYMS[token]
                if (canon != null && canon != token) {
                    val existingCanon = get(canon) ?: emptySet()
                    put(canon, existingCanon + normalizedGroup)
                }
            }
        }
    }

    /**
     * Maps Roman phonetic skeletons (e.g., "sbr" from "sbr"/"sabar"/"sabr", "shdt" from "shahadat")
     * to canonical Latin keywords so misspelled or vowel-dropped Roman-Urdu words resolve immediately.
     */
    private val KNOWN_LATIN_CANONICAL_WORDS: List<String> = buildList {
        val seen = HashSet<String>()
        for ((k, v) in ROMAN_CANONICAL_SYNONYMS) {
            if (k.all { it in 'a'..'z' } && seen.add(k)) add(k)
            if (v.all { it in 'a'..'z' } && seen.add(v)) add(v)
        }
        for (tok in TOKEN_TO_EQUIVALENTS.keys) {
            if (tok.all { it in 'a'..'z' } && seen.add(tok)) add(tok)
        }
    }

    private val SKELETON_TO_KNOWN_WORDS: Map<String, List<String>> = buildMap {
        val grouped = HashMap<String, MutableList<String>>()
        for (w in KNOWN_LATIN_CANONICAL_WORDS) {
            val skel = romanPhoneticSkeleton(w)
            if (skel.length >= 2) {
                grouped.getOrPut(skel) { ArrayList(2) }.add(w)
            }
        }
        putAll(grouped)
    }

    fun isStopWord(token: String): Boolean = STOP_WORDS.contains(token)

    fun normalizeDigits(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (i in 0 until input.length) {
            val ch = input[i]
            when (ch) {
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun isArabicDiacriticOrInvisible(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x064B..0x065F) ||
            code == 0x0670 ||
            (code in 0x06D6..0x06ED) ||
            (code in 0x0610..0x061A) ||
            code == 0x0640 ||
            code == 0x0654 ||
            code == 0x0655 ||
            code == 0x200C ||
            code == 0x200D ||
            code == 0x200E ||
            code == 0x200F
    }

    /**
     * Single-pass Arabic & Urdu character normalizer without regex allocations.
     * Strips harakat/tashkeel/invisible joiners and unifies variant letters so
     * "الحُزْن", "الحزن", "شہادت", "شهادت", "صلاة", "صلوۃ", "کربلا", "كربلاء", "دعائے" unify cleanly.
     */
    fun normalizeArabicAndUrdu(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        var lastWasSpace = true
        for (i in 0 until input.length) {
            val raw = input[i]
            if (isArabicDiacriticOrInvisible(raw) || raw == 'ء') continue
            if (raw.isWhitespace()) {
                if (!lastWasSpace) {
                    sb.append(' ')
                    lastWasSpace = true
                }
                continue
            }
            val mapped = when (raw) {
                in '٠'..'٩' -> ('0'.code + (raw.code - '٠'.code)).toChar()
                in '۰'..'۹' -> ('0'.code + (raw.code - '۰'.code)).toChar()
                in 'A'..'Z' -> (raw.code + 32).toChar()
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ة', 'ھ', 'ہ', 'ۀ', 'ۃ', 'ۂ' -> 'ه'
                'ى', 'ی', 'ے', 'ئ', 'ۓ' -> 'ي'
                'ک' -> 'ك'
                'ؤ' -> 'و'
                'ٹ' -> 'ت'
                'ڈ' -> 'د'
                'ڑ' -> 'ر'
                'ں' -> 'ن'
                else -> raw.lowercaseChar()
            }
            sb.append(mapped)
            lastWasSpace = false
        }
        val len = sb.length
        if (len > 0 && sb[len - 1] == ' ') {
            sb.setLength(len - 1)
        }
        return sb.toString()
    }

    /**
     * Single-pass full search normalization (diacritics, Arabic/Urdu letter unification,
     * punctuation stripping, and space collapsing) without Regex allocations.
     */
    fun normalizeForSearch(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        var lastWasSpace = true
        for (i in 0 until input.length) {
            val raw = input[i]
            if (isArabicDiacriticOrInvisible(raw) || raw == 'ء' || raw == '\'' || raw == '’' || raw == '‘') continue
            val mapped = when (raw) {
                in '٠'..'٩' -> ('0'.code + (raw.code - '٠'.code)).toChar()
                in '۰'..'۹' -> ('0'.code + (raw.code - '۰'.code)).toChar()
                in 'A'..'Z' -> (raw.code + 32).toChar()
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ة', 'ھ', 'ہ', 'ۀ', 'ۃ', 'ۂ' -> 'ه'
                'ى', 'ی', 'ے', 'ئ', 'ۓ' -> 'ي'
                'ک' -> 'ك'
                'ؤ' -> 'و'
                'ٹ' -> 'ت'
                'ڈ' -> 'د'
                'ڑ' -> 'ر'
                'ں' -> 'ن'
                else -> raw.lowercaseChar()
            }
            val isWordOrAllowed = Character.isLetterOrDigit(mapped) || mapped == ':' || mapped == '/' || mapped == '-'
            if (isWordOrAllowed) {
                sb.append(mapped)
                lastWasSpace = false
            } else if (!lastWasSpace) {
                sb.append(' ')
                lastWasSpace = true
            }
        }
        val len = sb.length
        if (len > 0 && sb[len - 1] == ' ') {
            sb.setLength(len - 1)
        }
        return sb.toString()
    }

    /**
     * Extracts light Arabic/Urdu/English inflectional stems so words like:
     * - "الحزن" / "يحزنون" / "تحزن" -> "حزن"
     * - "بالصبر" / "الصابرين" / "اصبروا" -> "صبر"
     * - "الرزق" / "يرزقكم" -> "رزق"
     * - "الشهداء" / "بشهادة" -> "شهدا", "شهادة"
     * - "پريشانيون" -> "پريشاني"
     * - "patients" / "patience" / "grieving" / "martyrdom" -> stems
     * are indexed and searchable without losing precision.
     */
    fun extractStems(token: String): List<String> {
        if (token.length < 3) return emptyList()
        val stems = ArrayList<String>(4)
        val isArabicUrdu = token[0] in '\u0600'..'\u06FF'
        if (isArabicUrdu) {
            var base = token
            // Strip common Arabic/Urdu clitics and prefixes: وال، بال، كال، لل، ال، و، ف، ب، ل، ي، ت، ا
            val twoPrefixes = listOf("وال", "بال", "فال", "كال", "لل")
            for (p in twoPrefixes) {
                if (base.startsWith(p) && base.length - p.length >= 3) {
                    base = base.substring(p.length)
                    stems.add(base)
                    break
                }
            }
            if (base.startsWith("ال") && base.length >= 5) {
                base = base.substring(2)
                stems.add(base)
            } else if (base.length >= 4 && (base[0] == 'و' || base[0] == 'ب' || base[0] == 'ل' || base[0] == 'ف' || base[0] == 'ي' || base[0] == 'ت' || base[0] == 'ا')) {
                val stripped = base.substring(1)
                if (stripped.length >= 3) stems.add(stripped)
            }

            // Strip common Arabic/Urdu suffixes on both original and prefix-stripped stem
            val candidates = if (stems.isEmpty()) listOf(token) else listOf(token, base)
            val suffixes = listOf("يون", "ين", "ون", "ات", "ان", "كم", "هم", "هن", "نا", "ها", "يه", "ي", "ه")
            for (cand in candidates) {
                for (suf in suffixes) {
                    if (cand.endsWith(suf) && cand.length - suf.length >= 3) {
                        val s = cand.substring(0, cand.length - suf.length)
                        if (s != token && !stems.contains(s)) stems.add(s)
                    }
                }
            }
        } else if (token[0] in 'a'..'z' && token.length >= 5) {
            val enSuffixes = listOf("ness", "ment", "tion", "ing", "ed", "es", "ly", "s")
            for (suf in enSuffixes) {
                if (token.endsWith(suf) && token.length - suf.length >= 4) {
                    val s = token.substring(0, token.length - suf.length)
                    if (!stems.contains(s)) stems.add(s)
                }
            }
        }
        return stems
    }

    fun canonicalizeToken(rawToken: String): String {
        val norm = normalizeForSearch(rawToken).trim()
        if (norm.isEmpty()) return ""
        return ROMAN_CANONICAL_SYNONYMS[norm] ?: norm
    }

    /**
     * Resolves a misspelled Roman-Urdu or English query token (like "sbr", "sabar", "shadat",
     * "gam", "preshani") to known canonical words using phonetic skeletons + bounded edit distance.
     */
    fun resolveCanonicalCorrections(token: String): List<String> {
        if (token.length < 3 || !token.all { it in 'a'..'z' }) return emptyList()
        val matches = ArrayList<String>(4)
        val seen = HashSet<String>(4)

        ROMAN_CANONICAL_SYNONYMS[token]?.let {
            if (seen.add(it)) matches.add(it)
        }
        if (TOKEN_TO_EQUIVALENTS.containsKey(token) && seen.add(token)) {
            matches.add(token)
        }

        val skel = romanPhoneticSkeleton(token)
        if (skel.length >= 2) {
            SKELETON_TO_KNOWN_WORDS[skel]?.forEach { w ->
                val canon = ROMAN_CANONICAL_SYNONYMS[w] ?: w
                if (seen.add(canon)) matches.add(canon)
            }
        }

        if (matches.isEmpty()) {
            // Bounded Damerau-Levenshtein against the small (~250 words) known canonical dictionary
            for (known in KNOWN_LATIN_CANONICAL_WORDS) {
                if (abs(known.length - token.length) > 2) continue
                if (known[0] != token[0] && known.length < 5) continue
                val dist = damerauLevenshtein(token, known)
                val maxAllowed = if (maxOf(token.length, known.length) <= 5) 1 else 2
                if (dist <= maxAllowed) {
                    val canon = ROMAN_CANONICAL_SYNONYMS[known] ?: known
                    if (seen.add(canon)) matches.add(canon)
                }
            }
        }

        return matches
    }

    fun tokenize(input: String): List<String> {
        val norm = normalizeForSearch(input)
        if (norm.isEmpty()) return emptyList()
        val result = ArrayList<String>(8)
        val seen = HashSet<String>(8)
        var start = -1
        for (i in 0..norm.length) {
            val isSep = (i == norm.length) || norm[i] == ' ' || norm[i] == ':' || norm[i] == '/' || norm[i] == '-'
            if (!isSep) {
                if (start == -1) start = i
            } else if (start != -1) {
                val rawTok = norm.substring(start, i)
                val canonical = ROMAN_CANONICAL_SYNONYMS[rawTok] ?: rawTok
                if (canonical.isNotEmpty() && seen.add(canonical)) {
                    result.add(canonical)
                }
                start = -1
            }
        }
        return result
    }

    /**
     * Tokenizes preserving raw normalized tokens alongside canonical forms so exact matches
     * always rank above canonical/synonym expansions.
     */
    fun tokenizeRawNormalized(input: String): List<String> {
        val norm = normalizeForSearch(input)
        if (norm.isEmpty()) return emptyList()
        val result = ArrayList<String>(8)
        val seen = HashSet<String>(8)
        var start = -1
        for (i in 0..norm.length) {
            val isSep = (i == norm.length) || norm[i] == ' ' || norm[i] == ':' || norm[i] == '/' || norm[i] == '-'
            if (!isSep) {
                if (start == -1) start = i
            } else if (start != -1) {
                val rawTok = norm.substring(start, i)
                if (rawTok.isNotEmpty() && seen.add(rawTok)) {
                    result.add(rawTok)
                }
                start = -1
            }
        }
        return result
    }

    /**
     * Expands query tokens across Arabic, Urdu, Roman-Urdu, and English scripts so that
     * e.g. "shahadat" -> "شهادت", "شهيد", "شهدا", "martyrdom", "martyr", "witness", etc.
     */
    fun expandMultilingualTokens(queryTokens: List<String>): Set<String> {
        if (queryTokens.isEmpty()) return emptySet()
        val expanded = LinkedHashSet<String>(queryTokens.size * 4)
        for (rawTok in queryTokens) {
            val tok = ROMAN_CANONICAL_SYNONYMS[rawTok] ?: rawTok
            expanded.add(rawTok)
            expanded.add(tok)

            val seeds = ArrayList<String>(3)
            seeds.add(tok)
            if (tok == rawTok) {
                for (corr in resolveCanonicalCorrections(rawTok)) {
                    seeds.add(corr)
                    expanded.add(corr)
                }
            }

            for (seed in seeds) {
                val eqs = TOKEN_TO_EQUIVALENTS[seed]
                if (eqs != null) {
                    for (eq in eqs) {
                        if (!eq.contains(' ')) {
                            expanded.add(ROMAN_CANONICAL_SYNONYMS[eq] ?: eq)
                            expanded.add(eq)
                        } else {
                            for (part in eq.split(' ')) {
                                if (part.isNotEmpty()) {
                                    expanded.add(ROMAN_CANONICAL_SYNONYMS[part] ?: part)
                                    expanded.add(part)
                                }
                            }
                        }
                    }
                }
            }
        }
        return expanded
    }

    /**
     * Single-pass phonetic skeleton generator without intermediate string allocations.
     * Collapses Latin transliteration digraphs and strips internal vowels so "sbr", "sabar",
     * "sabr", "saber" all produce "sbr", and "magfirat"/"maghfirat" produce "mgfrt".
     */
    fun romanPhoneticSkeleton(token: String): String {
        val len = token.length
        if (len == 0) return ""
        val buf = StringBuilder(len)
        var i = 0
        var prevOut = '\u0000'
        var firstEmitted = false

        fun emit(ch: Char) {
            if (ch == prevOut) return
            if (!firstEmitted) {
                buf.append(ch)
                firstEmitted = true
                prevOut = ch
            } else if (ch != 'a' && ch != 'e' && ch != 'i' && ch != 'o' && ch != 'u' && ch != 'y') {
                buf.append(ch)
                prevOut = ch
            }
        }

        while (i < len) {
            val c = token[i].lowercaseChar()
            if (c !in 'a'..'z') {
                i++
                continue
            }
            val next = if (i + 1 < len) token[i + 1].lowercaseChar() else '\u0000'
            when {
                c == 'g' && next == 'h' -> { emit('g'); i += 2 }
                c == 'k' && next == 'h' -> { emit('k'); i += 2 }
                c == 's' && next == 'h' -> { emit('s'); i += 2 }
                c == 'd' && next == 'h' -> { emit('z'); i += 2 }
                c == 't' && next == 'h' -> { emit('s'); i += 2 }
                c == 'p' && next == 'h' -> { emit('f'); i += 2 }
                c == 'a' && next == 'a' -> { emit('a'); i += 2 }
                c == 'e' && next == 'e' -> { emit('i'); i += 2 }
                c == 'i' && next == 'i' -> { emit('i'); i += 2 }
                c == 'o' && next == 'o' -> { emit('u'); i += 2 }
                c == 'u' && next == 'u' -> { emit('u'); i += 2 }
                c == 'o' && next == 'u' -> { emit('u'); i += 2 }
                c == 'e' && next == 'i' -> { emit('i'); i += 2 }
                c == 'a' && next == 'y' -> { emit('i'); i += 2 }
                c == 'e' && next == 'y' -> { emit('i'); i += 2 }
                c == 'q' || c == 'c' -> { emit('k'); i++ }
                c == 'w' -> { emit('v'); i++ }
                c == 'z' -> { emit('z'); i++ }
                else -> { emit(c); i++ }
            }
        }
        return buf.toString()
    }

    /**
     * Low-allocation 3-row rolling Damerau-Levenshtein distance.
     */
    fun damerauLevenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m
        if (a == b) return 0

        var prev2 = IntArray(n + 1)
        var prev1 = IntArray(n + 1) { it }
        var curr = IntArray(n + 1)

        for (i in 1..m) {
            curr[0] = i
            val aChar = a[i - 1]
            val aPrev = if (i > 1) a[i - 2] else '\u0000'
            for (j in 1..n) {
                val bChar = b[j - 1]
                val cost = if (aChar == bChar) 0 else 1
                var best = min(
                    min(prev1[j] + 1, curr[j - 1] + 1),
                    prev1[j - 1] + cost
                )
                if (i > 1 && j > 1 && aChar == b[j - 2] && aPrev == bChar) {
                    val trans = prev2[j - 2] + 1
                    if (trans < best) best = trans
                }
                curr[j] = best
            }
            val tmp = prev2
            prev2 = prev1
            prev1 = curr
            curr = tmp
        }
        return prev1[n]
    }

    /**
     * Returns fuzzy similarity in `0f..1f`, or `0f` if tokens are too dissimilar.
     */
    fun fuzzyTokenSimilarity(queryToken: String, candidateToken: String): Float {
        if (queryToken == candidateToken) return 1.0f
        if (queryToken.length < 3 || candidateToken.length < 3) return 0f
        if (candidateToken.startsWith(queryToken)) {
            return (0.85f + 0.1f * (queryToken.length.toFloat() / candidateToken.length)).coerceAtMost(0.96f)
        }
        val qAscii = queryToken[0] in 'a'..'z' && queryToken.all { it in 'a'..'z' }
        val cAscii = candidateToken[0] in 'a'..'z' && candidateToken.all { it in 'a'..'z' }
        if (qAscii && cAscii) {
            val qSkel = romanPhoneticSkeleton(queryToken)
            val cSkel = romanPhoneticSkeleton(candidateToken)
            if (qSkel.length >= 3 && qSkel == cSkel) return 0.90f
        }
        val maxLen = maxOf(queryToken.length, candidateToken.length)
        if (abs(queryToken.length - candidateToken.length) > 2) return 0f
        val dist = damerauLevenshtein(queryToken, candidateToken)
        val allowedDist = if (maxLen <= 5) 1 else 2
        if (dist > allowedDist) return 0f
        val ratio = 1f - dist.toFloat() / maxLen.toFloat()
        return if (ratio >= 0.66f) ratio else 0f
    }
}
