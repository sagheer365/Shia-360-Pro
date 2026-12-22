package com.example.search

import com.example.data.model.Surah

/**
 * Additive offline Roman-Urdu search enhancer that enables:
 * 1. Natural Roman-Urdu Quran references (e.g., "surah baqarah ki ayat 255", "sura yaseen ki pehli ayat", "para 30").
 * 2. Cross-script phonetic consonant skeleton bridging between Roman Urdu and Urdu/Arabic script
 *    (e.g., "mushkil" <-> "مشکل", "asani" <-> "آسانی", "nemat" <-> "نعمت", "zameen" <-> "زمین").
 * 3. Comprehensive everyday Roman-Urdu <-> Urdu/English Quran translation vocabulary & suffix stripping.
 * 4. Famous Quranic partial-translation phrase / saying ("baat") intent lookup.
 */
object RomanUrduSearchBridge {

    data class PhraseIntentMatch(
        val id: String,
        val labelEn: String,
        val labelUr: String,
        val verses: List<Pair<Int, Int>>,
        val urduKeywords: List<String> = emptyList()
    )

    private data class PhraseIntentRule(
        val id: String,
        val labelEn: String,
        val labelUr: String,
        val triggers: List<String>,
        val requiredTokenGroups: List<List<String>> = emptyList(),
        val verses: List<Pair<Int, Int>>,
        val urduKeywords: List<String> = emptyList()
    )

    // Standard 30-Juz (Para / Sipara) starting (Surah, Ayah) coordinates
    private val JUZ_START_MAP: Map<Int, Pair<Int, Int>> = mapOf(
        1 to (1 to 1), 2 to (2 to 142), 3 to (2 to 253), 4 to (3 to 93), 5 to (4 to 24),
        6 to (4 to 148), 7 to (5 to 82), 8 to (6 to 111), 9 to (7 to 88), 10 to (8 to 41),
        11 to (9 to 93), 12 to (11 to 6), 13 to (12 to 53), 14 to (15 to 1), 15 to (17 to 1),
        16 to (18 to 75), 17 to (21 to 1), 18 to (23 to 1), 19 to (25 to 21), 20 to (27 to 56),
        21 to (29 to 46), 22 to (33 to 31), 23 to (36 to 28), 24 to (39 to 32), 25 to (41 to 47),
        26 to (46 to 1), 27 to (51 to 31), 28 to (58 to 1), 29 to (67 to 1), 30 to (78 to 1)
    )

    private val ORDINAL_WORDS: Map<String, Int> = mapOf(
        "pehli" to 1, "pehla" to 1, "first" to 1, "1st" to 1, "awal" to 1, "awwal" to 1,
        "doosri" to 2, "dusri" to 2, "dosri" to 2, "doosra" to 2, "dusra" to 2, "second" to 2, "2nd" to 2,
        "teesri" to 3, "tisri" to 3, "teesra" to 3, "tisra" to 3, "third" to 3, "3rd" to 3,
        "chauthi" to 4, "chothi" to 4, "chautha" to 4, "fourth" to 4, "4th" to 4,
        "panchvi" to 5, "panchwi" to 5, "panchva" to 5, "fifth" to 5, "5th" to 5,
        "chathi" to 6, "chatti" to 6, "sixth" to 6, "6th" to 6,
        "saatvi" to 7, "satwi" to 7, "seventh" to 7, "7th" to 7,
        "aathvi" to 8, "athwi" to 8, "eighth" to 8, "8th" to 8,
        "nauvi" to 9, "nowi" to 9, "ninth" to 9, "9th" to 9,
        "dasvi" to 10, "daswi" to 10, "tenth" to 10, "10th" to 10,
        "aakhri" to -1, "akhri" to -1, "aakhr" to -1, "last" to -1
    )

    // Grammar / conversational filler words used only when extracting meaningful Roman-Urdu phrase keywords
    private val ROMAN_URDU_FILLERS: Set<String> = setOf(
        "woh", "wo", "jo", "jis", "jiski", "jiske", "jiska", "jin", "jinhon", "jinho",
        "hum", "ham", "tum", "aap", "ap", "apna", "apni", "apne", "mera", "meri", "mere",
        "tera", "teri", "tere", "uska", "uski", "uske", "unka", "unki", "unke",
        "ye", "yeh", "yahan", "wahan", "kahan", "idhar", "udhar", "jab", "tab", "kab",
        "kaise", "kaisa", "kaisi", "kyun", "kun", "kion", "kis", "kisko", "kisi", "koi",
        "kuch", "bhi", "hi", "to", "toh", "na", "nahi", "nahin", "nhi", "mat", "wala",
        "wale", "wali", "walon", "kar", "kr", "karo", "karen", "karein", "kare", "karna",
        "karne", "karta", "karti", "karte", "kiya", "kia", "diya", "dia", "liya", "lia",
        "hoga", "hogi", "honge", "hota", "hoti", "hote", "hua", "hui", "hue", "gay",
        "gaya", "gayi", "gaye", "rahi", "raha", "rahe", "rakho", "rakh", "jao", "ao",
        "farmaya", "kaha", "bataya", "likha", "aya", "aaya", "aayi", "ayi", "sath",
        "liye", "liay", "taraf", "paas", "baare", "bare", "baat", "bat", "zara",
        "number", "num", "no", "ki", "ka", "ke", "ko", "se", "mein", "me", "main",
        "par", "pe", "tak", "aur", "ya", "hai", "hain", "hn", "ho", "hon", "hun", "hoon",
        "tha", "thi", "the", "ne", "tu", "agar", "agr", "kyunki", "chunki", "lekin", "magar",
        "phir", "phr", "ab", "jab", "kya", "konsi", "kaunsi", "kaun", "kon"
    )

    private val JUZ_REF_REGEX = Regex(
        "^(?:para|parah|sipara|siparah|juz|juzz|پارہ|سپارہ|جزء)\\s*(?:number|no|num|#)?\\s*(\\d{1,2})(?:\\s*(?:ki|ka|me|mein)\\s*(?:shuru|start|pehli)?)?$",
        RegexOption.IGNORE_CASE
    )
    private val NUMERIC_KI_REF_REGEX = Regex(
        "^(?:surah|sura|سورة|سورہ|سوره)?\\s*(\\d{1,3})\\s*(?:ki|ka|ke|me|mein|se)?\\s*(?:ayat|aayat|ayt|ayah|verse|number|no|num|#)?\\s*(?:number|no|num|#)?\\s*(\\d{1,3})(?:\\s*(?:number|no|num|ayat|aayat|ayt|ayah))?$",
        RegexOption.IGNORE_CASE
    )
    private val NAMED_ROMAN_REF_REGEX = Regex(
        "^(?:surah|sura|سورة|سورہ|سوره)?\\s*([a-zA-Z][a-zA-Z\\-'\\s]{1,28}?)\\s+(?:ki|ka|ke|me|mein|se)?\\s*(?:ayat|aayat|ayt|ayah|verse|number|no|num)?\\s*(?:ki|ka|number|no|num|#)?\\s*(\\d{1,3}|pehli|pehla|first|1st|awal|awwal|doosri|dusri|dosri|doosra|dusra|second|2nd|teesri|tisri|teesra|tisra|third|3rd|chauthi|chothi|chautha|fourth|4th|panchvi|panchwi|panchva|fifth|5th|chathi|chatti|sixth|6th|saatvi|satwi|seventh|7th|aathvi|athwi|eighth|8th|nauvi|nowi|ninth|9th|dasvi|daswi|tenth|10th|aakhri|akhri|last)(?:\\s*(?:number|no|num|ayat|aayat|ayt|ayah|verse|wali|wala))?$",
        RegexOption.IGNORE_CASE
    )
    private val AYAT_FIRST_REF_REGEX = Regex(
        "^(?:ayat|aayat|ayt|ayah|verse)\\s*(?:number|no|num|#)?\\s*(\\d{1,3})\\s+(?:surah|sura|of|ki|ka|me|mein)?\\s*(?:surah|sura)?\\s*([a-zA-Z][a-zA-Z\\-'\\s]{1,26})$",
        RegexOption.IGNORE_CASE
    )

    // Common Roman-Urdu Quranic & everyday translation words mapped to Urdu & English equivalents
    private val ROMAN_TO_SCRIPT_MAP: Map<String, List<String>> = mapOf(
        // Particles / Emphasis / Translation connectors
        "beshak" to listOf("بیشک", "بےشک", "verily", "indeed"),
        "bila" to listOf("بلا", "without"),
        "shuba" to listOf("شبہ", "doubt"),
        "bilashuba" to listOf("بلاشبہ", "doubt"),
        "zaroor" to listOf("ضرور", "surely", "certainly"),
        "hamesha" to listOf("ہمیشہ", "forever", "always"),
        "abdi" to listOf("ابدی", "eternal"),
        "kabhi" to listOf("کبھی", "ever", "never"),
        "sab" to listOf("سب", "تمام", "all"),
        "tamam" to listOf("تمام", "all"),
        "kul" to listOf("کل", "all"),
        "saara" to listOf("سارا", "whole"),
        "zyada" to listOf("زیادہ", "more"),
        "ziada" to listOf("زیادہ", "more"),
        "kam" to listOf("کم", "less"),
        "thora" to listOf("تھوڑا", "little"),
        "bohat" to listOf("بہت", "much", "many"),
        "bahut" to listOf("بہت", "much", "many"),
        "sirf" to listOf("صرف", "only"),
        "fakat" to listOf("فقط", "only"),
        "siva" to listOf("سوا", "except"),
        "siwa" to listOf("سوا", "except"),
        "baghair" to listOf("بغیر", "without"),
        "bager" to listOf("بغیر", "without"),
        "beghair" to listOf("بغیر", "without"),
        "barabar" to listOf("برابر", "equal"),
        "jaisa" to listOf("جیسا", "like"),
        "tarah" to listOf("طرح", "like"),
        "zarra" to listOf("ذرہ", "atom", "speck"),
        "har" to listOf("ہر", "every", "each"),
        // Ease / Difficulty / Help / Relief
        "asani" to listOf("آسانی", "ease"),
        "aasani" to listOf("آسانی", "ease"),
        "aasaani" to listOf("آسانی", "ease"),
        "aasan" to listOf("آسان", "easy", "ease"),
        "asan" to listOf("آسان", "easy", "ease"),
        "tang" to listOf("تنگ", "straitened", "narrow"),
        "tangi" to listOf("تنگی", "hardship"),
        "mushkil" to listOf("مشکل", "hardship", "difficulty"),
        "musibat" to listOf("مصیبت", "calamity", "affliction"),
        "museebat" to listOf("مصیبت", "calamity", "affliction"),
        "afat" to listOf("آفت", "calamity"),
        "bala" to listOf("بلا", "trial", "affliction"),
        "azmaish" to listOf("آزمائش", "trial", "test"),
        "imtihan" to listOf("امتحان", "test", "trial"),
        "bojh" to listOf("بوجھ", "burden"),
        "taqat" to listOf("طاقت", "strength", "power", "capacity"),
        "qudrat" to listOf("قدرت", "power"),
        "kamzor" to listOf("کمزور", "weak"),
        "sukoon" to listOf("سکون", "tranquility", "peace", "rest"),
        "sukun" to listOf("سکون", "tranquility", "peace"),
        "itminan" to listOf("اطمینان", "tranquility", "reassurance", "peace"),
        "itmenan" to listOf("اطمینان", "tranquility", "peace"),
        "chain" to listOf("چین", "سکون", "peace"),
        "qrar" to listOf("قرار", "peace"),
        "qarar" to listOf("قرار", "peace"),
        "bharosa" to listOf("بھروسہ", "توکل", "trust"),
        "kafi" to listOf("کافی", "sufficient"),
        "tadbeer" to listOf("تدبیر", "plan", "planner"),
        "tasalli" to listOf("تسلی", "comfort"),
        // Blessings / Moral / Good & Evil
        "nemat" to listOf("نعمت", "favor", "blessing", "bounty"),
        "naimat" to listOf("نعمت", "favor", "blessing"),
        "neymat" to listOf("نعمت", "favor", "blessing"),
        "nematen" to listOf("نعمتیں", "نعمت", "favors", "blessings"),
        "nematon" to listOf("نعمتوں", "نعمت", "favors", "blessings"),
        "fazal" to listOf("فضل", "grace", "bounty"),
        "fazl" to listOf("فضل", "grace", "bounty"),
        "ehsan" to listOf("احسان", "kindness", "goodness"),
        "ihsan" to listOf("احسان", "kindness", "goodness"),
        "neki" to listOf("نیکی", "good", "righteousness"),
        "naiki" to listOf("نیکی", "good", "righteousness"),
        "nek" to listOf("نیک", "righteous", "good"),
        "naik" to listOf("نیک", "righteous", "good"),
        "bhalai" to listOf("بھلائی", "good"),
        "khair" to listOf("خیر", "good"),
        "accha" to listOf("اچھا", "نیک", "good"),
        "achha" to listOf("اچھا", "نیک", "good"),
        "acha" to listOf("اچھا", "نیک", "good"),
        "behtar" to listOf("بہتر", "better"),
        "behtareen" to listOf("بہترین", "best"),
        "bura" to listOf("برا", "bad", "evil"),
        "burai" to listOf("برائی", "evil"),
        "bure" to listOf("برے", "evil", "bad"),
        "shar" to listOf("شر", "evil"),
        "gunah" to listOf("گناہ", "sin"),
        "gunahgar" to listOf("گناہگار", "sinner"),
        "khata" to listOf("خطا", "mistake", "sin"),
        "jurm" to listOf("جرم", "crime", "sin"),
        "behayai" to listOf("بےحیائی", "فحش", "immorality", "indecency"),
        "fuhash" to listOf("فحش", "immorality"),
        "fahashi" to listOf("فحاشی", "immorality"),
        "haq" to listOf("حق", "truth", "right"),
        "sach" to listOf("سچ", "صادق", "truth", "truthful"),
        "sacha" to listOf("سچا", "صادق", "truthful"),
        "sachai" to listOf("سچائی", "truth"),
        "jhooth" to listOf("جھوٹ", "جھوٹا", "lie", "false"),
        "jhoot" to listOf("جھوٹ", "جھوٹا", "lie", "false"),
        "jhut" to listOf("جھوٹ", "lie"),
        "jhootha" to listOf("جھوٹا", "liar"),
        "batil" to listOf("باطل", "falsehood"),
        "baatil" to listOf("باطل", "falsehood"),
        "dhoka" to listOf("دھوکہ", "دھوکا", "deception", "deceive"),
        "faraib" to listOf("فریب", "deception"),
        "zulm" to listOf("ظلم", "injustice", "oppression", "wrong"),
        "zalim" to listOf("ظالم", "oppressor", "wrongdoer"),
        "mazloom" to listOf("مظلوم", "oppressed"),
        "adal" to listOf("عدل", "justice"),
        "insaf" to listOf("انصاف", "justice", "equity"),
        "fasad" to listOf("فساد", "corruption", "mischief"),
        "fitna" to listOf("فتنہ", "trial", "sedition", "strife"),
        "ghibat" to listOf("غیبت", "backbiting"),
        "gheebat" to listOf("غیبت", "backbiting"),
        "hasad" to listOf("حسد", "envy", "jealousy"),
        "takabbur" to listOf("تکبر", "arrogance", "pride"),
        "ghuroor" to listOf("غرور", "arrogance"),
        "gharoor" to listOf("غرور", "arrogance"),
        "kibr" to listOf("کبر", "arrogance"),
        "riya" to listOf("ریا", "show"),
        "laalach" to listOf("لالچ", "greed"),
        "lalach" to listOf("لالچ", "greed"),
        "bukhl" to listOf("بخل", "stinginess"),
        "kanjoos" to listOf("کنجوس", "miser"),
        "israf" to listOf("اسراف", "extravagance", "waste"),
        "fuzool" to listOf("فضول", "waste"),
        "amanat" to listOf("امانت", "trust"),
        "khayanat" to listOf("خیانت", "betrayal"),
        "wada" to listOf("وعدہ", "promise"),
        "waada" to listOf("وعدہ", "promise"),
        "ahad" to listOf("عہد", "covenant"),
        "qasam" to listOf("قسم", "oath"),
        "jhutla" to listOf("جھٹلا", "deny", "belie"),
        "jhutlao" to listOf("جھٹلاؤ", "جھٹلا", "deny"),
        "jhutlate" to listOf("جھٹلاتے", "جھٹلا", "deny"),
        "gawahi" to listOf("گواہی", "witness", "testimony"),
        "sharam" to listOf("شرم", "modesty"),
        "haya" to listOf("حیا", "modesty"),
        "parda" to listOf("پردہ", "hijab", "veil"),
        "hijab" to listOf("حجاب", "پردہ", "veil"),
        "izzat" to listOf("عزت", "honor", "honour"),
        "zillat" to listOf("ذلت", "humiliation", "disgrace"),
        "kamyabi" to listOf("کامیابی", "فلاح", "success"),
        "kamyab" to listOf("کامیاب", "مفلح", "successful"),
        "falah" to listOf("فلاح", "success"),
        "nuqsan" to listOf("نقصان", "خسارہ", "loss"),
        "khasara" to listOf("خسارہ", "loss"),
        "nasihat" to listOf("نصیحت", "advice", "admonition"),
        "ibrat" to listOf("عبرت", "lesson"),
        "shirk" to listOf("شرک", "associate", "polytheism"),
        "mushrik" to listOf("مشرک", "polytheist"),
        "kufr" to listOf("کفر", "disbelief"),
        "kafir" to listOf("کافر", "disbeliever"),
        "kafiron" to listOf("کافروں", "کافر", "disbelievers"),
        "munafiq" to listOf("منافق", "hypocrite"),
        "fasiq" to listOf("فاسق", "transgressor"),
        "gussa" to listOf("غصہ", "غضب", "anger"),
        "ghussa" to listOf("غصہ", "غضب", "anger"),
        "gazab" to listOf("غضب", "wrath", "anger"),
        "nafrat" to listOf("نفرت", "hate"),
        "mohabbat" to listOf("محبت", "love"),
        "muhabbat" to listOf("محبت", "love"),
        "dost" to listOf("دوست", "friend"),
        "dosti" to listOf("دوستی", "friendship"),
        "dushman" to listOf("دشمن", "enemy"),
        "dushmani" to listOf("دشمنی", "enmity"),
        "shak" to listOf("شک", "doubt"),
        "yaqeen" to listOf("یقین", "certainty", "conviction"),
        "yaqin" to listOf("یقین", "certainty"),
        "khauf" to listOf("خوف", "fear"),
        "dar" to listOf("ڈر", "خوف", "fear"),
        "daro" to listOf("ڈرو", "fear"),
        "umeed" to listOf("امید", "hope"),
        "ummeed" to listOf("امید", "hope"),
        "mayoos" to listOf("مایوس", "despair"),
        "mayus" to listOf("مایوس", "despair"),
        "mayusi" to listOf("مایوسی", "despair"),
        "naumeed" to listOf("ناامید", "مایوس", "despair"),
        // Attributes of Allah & Worship
        "rab" to listOf("رب", "lord"),
        "rabb" to listOf("رب", "lord"),
        "malik" to listOf("مالک", "owner", "master", "king"),
        "khaliq" to listOf("خالق", "creator"),
        "khalq" to listOf("خلق", "creation"),
        "paida" to listOf("پیدا", "created", "create"),
        "banaya" to listOf("بنایا", "پیدا", "made", "created"),
        "jannewala" to listOf("جاننے", "علیم", "knowing", "knower"),
        "janne" to listOf("جاننے", "know", "knowing"),
        "janta" to listOf("جانتا", "knows"),
        "sunnewala" to listOf("سننے", "سمیع", "hearing", "hearer"),
        "dekhnewala" to listOf("دیکھنے", "بصیر", "seeing", "seer"),
        "dekhta" to listOf("دیکھتا", "sees"),
        "sunta" to listOf("سنتا", "hears"),
        "bakhshne" to listOf("بخشنے", "غفور", "forgiving"),
        "bakhshnewala" to listOf("بخشنے", "غفور", "forgiving"),
        "bakhsh" to listOf("بخش", "معاف", "forgive"),
        "maaf" to listOf("معاف", "forgive", "pardon"),
        "qadir" to listOf("قادر", "capable", "powerful"),
        "hakim" to listOf("حکیم", "wise"),
        "hakeem" to listOf("حکیم", "wise"),
        "azeez" to listOf("عزیز", "mighty"),
        "aziz" to listOf("عزیز", "mighty"),
        "kareem" to listOf("کریم", "generous"),
        "karim" to listOf("کریم", "generous"),
        "aleem" to listOf("علیم", "knowing"),
        "samee" to listOf("سمیع", "hearing"),
        "baseer" to listOf("بصیر", "seeing"),
        "khabeer" to listOf("خبیر", "aware"),
        "lateef" to listOf("لطیف", "subtle"),
        "razzaq" to listOf("رزاق", "provider"),
        "ibadat" to listOf("عبادت", "worship"),
        "ibaadat" to listOf("عبادت", "worship"),
        "banda" to listOf("بندہ", "servant", "slave"),
        "bande" to listOf("بندے", "بندہ", "servants"),
        "bandon" to listOf("بندوں", "بندہ", "servants"),
        "bandagi" to listOf("بندگی", "worship", "servitude"),
        "sajda" to listOf("سجدہ", "prostration", "prostrate"),
        "sajdah" to listOf("سجدہ", "prostration"),
        "ruku" to listOf("رکوع", "bow", "bowing"),
        "qiyam" to listOf("قیام", "stand"),
        "tasbeeh" to listOf("تسبیح", "glorify", "praise"),
        "tasbih" to listOf("تسبیح", "glorify"),
        "takbeer" to listOf("تکبیر", "exalt"),
        "hamd" to listOf("حمد", "praise"),
        "tareef" to listOf("تعریف", "حمد", "praise"),
        "zikr" to listOf("ذکر", "remembrance", "remember"),
        "ziker" to listOf("ذکر", "remembrance"),
        "tilawat" to listOf("تلاوت", "recite", "recitation"),
        "adhan" to listOf("اذان", "call"),
        "azan" to listOf("اذان", "call"),
        "qibla" to listOf("قبلہ", "qibla"),
        "kaaba" to listOf("کعبہ", "kaaba"),
        "masjid" to listOf("مسجد", "mosque"),
        "hajj" to listOf("حج", "pilgrimage"),
        "umrah" to listOf("عمرہ", "umrah"),
        "tawaf" to listOf("طواف", "circumambulate"),
        "qurbani" to listOf("قربانی", "sacrifice"),
        "iftar" to listOf("افطار", "break"),
        "sehri" to listOf("سحری", "dawn"),
        "eid" to listOf("عید", "festival"),
        "pak" to listOf("پاک", "طاہر", "pure"),
        "pakeeza" to listOf("پاکیزہ", "پاک", "pure"),
        "halal" to listOf("حلال", "lawful", "permissible"),
        "haram" to listOf("حرام", "forbidden", "unlawful"),
        "wajib" to listOf("واجب", "obligatory"),
        "farz" to listOf("فرض", "obligatory", "prescribed"),
        "mustahab" to listOf("مستحب", "recommended"),
        "makrooh" to listOf("مکروہ", "disliked"),
        // Hereafter / Reward / Punishment / Unseen
        "duniya" to listOf("دنیا", "world"),
        "dunya" to listOf("دنیا", "world"),
        "zindagi" to listOf("زندگی", "life"),
        "hayat" to listOf("حیات", "زندگی", "life"),
        "zinda" to listOf("زندہ", "alive", "living"),
        "murda" to listOf("مردہ", "dead"),
        "zaiqa" to listOf("ذائقہ", "taste"),
        "zaika" to listOf("ذائقہ", "taste"),
        "chakh" to listOf("چکھ", "taste"),
        "chakhna" to listOf("چکھنا", "taste"),
        "qabr" to listOf("قبر", "grave"),
        "qabar" to listOf("قبر", "grave"),
        "hashr" to listOf("حشر", "gathering", "resurrection"),
        "hisab" to listOf("حساب", "account", "reckoning"),
        "hisaab" to listOf("حساب", "account", "reckoning"),
        "mizan" to listOf("میزان", "balance", "scale"),
        "tarazu" to listOf("ترازو", "میزان", "scale"),
        "ajar" to listOf("اجر", "reward"),
        "ajr" to listOf("اجر", "reward"),
        "sawab" to listOf("ثواب", "reward"),
        "jaza" to listOf("جزا", "reward", "recompense"),
        "badla" to listOf("بدلہ", "جزا", "recompense"),
        "saza" to listOf("سزا", "عذاب", "punishment"),
        "azab" to listOf("عذاب", "punishment", "torment"),
        "azaab" to listOf("عذاب", "punishment", "torment"),
        "firdous" to listOf("فردوس", "paradise"),
        "hoor" to listOf("حور", "houris"),
        "farishta" to listOf("فرشتہ", "angel"),
        "farishte" to listOf("فرشتے", "فرشتہ", "angels"),
        "farishton" to listOf("فرشتوں", "فرشتہ", "angels"),
        "malaika" to listOf("ملائکہ", "فرشتے", "angels"),
        "jinn" to listOf("جن", "jinn"),
        "jinnaat" to listOf("جنات", "جن", "jinn"),
        "rooh" to listOf("روح", "spirit", "soul"),
        "ruh" to listOf("روح", "spirit", "soul"),
        "jibreel" to listOf("جبریل", "جبرائیل", "gabriel"),
        "jibrael" to listOf("جبرائیل", "جبریل", "gabriel"),
        "wahi" to listOf("وحی", "revelation"),
        "paigham" to listOf("پیغام", "message"),
        "paigambar" to listOf("پیغمبر", "نبی", "رسول", "prophet"),
        "paighambar" to listOf("پیغمبر", "نبی", "رسول", "prophet"),
        "kitab" to listOf("کتاب", "book", "scripture"),
        "kitaab" to listOf("کتاب", "book"),
        "moajza" to listOf("معجزہ", "miracle"),
        "nishani" to listOf("نشانی", "آیت", "sign"),
        "nishaniyan" to listOf("نشانیاں", "نشانی", "signs"),
        "rasta" to listOf("راستہ", "راہ", "path", "way"),
        "raasta" to listOf("راستہ", "راہ", "path", "way"),
        "raah" to listOf("راہ", "راستہ", "path", "way"),
        "seedha" to listOf("سیدھا", "صراط", "straight"),
        "sirat" to listOf("صراط", "path"),
        "mustaqeem" to listOf("مستقیم", "straight"),
        "gumrah" to listOf("گمراہ", "astray"),
        "gumrahi" to listOf("گمراہی", "error", "astray"),
        "roshni" to listOf("روشنی", "نور", "light"),
        "andhera" to listOf("اندھیرا", "تاریکی", "darkness"),
        "andhere" to listOf("اندھیرے", "تاریکی", "darkness"),
        "tareeki" to listOf("تاریکی", "darkness"),
        "utara" to listOf("اتارا", "نازل", "revealed", "sent"),
        "nazil" to listOf("نازل", "revealed"),
        // Nature & Creation
        "zameen" to listOf("زمین", "earth"),
        "zamin" to listOf("زمین", "earth"),
        "asman" to listOf("آسمان", "heaven", "sky"),
        "aasman" to listOf("آسمان", "heaven", "sky"),
        "aasmaan" to listOf("آسمان", "heaven", "sky"),
        "suraj" to listOf("سورج", "شمس", "sun"),
        "chand" to listOf("چاند", "قمر", "moon"),
        "sitare" to listOf("ستارے", "ستارہ", "stars"),
        "sitara" to listOf("ستارہ", "star"),
        "raat" to listOf("رات", "لیل", "night"),
        "din" to listOf("دن", "یوم", "day"),
        "subah" to listOf("صبح", "فجر", "morning", "dawn"),
        "subha" to listOf("صبح", "morning", "dawn"),
        "shaam" to listOf("شام", "evening"),
        "sham" to listOf("شام", "evening"),
        "pani" to listOf("پانی", "water"),
        "paani" to listOf("پانی", "water"),
        "aag" to listOf("آگ", "نار", "fire"),
        "hawa" to listOf("ہوا", "wind"),
        "barish" to listOf("بارش", "rain"),
        "baarish" to listOf("بارش", "rain"),
        "badal" to listOf("بادل", "clouds", "cloud"),
        "pahad" to listOf("پہاڑ", "mountain", "mountains"),
        "pahar" to listOf("پہاڑ", "mountain", "mountains"),
        "samandar" to listOf("سمندر", "sea"),
        "darya" to listOf("دریا", "river", "sea"),
        "nehar" to listOf("نہر", "river", "stream"),
        "nahar" to listOf("نہر", "river", "stream"),
        "chashma" to listOf("چشمہ", "spring"),
        "baagh" to listOf("باغ", "garden"),
        "bagh" to listOf("باغ", "garden"),
        "phal" to listOf("پھل", "fruit", "fruits"),
        "darakht" to listOf("درخت", "tree"),
        "khet" to listOf("کھیت", "کشت", "crop", "field"),
        "mitti" to listOf("مٹی", "dust", "clay", "soil"),
        "patthar" to listOf("پتھر", "stone", "stones"),
        "pather" to listOf("پتھر", "stone"),
        "loha" to listOf("لوہا", "iron"),
        "sona" to listOf("سونا", "gold"),
        "chandi" to listOf("چاندی", "silver"),
        "saaya" to listOf("سایہ", "shade", "shadow"),
        "bijli" to listOf("بجلی", "lightning"),
        "garaj" to listOf("گرج", "thunder"),
        "zalzala" to listOf("زلزلہ", "earthquake"),
        "machli" to listOf("مچھلی", "fish", "whale"),
        "parinde" to listOf("پرندے", "birds"),
        "janwar" to listOf("جانور", "چوپائے", "animal", "cattle"),
        "oont" to listOf("اونٹ", "camel"),
        "oontni" to listOf("اونٹنی", "she-camel"),
        "gay" to listOf("گائے", "cow"),
        "gae" to listOf("گائے", "cow"),
        "ghoda" to listOf("گھوڑا", "horse"),
        "cheenti" to listOf("چیونٹی", "ant"),
        "chunti" to listOf("چیونٹی", "ant"),
        "makri" to listOf("مکڑی", "spider"),
        "shahad" to listOf("شہد", "honey"),
        "zaitoon" to listOf("زیتون", "olive"),
        "anjeer" to listOf("انجیر", "fig"),
        "khajoor" to listOf("کھجور", "date", "palm"),
        "angoor" to listOf("انگور", "grape", "grapes"),
        "anaar" to listOf("انار", "pomegranate"),
        "doodh" to listOf("دودھ", "milk"),
        "sharab" to listOf("شراب", "wine"),
        "gosht" to listOf("گوشت", "flesh", "meat"),
        "khana" to listOf("کھانا", "food"),
        "libas" to listOf("لباس", "garment", "clothing"),
        // People, Family & Society
        "log" to listOf("لوگ", "people"),
        "logon" to listOf("لوگوں", "لوگ", "people"),
        "insan" to listOf("انسان", "man", "mankind", "human"),
        "insaan" to listOf("انسان", "man", "mankind", "human"),
        "aadmi" to listOf("آدمی", "man"),
        "aurat" to listOf("عورت", "woman"),
        "auraton" to listOf("عورتوں", "عورت", "women"),
        "mard" to listOf("مرد", "men", "man"),
        "mardon" to listOf("مردوں", "مرد", "men"),
        "biwi" to listOf("بیوی", "زوجہ", "wife"),
        "shohar" to listOf("شوہر", "husband"),
        "nikah" to listOf("نکاح", "marriage"),
        "shadi" to listOf("شادی", "نکاح", "marriage"),
        "talaq" to listOf("طلاق", "divorce"),
        "beta" to listOf("بیٹا", "son"),
        "beti" to listOf("بیٹی", "daughter"),
        "aulad" to listOf("اولاد", "children", "offspring"),
        "bacha" to listOf("بچہ", "بچا", "child", "saved"),
        "bache" to listOf("بچے", "children"),
        "bhai" to listOf("بھائی", "brother"),
        "behan" to listOf("بہن", "sister"),
        "rishtedar" to listOf("رشتہ", "رشتہدار", "kin", "relatives"),
        "qurba" to listOf("قربی", "kin", "relatives"),
        "padosi" to listOf("پڑوسی", "neighbor", "neighbour"),
        "humsaya" to listOf("ہمسایہ", "پڑوسی", "neighbor"),
        "yateem" to listOf("یتیم", "orphan"),
        "yatim" to listOf("یتیم", "orphan"),
        "miskeen" to listOf("مسکین", "needy", "poor"),
        "ghareeb" to listOf("غریب", "فقیر", "poor"),
        "gareeb" to listOf("غریب", "فقیر", "poor"),
        "ameer" to listOf("امیر", "غنی", "rich", "wealthy"),
        "daulat" to listOf("دولت", "مال", "wealth"),
        "maal" to listOf("مال", "wealth", "property"),
        "sood" to listOf("سود", "ربا", "usury", "interest"),
        "riba" to listOf("ربا", "سود", "usury"),
        "tijarat" to listOf("تجارت", "trade"),
        "karobar" to listOf("کاروبار", "تجارت", "trade"),
        "qatl" to listOf("قتل", "kill", "murder"),
        "marna" to listOf("مرنا", "موت", "die", "death"),
        "chori" to listOf("چوری", "theft", "steal"),
        "naap" to listOf("ناپ", "measure"),
        "tol" to listOf("تول", "weight"),
        "sulah" to listOf("صلح", "peace", "reconciliation"),
        "aman" to listOf("امن", "peace", "security"),
        "fauj" to listOf("فوج", "لشکر", "army", "hosts"),
        "lashkar" to listOf("لشکر", "army", "hosts"),
        "badshah" to listOf("بادشاہ", "king"),
        "fatah" to listOf("فتح", "victory"),
        "fath" to listOf("فتح", "victory"),
        "shikast" to listOf("شکست", "defeat"),
        "ghulam" to listOf("غلام", "slave"),
        "azad" to listOf("آزاد", "free"),
        "qaid" to listOf("قید", "prison"),
        "faisla" to listOf("فیصلہ", "judge", "judgment"),
        "alim" to listOf("عالم", "scholar", "knowledgeable"),
        "qalam" to listOf("قلم", "pen"),
        "ghar" to listOf("گھر", "بیت", "house", "home"),
        "shehar" to listOf("شہر", "city", "town"),
        "shahar" to listOf("شہر", "city", "town"),
        "basti" to listOf("بستی", "town", "village"),
        "mulk" to listOf("ملک", "kingdom", "land"),
        // Body parts & Self
        "dil" to listOf("دل", "قلب", "heart"),
        "dilon" to listOf("دلوں", "قلوب", "hearts"),
        "jaan" to listOf("جان", "نفس", "soul", "self"),
        "nafs" to listOf("نفس", "soul", "self"),
        "aankh" to listOf("آنکھ", "eye"),
        "aankhen" to listOf("آنکھیں", "آنکھ", "eyes"),
        "aankhon" to listOf("آنکھوں", "آنکھ", "eyes"),
        "kaan" to listOf("کان", "ear", "ears"),
        "zaban" to listOf("زبان", "tongue"),
        "zuban" to listOf("زبان", "tongue"),
        "hath" to listOf("ہاتھ", "hand", "hands"),
        "haath" to listOf("ہاتھ", "hand", "hands"),
        "qadam" to listOf("قدم", "foot", "steps"),
        "paon" to listOf("پاؤں", "feet"),
        "sar" to listOf("سر", "head"),
        "chehra" to listOf("چہرہ", "face"),
        "seena" to listOf("سینہ", "chest", "breast"),
        "khoon" to listOf("خون", "blood"),
        "rag" to listOf("رگ", "vein"),
        "nazar" to listOf("نظر", "sight", "gaze"),
        "waqt" to listOf("وقت", "time"),
        "zamana" to listOf("زمانہ", "عصر", "time", "age"),
        "sada" to listOf("صدا", "آواز", "voice"),
        "awaz" to listOf("آواز", "voice"),
        "aawaz" to listOf("آواز", "voice"),
        "sawal" to listOf("سوال", "question"),
        "jawab" to listOf("جواب", "answer"),
        "shuru" to listOf("شروع", "begin", "start"),
        "aakhir" to listOf("آخر", "last", "end"),
        "pehle" to listOf("پہلے", "before"),
        "baad" to listOf("بعد", "after"),
        "upar" to listOf("اوپر", "above"),
        "neeche" to listOf("نیچے", "below", "under"),
        "andar" to listOf("اندر", "inside"),
        "bahar" to listOf("باہر", "outside"),
        "qareeb" to listOf("قریب", "near", "close"),
        "qarib" to listOf("قریب", "near"),
        "door" to listOf("دور", "far"),
        "wapas" to listOf("واپس", "لوٹ", "return"),
        "laut" to listOf("لوٹ", "return"),
        "chhor" to listOf("چھوڑ", "leave"),
        "bachao" to listOf("بچاؤ", "نجات", "save"),
        "najat" to listOf("نجات", "salvation", "deliverance"),
        "nijaat" to listOf("نجات", "salvation"),
        "paidaish" to listOf("پیدائش", "birth"),
        "wafat" to listOf("وفات", "death"),
        "bhook" to listOf("بھوک", "hunger"),
        "pyas" to listOf("پیاس", "thirst"),
        "pyaas" to listOf("پیاس", "thirst")
    )

    // Famous Quranic partial translations, phrases, topics & "baat" references
    private val PHRASE_INTENT_RULES: List<PhraseIntentRule> = listOf(
        PhraseIntentRule(
            id = "ease_after_hardship",
            labelEn = "With every hardship comes ease",
            labelUr = "بیشک ہر مشکل کے ساتھ آسانی ہے",
            triggers = listOf("har mushkil ke sath asani", "mushkil ke sath asani", "mushkil ke baad asani", "mushkil sath aasani", "alam nashrah", "inna maal usri yusra"),
            requiredTokenGroups = listOf(listOf("mushkil", "hardship", "tangi"), listOf("asani", "aasani", "aasan", "asan", "ease")),
            verses = listOf(94 to 5, 94 to 6),
            urduKeywords = listOf("مشکل", "آسانی", "ساتھ")
        ),
        PhraseIntentRule(
            id = "allah_with_patient",
            labelEn = "Allah is with the patient",
            labelUr = "بیشک اللہ صبر کرنے والوں کے ساتھ ہے",
            triggers = listOf("allah sabr karne walon ke sath", "sabr karne walon ke sath", "allah sabir", "innallaha maas sabireen"),
            requiredTokenGroups = listOf(listOf("sabr", "sabar", "sbr"), listOf("sath", "saath", "with")),
            verses = listOf(2 to 153, 2 to 249, 8 to 46),
            urduKeywords = listOf("صبر", "ساتھ")
        ),
        PhraseIntentRule(
            id = "favors_of_lord",
            labelEn = "Which of the favors of your Lord will you deny?",
            labelUr = "تم اپنے رب کی کون کون سی نعمتوں کو جھٹلاؤ گے",
            triggers = listOf("apne rab ki kaun si nemat", "rab ki kaun si nemat", "kaun si nemat", "konsi nemat", "fabiayyi", "nematon ko jhutlao"),
            requiredTokenGroups = listOf(listOf("nemat", "naimat", "neymat", "nematon", "nematen"), listOf("jhutla", "jhutlao", "jhutlate", "deny", "rab", "rabb")),
            verses = listOf(55 to 13, 55 to 16),
            urduKeywords = listOf("رب", "نعمت", "جھٹلاؤ")
        ),
        PhraseIntentRule(
            id = "ayat_al_kursi",
            labelEn = "Ayat al-Kursi",
            labelUr = "آیت الکرسی",
            triggers = listOf("ayat ul kursi", "ayatul kursi", "ayat e kursi", "kursi ki ayat", "allah la ilaha illa huwa", "al hayyul qayyum"),
            verses = listOf(2 to 255),
            urduKeywords = listOf("کرسی", "زندہ", "قائم")
        ),
        PhraseIntentRule(
            id = "hearts_peace_zikr",
            labelEn = "In the remembrance of Allah do hearts find rest",
            labelUr = "اللہ کے ذکر سے دلوں کو اطمینان ملتا ہے",
            triggers = listOf("allah ke zikr se dil", "zikr se dil", "dilon ko sukoon", "dil ka sukoon", "dil ko itminan", "ala bizikrillahi"),
            requiredTokenGroups = listOf(listOf("zikr", "ziker", "remembrance"), listOf("dil", "dilon", "sukoon", "sukun", "itminan", "itmenan", "chain", "heart")),
            verses = listOf(13 to 28),
            urduKeywords = listOf("ذکر", "دلوں", "اطمینان")
        ),
        PhraseIntentRule(
            id = "taste_of_death",
            labelEn = "Every soul shall taste death",
            labelUr = "ہر نفس کو موت کا ذائقہ چکھنا ہے",
            triggers = listOf("har jaan ko maut", "har nafs ko maut", "maut ka zaiqa", "maut ka zaika", "kullu nafsin", "zaiqa chakhna"),
            requiredTokenGroups = listOf(listOf("maut", "death"), listOf("zaiqa", "zaika", "chakh", "chakhna", "taste", "nafs", "jaan")),
            verses = listOf(3 to 185, 21 to 35, 29 to 57),
            urduKeywords = listOf("موت", "ذائقہ", "نفس")
        ),
        PhraseIntentRule(
            id = "inna_lillahi",
            labelEn = "To Allah we belong and to Him we return",
            labelUr = "ہم سب اللہ ہی کے ہیں اور اسی کی طرف لوٹ کر جانا ہے",
            triggers = listOf("inna lillahi", "hum allah ke hain", "usi ki taraf laut", "laut kar jana", "rajioon", "rajiun"),
            verses = listOf(2 to 156),
            urduKeywords = listOf("لوٹ", "اللہ")
        ),
        PhraseIntentRule(
            id = "no_burden_beyond_capacity",
            labelEn = "Allah does not burden a soul beyond its capacity",
            labelUr = "اللہ کسی جان پر اس کی طاقت سے زیادہ بوجھ نہیں ڈالتا",
            triggers = listOf("taqat se zyada bojh", "jaan par bojh", "la yukallifullahu", "kisi jaan par bojh", "wasat se zyada"),
            requiredTokenGroups = listOf(listOf("bojh", "burden"), listOf("taqat", "capacity", "zyada", "ziada")),
            verses = listOf(2 to 286),
            urduKeywords = listOf("بوجھ", "طاقت", "نفس")
        ),
        PhraseIntentRule(
            id = "do_not_despair",
            labelEn = "Do not despair of the mercy of Allah",
            labelUr = "اللہ کی رحمت سے مایوس نہ ہو",
            triggers = listOf("na umeed na ho", "rahmat se mayoos", "rehmat se mayoos", "mayoos na ho", "la taqnatu", "sab gunah maaf"),
            requiredTokenGroups = listOf(listOf("mayoos", "mayus", "naumeed", "despair"), listOf("rahmat", "rehmat", "mercy", "gunah")),
            verses = listOf(39 to 53, 12 to 87),
            urduKeywords = listOf("رحمت", "مایوس", "گناہ")
        ),
        PhraseIntentRule(
            id = "gratitude_increase",
            labelEn = "If you are grateful, I will surely increase you",
            labelUr = "اگر تم شکر کرو گے تو میں تمہیں اور زیادہ دوں گا",
            triggers = listOf("shukr karoge", "shukar karoge", "shukr karo badha dunga", "lain shakartum", "lazidannakum"),
            requiredTokenGroups = listOf(listOf("shukr", "shukar", "gratitude"), listOf("badha", "zyada", "ziada", "increase")),
            verses = listOf(14 to 7),
            urduKeywords = listOf("شکر", "زیادہ")
        ),
        PhraseIntentRule(
            id = "dua_yunus",
            labelEn = "Dua of Prophet Yunus (AS)",
            labelUr = "دعائے یونسؑ — لا الہ الا انت سبحانک",
            triggers = listOf("la ilaha illa anta", "dua yunus", "yunus ki dua", "machli wale", "inni kuntu minaz zalimeen"),
            verses = listOf(21 to 87),
            urduKeywords = listOf("یونس", "ظالموں", "سبحان")
        ),
        PhraseIntentRule(
            id = "dua_knowledge",
            labelEn = "My Lord, increase me in knowledge",
            labelUr = "اے میرے رب! میرے علم میں اضافہ فرما",
            triggers = listOf("rabbi zidni ilma", "ilm mein izafa", "ilm me izafa", "ilm badhne ki dua"),
            verses = listOf(20 to 114),
            urduKeywords = listOf("علم", "اضافہ")
        ),
        PhraseIntentRule(
            id = "rabbana_atina",
            labelEn = "Rabbana Atina (Good in this world and Hereafter)",
            labelUr = "ربنا آتنا فی الدنیا حسنۃ",
            triggers = listOf("rabbana atina", "duniya aur akhirat ki bhalai", "duniya me bhalai", "dunya aur akhirat"),
            verses = listOf(2 to 201),
            urduKeywords = listOf("دنیا", "آخرت", "بھلائی")
        ),
        PhraseIntentRule(
            id = "parents_dua_respect",
            labelEn = "Kindness & Dua for Parents",
            labelUr = "والدین کے ساتھ حسنِ سلوک اور دعا",
            triggers = listOf("maa baap ke liye dua", "walidain ke liye dua", "rabbi irhamhuma", "uf tak na kaho", "uff tak na kaho", "maa baap se husn sulook"),
            requiredTokenGroups = listOf(listOf("walidain", "waliden", "parents", "maa", "baap"), listOf("uf", "uff", "dua", "sulook", "ehsan", "ihsan", "rehm")),
            verses = listOf(17 to 23, 17 to 24, 31 to 14),
            urduKeywords = listOf("والدین", "رحم", "اف")
        ),
        PhraseIntentRule(
            id = "closer_than_jugular",
            labelEn = "Closer than the jugular vein",
            labelUr = "ہم اس کی شہ رگ سے بھی زیادہ قریب ہیں",
            triggers = listOf("shah rag se qareeb", "rag e jaan", "shehrag", "shah rag", "jugular vein"),
            verses = listOf(50 to 16),
            urduKeywords = listOf("شہ", "رگ", "قریب")
        ),
        PhraseIntentRule(
            id = "allah_best_planner",
            labelEn = "Allah is the best of planners",
            labelUr = "اللہ سب سے بہتر تدبیر کرنے والا ہے",
            triggers = listOf("behtar tadbeer", "khairul makireen", "tadbeer karne wala", "sab se behtar tadbeer"),
            verses = listOf(8 to 30, 3 to 54),
            urduKeywords = listOf("تدبیر", "بہتر")
        ),
        PhraseIntentRule(
            id = "backbiting_brother",
            labelEn = "Prohibition of Backbiting (Ghibat)",
            labelUr = "غیبت کی ممانعت — مردہ بھائی کا گوشت",
            triggers = listOf("murda bhai ka gosht", "ghibat ki ayat", "gheebat", "ghibat", "backbiting"),
            verses = listOf(49 to 12),
            urduKeywords = listOf("غیبت", "مردہ", "بھائی", "گوشت")
        ),
        PhraseIntentRule(
            id = "believers_brothers",
            labelEn = "The believers are but brothers",
            labelUr = "بیشک مومن آپس میں بھائی بھائی ہیں",
            triggers = listOf("momin bhai", "momin apas mein bhai", "innamal muminuna ikhwatun"),
            verses = listOf(49 to 10),
            urduKeywords = listOf("مومن", "بھائی")
        ),
        PhraseIntentRule(
            id = "tawakkul_provision",
            labelEn = "Whoever trusts in Allah, He is sufficient",
            labelUr = "جو اللہ پر بھروسہ کرے تو وہ اس کے لیے کافی ہے",
            triggers = listOf("allah par bharosa", "tawakkal", "rizq jahan se guman na ho", "guman na ho wahan se rizq", "kafi hai allah"),
            verses = listOf(65 to 2, 65 to 3, 3 to 159),
            urduKeywords = listOf("توکل", "کافی", "رزق")
        ),
        PhraseIntentRule(
            id = "ayat_e_noor",
            labelEn = "Verse of Light (Ayat an-Nur)",
            labelUr = "آیتِ نور — اللہ آسمانوں اور زمین کا نور ہے",
            triggers = listOf("zameen aur asman ka noor", "asmanon aur zameen ka noor", "ayat e noor", "ayate noor", "allah nurus samawati"),
            verses = listOf(24 to 35),
            urduKeywords = listOf("آسمانوں", "زمین", "نور")
        ),
        PhraseIntentRule(
            id = "atom_weight_good_evil",
            labelEn = "An atom's weight of good or evil",
            labelUr = "ذرہ برابر نیکی اور ذرہ برابر برائی",
            triggers = listOf("zarra barabar neki", "zarra barabar burai", "faman yamal misqala", "choti si neki"),
            requiredTokenGroups = listOf(listOf("zarra", "atom"), listOf("neki", "naiki", "burai", "evil", "good")),
            verses = listOf(99 to 7, 99 to 8),
            urduKeywords = listOf("ذرہ", "برابر", "نیکی", "برائی")
        ),
        PhraseIntentRule(
            id = "no_compulsion_religion",
            labelEn = "There is no compulsion in religion",
            labelUr = "دین میں کوئی زبردستی نہیں",
            triggers = listOf("deen mein zabardasti", "deen me zabardasti", "la ikraha fid deen", "zabardasti nahi"),
            verses = listOf(2 to 256),
            urduKeywords = listOf("دین", "زبردستی")
        ),
        PhraseIntentRule(
            id = "saving_a_life",
            labelEn = "Saving one life is like saving all mankind",
            labelUr = "ایک جان کو بچانا پوری انسانیت کو بچانے جیسا ہے",
            triggers = listOf("ek insaan ko qatl", "ek jaan bachana", "puri insaniyat", "ek shakhs ko mara"),
            verses = listOf(5 to 32),
            urduKeywords = listOf("قتل", "جان", "انسان")
        ),
        PhraseIntentRule(
            id = "prayer_prevents_evil",
            labelEn = "Prayer restrains from immorality and wrongdoing",
            labelUr = "نماز بے حیائی اور برے کاموں سے روکتی ہے",
            triggers = listOf("namaz burai se rokti", "namaz be hayai", "namaz behayai", "fuhash aur munkar"),
            verses = listOf(29 to 45),
            urduKeywords = listOf("نماز", "بےحیائی", "برائی")
        ),
        PhraseIntentRule(
            id = "fasting_prescribed",
            labelEn = "Fasting is prescribed upon you",
            labelUr = "تم پر روزے فرض کیے گئے ہیں",
            triggers = listOf("roza farz", "roze farz", "tum par roza", "kutiba alaikumus siyam"),
            verses = listOf(2 to 183, 2 to 185),
            urduKeywords = listOf("روزے", "فرض", "تقوی")
        ),
        PhraseIntentRule(
            id = "ayat_tatheer",
            labelEn = "Verse of Purification (Ayat at-Tathir)",
            labelUr = "آیتِ تطہیر — اہل بیتؑ",
            triggers = listOf("ayat e tatheer", "ayat tatheer", "ayate tatheer", "ahlul bayt ki ayat", "ahle bait ki ayat"),
            verses = listOf(33 to 33),
            urduKeywords = listOf("اہل", "بیت", "پاک")
        ),
        PhraseIntentRule(
            id = "ayat_mawaddat",
            labelEn = "Verse of Love for Kinship (Ayat al-Mawaddah)",
            labelUr = "آیتِ مودت — قرابت داروں کی محبت",
            triggers = listOf("ayat e mawaddat", "ayat mawaddat", "mawaddat ki ayat", "qurba ki mohabbat"),
            verses = listOf(42 to 23),
            urduKeywords = listOf("مودت", "قربی", "محبت")
        ),
        PhraseIntentRule(
            id = "ayat_wilayat",
            labelEn = "Verse of Wilayah (Zakat in Ruku)",
            labelUr = "آیتِ ولایت — رکوع میں زکوٰۃ",
            triggers = listOf("ayat e wilayat", "ayat wilayat", "wilayat ki ayat", "ruku mein zakat", "ruku me zakat"),
            verses = listOf(5 to 55),
            urduKeywords = listOf("ولی", "رکوع", "زکوٰۃ")
        ),
        PhraseIntentRule(
            id = "ayat_tabligh",
            labelEn = "Verse of Proclamation (Ayat at-Tabligh / Ghadir)",
            labelUr = "آیتِ تبلیغ — واقعہ غدیر",
            triggers = listOf("ayat e tabligh", "ayat tabligh", "ghadeer ki ayat", "ghadir ki ayat"),
            verses = listOf(5 to 67),
            urduKeywords = listOf("تبلیغ", "پہنچا", "رسول")
        ),
        PhraseIntentRule(
            id = "ayat_ikmal",
            labelEn = "Perfection of Religion (Al-Yawma Akmaltu)",
            labelUr = "آج میں نے تمہارا دین مکمل کر دیا",
            triggers = listOf("deen mukammal", "akmaltu lakum", "akmalto lakum", "din mukammal"),
            verses = listOf(5 to 3),
            urduKeywords = listOf("دین", "مکمل", "نعمت")
        ),
        PhraseIntentRule(
            id = "ayat_mubahala",
            labelEn = "Verse of Mubahala",
            labelUr = "آیتِ مباہلہ",
            triggers = listOf("ayat e mubahala", "mubahala ki ayat", "mubahila ki ayat"),
            verses = listOf(3 to 61),
            urduKeywords = listOf("مباہلہ", "نفس", "فرزند")
        ),
        PhraseIntentRule(
            id = "evil_eye_envy",
            labelEn = "Protection from Evil Eye & Envy",
            labelUr = "نظرِ بد اور حسد سے پناہ کی آیات",
            triggers = listOf("nazar e bad", "nazar bad", "hasad karne wale", "hasad ki ayat", "hasad se bachne"),
            verses = listOf(68 to 51, 113 to 5),
            urduKeywords = listOf("حسد", "نظر", "نگاہ")
        ),
        PhraseIntentRule(
            id = "truth_prevails",
            labelEn = "Truth has come and falsehood has vanished",
            labelUr = "حق آ گیا اور باطل مٹ گیا",
            triggers = listOf("haq aa gaya", "haq aaya batil", "batil mit gaya", "jaal haqqu"),
            verses = listOf(17 to 81),
            urduKeywords = listOf("حق", "باطل", "مٹ")
        ),
        PhraseIntentRule(
            id = "hijab_modesty",
            labelEn = "Verses of Hijab & Modesty",
            labelUr = "پردہ اور حجاب کی آیات",
            triggers = listOf("parda ki ayat", "parday ki ayat", "hijab ki ayat", "parde ka hukm"),
            verses = listOf(24 to 31, 33 to 59),
            urduKeywords = listOf("پردہ", "حجاب", "نگاہیں", "چادر")
        ),
        PhraseIntentRule(
            id = "wuzu_tayammum",
            labelEn = "Verse of Wudu & Tayammum",
            labelUr = "وضو اور تیمم کی آیت",
            triggers = listOf("wuzu ki ayat", "wudu ki ayat", "tayammum ki ayat", "wazu ka tariqa"),
            verses = listOf(5 to 6),
            urduKeywords = listOf("وضو", "تیمم", "چہرے", "ہاتھ")
        ),
        PhraseIntentRule(
            id = "fire_cool_ibrahim",
            labelEn = "Fire became cool and safe for Prophet Ibrahim (AS)",
            labelUr = "اے آگ ابراہیمؑ پر ٹھنڈی اور سلامتی بن جا",
            triggers = listOf("aag thandi", "ibrahim aag", "nar e namrood", "barda wasalama"),
            verses = listOf(21 to 69),
            urduKeywords = listOf("آگ", "ابراہیم", "ٹھنڈی", "سلامتی")
        ),
        PhraseIntentRule(
            id = "man_in_loss",
            labelEn = "Indeed, mankind is in loss (Surah Al-Asr)",
            labelUr = "بیشک انسان خسارے میں ہے",
            triggers = listOf("insaan khasare mein", "insan khasare me", "waqt ki qasam", "wal asr"),
            verses = listOf(103 to 1, 103 to 2, 103 to 3),
            urduKeywords = listOf("عصر", "انسان", "خسارے")
        ),
        PhraseIntentRule(
            id = "good_for_you_dislike",
            labelEn = "Perhaps you dislike a thing and it is good for you",
            labelUr = "شاید تم ایک چیز کو ناپسند کرو اور وہ تمہارے لیے بہتر ہو",
            triggers = listOf("napasand karo", "behtar ho sakta", "shayad koi chez behtar", "jo tumhare liye behtar"),
            verses = listOf(2 to 216),
            urduKeywords = listOf("ناپسند", "بہتر")
        ),
        PhraseIntentRule(
            id = "interest_usury_forbidden",
            labelEn = "Trade is permitted and Usury (Sood) is forbidden",
            labelUr = "تجارت حلال اور سود حرام ہے",
            triggers = listOf("sood haram", "tijarat halal", "sood ki ayat", "riba ki ayat"),
            verses = listOf(2 to 275, 2 to 278),
            urduKeywords = listOf("سود", "تجارت", "حرام", "حلال")
        ),
        PhraseIntentRule(
            id = "call_upon_me_answer",
            labelEn = "Call upon Me; I will respond to you",
            labelUr = "مجھے پکارو میں تمہاری دعا قبول کروں گا",
            triggers = listOf("mujhe pukaro", "dua qubool", "dua qabool", "uduni astajib", "pukaro main qubool"),
            verses = listOf(40 to 60, 2 to 186),
            urduKeywords = listOf("پکارو", "قبول", "دعا")
        ),
        PhraseIntentRule(
            id = "children_coolness_eyes",
            labelEn = "Comfort of our eyes from spouses and offspring",
            labelUr = "ہمیں اپنی بیویوں اور اولاد سے آنکھوں کی ٹھنڈک عطا فرما",
            triggers = listOf("aankhon ki thandak", "aulad ke liye dua", "rabbana hablana"),
            verses = listOf(25 to 74),
            urduKeywords = listOf("آنکھوں", "ٹھنڈک", "اولاد")
        ),
        PhraseIntentRule(
            id = "shab_e_qadr_verse",
            labelEn = "Night of Decree (Laylat al-Qadr)",
            labelUr = "شبِ قدر ہزار مہینوں سے بہتر ہے",
            triggers = listOf("hazar mahinon se behtar", "hazaar mahino se behtar", "shab e qadr ki ayat", "inna anzalnahu"),
            verses = listOf(97 to 1, 97 to 3),
            urduKeywords = listOf("قدر", "ہزار", "مہینوں", "بہتر")
        )
    )

    private val NORMALIZED_PHRASE_RULES: List<PhraseIntentRule> by lazy {
        PHRASE_INTENT_RULES.map { rule ->
            rule.copy(
                triggers = rule.triggers.map { SearchTextNormalizer.normalizeForSearch(it) }.filter { it.isNotEmpty() }
            )
        }
    }

    /**
     * Parses natural Roman-Urdu Quran references (only invoked as an additive fallback when
     * the existing `QuranReferenceParser.parse(...)` returned null).
     */
    fun parseRomanUrduReference(rawQuery: String, surahs: List<Surah>): ParsedQuranReference? {
        if (surahs.isEmpty()) return null
        val cleaned = SearchTextNormalizer.normalizeDigits(rawQuery)
            .replace('：', ':')
            .replace('?', ' ')
            .replace('؟', ' ')
            .replace(',', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isBlank()) return null

        // 1. Juz / Para / Sipara lookup (e.g., "para 30", "sipara 2", "juz 1")
        val juzMatch = JUZ_REF_REGEX.matchEntire(cleaned)
        if (juzMatch != null) {
            val juzNum = juzMatch.groupValues[1].toIntOrNull() ?: return null
            if (juzNum in 1..30) {
                val (sNum, aNum) = JUZ_START_MAP[juzNum] ?: return null
                val surah = surahs.firstOrNull { it.number == sNum } ?: return null
                return ParsedQuranReference(
                    surah = surah,
                    requestedSurahNumber = sNum,
                    ayahNumber = aNum.coerceIn(1, surah.ayahCount),
                    isValid = true
                )
            }
            return ParsedQuranReference(
                surah = null,
                requestedSurahNumber = null,
                ayahNumber = null,
                isValid = false,
                validationMessage = "Invalid Para/Juz number $juzNum. Please choose between 1 and 30."
            )
        }

        // 2. Numeric Roman Urdu pattern (e.g., "surah 2 ki ayat 255", "2 ki 255")
        val numKiMatch = NUMERIC_KI_REF_REGEX.matchEntire(cleaned)
        if (numKiMatch != null) {
            val sNum = numKiMatch.groupValues[1].toIntOrNull() ?: return null
            val aNum = numKiMatch.groupValues[2].toIntOrNull() ?: return null
            return buildValidatedRef(sNum, aNum, surahs)
        }

        // 3. Ayat-first pattern (e.g., "ayat 255 surah baqarah", "verse 12 of yusuf")
        val ayatFirst = AYAT_FIRST_REF_REGEX.matchEntire(cleaned)
        if (ayatFirst != null) {
            val aNum = ayatFirst.groupValues[1].toIntOrNull()
            val surahName = ayatFirst.groupValues[2].trim()
            if (aNum != null && surahName.isNotBlank()) {
                val surah = QuranReferenceParser.findMatchingSurah(surahName, surahs)
                if (surah != null) {
                    return buildValidatedRef(surah.number, aNum, surahs)
                }
            }
        }

        // 4. Named Surah with Roman Urdu connector / ordinal (e.g., "surah yaseen ki pehli ayat", "baqarah ki 255")
        val namedMatch = NAMED_ROMAN_REF_REGEX.matchEntire(cleaned)
        if (namedMatch != null) {
            val rawName = namedMatch.groupValues[1]
                .replace(Regex("\\b(ki|ka|ke|me|mein|se|surah|sura)\\b", RegexOption.IGNORE_CASE), "")
                .trim()
            val rawAyah = namedMatch.groupValues[2].lowercase()
            if (rawName.length >= 2) {
                val surah = QuranReferenceParser.findMatchingSurah(rawName, surahs)
                if (surah != null) {
                    val aNum = rawAyah.toIntOrNull() ?: when (val ord = ORDINAL_WORDS[rawAyah]) {
                        -1 -> surah.ayahCount
                        else -> ord
                    }
                    if (aNum != null) {
                        return buildValidatedRef(surah.number, aNum, surahs)
                    }
                }
            }
        }

        return null
    }

    private fun buildValidatedRef(sNum: Int, aNum: Int, surahs: List<Surah>): ParsedQuranReference {
        if (sNum !in 1..114) {
            return ParsedQuranReference(
                surah = null,
                requestedSurahNumber = sNum,
                ayahNumber = aNum,
                isValid = false,
                validationMessage = "Invalid Surah number $sNum. Please choose between 1 and 114."
            )
        }
        val surah = surahs.firstOrNull { it.number == sNum } ?: return ParsedQuranReference(
            surah = null,
            requestedSurahNumber = sNum,
            ayahNumber = aNum,
            isValid = false,
            validationMessage = "Surah $sNum was not found in local database."
        )
        if (aNum !in 1..surah.ayahCount) {
            return ParsedQuranReference(
                surah = surah,
                requestedSurahNumber = sNum,
                ayahNumber = aNum,
                isValid = false,
                validationMessage = "Surah ${surah.englishName} (${surah.number}) has ${surah.ayahCount} Ayahs — Ayat $aNum is out of range."
            )
        }
        return ParsedQuranReference(
            surah = surah,
            requestedSurahNumber = sNum,
            ayahNumber = aNum,
            isValid = true
        )
    }

    /**
     * Checks if a token is purely ASCII Latin letters (likely Roman Urdu or English).
     */
    fun isLatinToken(token: String): Boolean {
        if (token.isEmpty()) return false
        for (i in token.indices) {
            if (token[i] !in 'a'..'z') return false
        }
        return true
    }

    /**
     * Checks if a token starts in the Arabic/Urdu Unicode block.
     */
    fun isUrduOrArabicToken(token: String): Boolean {
        if (token.isEmpty()) return false
        return token[0] in '\u0600'..'\u06FF'
    }

    /**
     * Filters out Roman Urdu grammar/filler words ONLY when we have other meaningful content words.
     */
    fun filterRomanUrduFillers(tokens: List<String>): List<String> {
        if (tokens.size <= 1) return tokens
        val filtered = tokens.filterNot { ROMAN_URDU_FILLERS.contains(it) }
        return filtered.ifEmpty { tokens }
    }

    /**
     * Expands a Roman Urdu token into normalized Urdu & English equivalents using the everyday
     * Quran/Hadith/translation dictionary plus light Roman-Urdu suffix stripping.
     */
    fun expandRomanUrduToScriptTokens(rawToken: String): Set<String> {
        if (rawToken.length < 2 || !isLatinToken(rawToken)) return emptySet()
        val results = LinkedHashSet<String>(6)

        fun collect(key: String) {
            ROMAN_TO_SCRIPT_MAP[key]?.forEach { entry ->
                val norm = SearchTextNormalizer.normalizeForSearch(entry)
                if (norm.isNotEmpty()) {
                    results.add(norm)
                }
            }
        }

        collect(rawToken)

        // Strip common Roman-Urdu plural / inflection suffixes
        val suffixes = listOf("walon", "walay", "wale", "wali", "wala", "iyan", "iyon", "oon", "on", "ain", "ein", "en", "an", "ay", "ey", "un", "e", "i", "o", "a")
        for (suf in suffixes) {
            if (rawToken.length > suf.length + 2 && rawToken.endsWith(suf)) {
                val base = rawToken.substring(0, rawToken.length - suf.length)
                collect(base)
                if (results.isNotEmpty()) break
            }
        }

        return results
    }

    /**
     * Matches common Roman-Urdu partial translations, famous verses & Islamic "baat" phrases.
     */
    fun matchRomanUrduPhraseIntents(normQuery: String, queryTokens: List<String>): List<PhraseIntentMatch> {
        if (normQuery.length < 4) return emptyList()
        val tokenSet = queryTokens.toHashSet()
        val matched = ArrayList<PhraseIntentMatch>(3)

        for (rule in NORMALIZED_PHRASE_RULES) {
            var hit = false
            for (trig in rule.triggers) {
                if (normQuery.contains(trig) || (trig.length >= 6 && normQuery.length >= 6 && trig.contains(normQuery))) {
                    hit = true
                    break
                }
            }
            if (!hit && rule.requiredTokenGroups.isNotEmpty()) {
                val allGroupsMatch = rule.requiredTokenGroups.all { group ->
                    group.any { g -> tokenSet.contains(g) || (g.length >= 4 && normQuery.contains(g)) }
                }
                if (allGroupsMatch) {
                    hit = true
                }
            }
            if (hit) {
                matched.add(
                    PhraseIntentMatch(
                        id = rule.id,
                        labelEn = rule.labelEn,
                        labelUr = rule.labelUr,
                        verses = rule.verses,
                        urduKeywords = rule.urduKeywords
                    )
                )
            }
        }
        return matched
    }

    /**
     * Unified cross-script phonetic consonant skeleton for BOTH Roman Urdu and Urdu/Arabic tokens.
     * Examples:
     * - "mushkil" -> "mSkl"   | "مشکل" -> "mSkl"
     * - "beshak"  -> "bSk"    | "بیشک" -> "bSk"
     * - "asani"   -> "asn"    | "آسانی" -> "asn"
     * - "nemat"   -> "nmt"    | "نعمت" -> "nmt"
     * - "zameen"  -> "zmn"    | "زمین" -> "zmn"
     * - "asman"   -> "asmn"   | "آسمان" -> "asmn"
     * - "farishte"-> "frSt"   | "فرشتے" -> "frSt"
     * - "qiyamat" -> "kmt"    | "قیامت" -> "kmt"
     * - "maghfirat"->"mGfrt"  | "مغفرت" -> "mGfrt"
     */
    fun romanToUrduPhoneticSkeleton(rawRoman: String): String {
        val len = rawRoman.length
        if (len < 3) return ""
        val sb = StringBuilder(len)
        var prev = '\u0000'
        var i = 0

        fun emit(ch: Char, isStart: Boolean) {
            if (ch == prev) return
            if (isStart || sb.isEmpty()) {
                sb.append(ch)
                prev = ch
            } else if (ch != 'a' && ch != 'v' && ch != 'y') {
                sb.append(ch)
                prev = ch
            }
        }

        while (i < len) {
            val c = rawRoman[i].lowercaseChar()
            if (c !in 'a'..'z') {
                i++
                continue
            }
            val next = if (i + 1 < len) rawRoman[i + 1].lowercaseChar() else '\u0000'
            val isStart = sb.isEmpty() && i == 0

            // Check Roman-Urdu digraphs first
            when {
                c == 's' && next == 'h' -> { emit('S', isStart); i += 2; continue }
                c == 'k' && next == 'h' -> { emit('K', isStart); i += 2; continue }
                c == 'g' && next == 'h' -> { emit('G', isStart); i += 2; continue }
                c == 'c' && next == 'h' -> { emit('C', isStart); i += 2; continue }
                c == 'b' && next == 'h' -> { emit('b', isStart); i += 2; continue }
                c == 'p' && next == 'h' -> { emit('p', isStart); i += 2; continue }
                c == 't' && next == 'h' -> { emit('t', isStart); i += 2; continue }
                c == 'd' && next == 'h' -> { emit('d', isStart); i += 2; continue }
                c == 'j' && next == 'h' -> { emit('j', isStart); i += 2; continue }
                c == 'r' && next == 'h' -> { emit('r', isStart); i += 2; continue }
                c == 'z' && next == 'h' -> { emit('z', isStart); i += 2; continue }
                c == 'a' && (next == 'a' || next == 'i' || next == 'u') -> {
                    if (isStart) emit('a', true)
                    i += 2
                    continue
                }
                c == 'e' && (next == 'e' || next == 'i' || next == 'y') -> {
                    if (isStart) emit('a', true)
                    i += 2
                    continue
                }
                c == 'o' && (next == 'o' || next == 'u') -> {
                    if (isStart) emit('a', true)
                    i += 2
                    continue
                }
                c == 'a' || c == 'e' || c == 'i' || c == 'o' || c == 'u' -> {
                    if (isStart) emit('a', true)
                    i++
                    continue
                }
                c == 'y' -> {
                    if (isStart) emit('y', true)
                    i++
                    continue
                }
                c == 'w' || c == 'v' -> {
                    if (isStart) emit('v', true)
                    i++
                    continue
                }
                c == 'q' || c == 'c' || c == 'k' -> { emit('k', isStart); i++ }
                c == 'z' -> { emit('z', isStart); i++ }
                c == 's' -> { emit('s', isStart); i++ }
                c == 'h' -> {
                    // Drop trailing silent h (e.g., surah, jannah, fatihah, rehmat keeps medial h)
                    if (i < len - 1 || isStart) {
                        emit('h', isStart)
                    }
                    i++
                }
                else -> { emit(c, isStart); i++ }
            }
        }
        return if (sb.length >= 3) sb.toString() else ""
    }

    /**
     * Converts a normalized Urdu/Arabic token into the SAME phonetic consonant skeleton
     * space as [romanToUrduPhoneticSkeleton] so Roman Urdu matches any Urdu/Arabic word in O(1).
     */
    fun urduToPhoneticSkeleton(rawUrdu: String): String {
        val len = rawUrdu.length
        if (len < 3) return ""
        val sb = StringBuilder(len)
        var prev = '\u0000'

        fun emit(ch: Char, isStart: Boolean) {
            if (ch == prev) return
            if (isStart || sb.isEmpty()) {
                sb.append(ch)
                prev = ch
            } else if (ch != 'a' && ch != 'v' && ch != 'y') {
                sb.append(ch)
                prev = ch
            }
        }

        for (i in 0 until len) {
            val ch = rawUrdu[i]
            val isStart = sb.isEmpty() && i == 0
            val isLast = i == len - 1
            when (ch) {
                'ا', 'أ', 'إ', 'آ', 'ٱ', 'ع' -> if (isStart) emit('a', true)
                'و', 'ؤ' -> if (isStart) emit('v', true)
                'ي', 'ی', 'ى', 'ے', 'ئ', 'ۓ' -> if (isStart) emit('y', true)
                'ب' -> emit('b', isStart)
                'پ' -> emit('p', isStart)
                'ت', 'ٹ', 'ط' -> emit('t', isStart)
                'ج' -> emit('j', isStart)
                'چ' -> emit('C', isStart)
                'ح', 'ه', 'ہ', 'ة', 'ۃ', 'ھ', 'ۂ', 'ۀ' -> if (!isLast || isStart) emit('h', isStart)
                'خ' -> emit('K', isStart)
                'د', 'ڈ' -> emit('d', isStart)
                'ذ', 'ز', 'ژ', 'ض', 'ظ' -> emit('z', isStart)
                'ر', 'ڑ' -> emit('r', isStart)
                'س', 'ث', 'ص' -> emit('s', isStart)
                'ش' -> emit('S', isStart)
                'غ' -> emit('G', isStart)
                'ف' -> emit('f', isStart)
                'ق', 'ک', 'ك' -> emit('k', isStart)
                'گ' -> emit('g', isStart)
                'ل' -> emit('l', isStart)
                'م' -> emit('m', isStart)
                'ن', 'ں' -> emit('n', isStart)
                else -> {}
            }
        }
        return if (sb.length >= 3) sb.toString() else ""
    }

    // Extra canonical terms (Surah names, Duas, Ziyarat, Namaz, Prophets, Imams & core Islamic terms)
    private val EXTRA_AUTOCORRECT_WORDS: Set<String> = setOf(
        "quran", "surah", "ayat", "ayah", "verse", "para", "sipara", "juz", "hadith", "tafsir", "tafseer",
        "fatiha", "baqarah", "imran", "nisa", "maidah", "anam", "araf", "anfal", "tawbah", "yunus",
        "hud", "yusuf", "rad", "ibrahim", "hijr", "nahl", "isra", "kahf", "maryam", "taha",
        "anbiya", "hajj", "muminun", "noor", "furqan", "shuara", "naml", "qasas", "ankabut", "rum",
        "luqman", "sajdah", "ahzab", "saba", "fatir", "yaseen", "saffat", "zumar", "ghafir", "fussilat",
        "shura", "zukhruf", "dukhan", "jathiya", "ahqaf", "muhammad", "fath", "hujurat", "dhariyat", "tur",
        "najm", "qamar", "rahman", "waqiah", "hadid", "mujadila", "hashr", "mumtahina", "saff", "jumuah",
        "munafiqun", "taghabun", "talaq", "tahrim", "mulk", "qalam", "haqqah", "maarij", "nuh", "jinn",
        "muzzammil", "muddaththir", "qiyamah", "insan", "mursalat", "naba", "naziat", "abasa", "takwir", "infitar",
        "mutaffifin", "inshiqaq", "buruj", "tariq", "ala", "ghashiyah", "fajr", "balad", "shams", "layl",
        "duha", "sharh", "inshirah", "tin", "alaq", "qadr", "bayyinah", "zalzalah", "adiyat", "qariah",
        "takathur", "asr", "humazah", "fil", "quraysh", "quraish", "maun", "kausar", "kawthar", "kafirun",
        "nasr", "masad", "lahab", "ikhlas", "falaq", "nas",
        "shahadat", "shaheed", "karbala", "ashura", "muharram", "arbaeen", "azadari",
        "maghfirat", "istighfar", "tawbah", "tawakkul", "pareshani", "walidain", "maafi",
        "sabr", "shifa", "rizq", "barakah", "rahmat", "hidayat", "hikmat", "taqwa", "iman",
        "kumayl", "tawassul", "nudba", "ahad", "kisa", "mashlool", "jawshan", "waris", "ziyarat",
        "dua", "munajat", "namaz", "salat", "wudu", "wuzu", "ghusl", "tayammum", "taharat", "najasat",
        "taqlid", "mujtahid", "sistani", "masail", "masala", "safar", "musafir", "ramadan", "ramzan", "roza",
        "ghufayla", "tahajjud", "mayyit", "wahshat", "amal", "amaal", "azab",
        "hussain", "hasan", "fatima", "zahra", "zainab", "abbas", "sajjad", "baqir", "sadiq",
        "kazim", "reza", "taqi", "naqi", "askari", "mahdi", "masumeen", "ahlulbayt",
        "firaun", "namrood", "qaroon", "haman", "musa", "sulaiman", "dawood", "isa", "ayyub",
        "ismail", "yaqub", "harun", "zulqarnain", "yajooj", "majooj", "khidr", "bilqis",
        "ghadir", "ghadeer", "mubahala", "tatheer", "mawaddat", "wilayat", "tabligh", "miraj",
        "badr", "uhud", "khandaq", "hunayn", "tabuk", "hijrat", "kursi", "bismillah",
        "patience", "forgiveness", "healing", "sustenance", "mercy", "gratitude", "prayer",
        "martyrdom", "parents", "guidance", "knowledge", "wisdom", "justice", "paradise", "hellfire",
        "resurrection", "charity", "fasting", "travel", "protection", "anxiety", "sorrow", "grief",
        "allah", "islam", "islamic", "muslim", "prophet", "imam", "angel", "angels", "heaven", "earth",
        "death", "life", "heart", "hearts", "peace", "truth", "enemy", "friend", "morning", "night",
        "water", "fire", "rain", "light", "darkness", "mountain", "river", "ocean", "garden"
    )

    private val KNOWN_AUTOCORRECT_WORDS: List<String> by lazy {
        val set = LinkedHashSet<String>(ROMAN_TO_SCRIPT_MAP.size + EXTRA_AUTOCORRECT_WORDS.size)
        set.addAll(EXTRA_AUTOCORRECT_WORDS)
        for (k in ROMAN_TO_SCRIPT_MAP.keys) {
            if (k.length >= 3 && isLatinToken(k)) set.add(k)
        }
        set.toList()
    }

    private val KNOWN_AUTOCORRECT_SET: Set<String> by lazy {
        val set = HashSet<String>(KNOWN_AUTOCORRECT_WORDS.size + ROMAN_URDU_FILLERS.size + ORDINAL_WORDS.size)
        set.addAll(KNOWN_AUTOCORRECT_WORDS)
        set.addAll(ROMAN_URDU_FILLERS)
        set.addAll(ORDINAL_WORDS.keys)
        set
    }

    private val AUTOCORRECT_SKELETON_MAP: Map<String, List<String>> by lazy {
        val map = HashMap<String, MutableList<String>>(KNOWN_AUTOCORRECT_WORDS.size)
        for (word in KNOWN_AUTOCORRECT_WORDS) {
            val skel = romanToUrduPhoneticSkeleton(word)
            if (skel.length >= 3) {
                map.getOrPut(skel) { ArrayList(2) }.add(word)
            }
        }
        map
    }

    /**
     * Checks whether a Latin token is already an exact known Roman-Urdu/English/Islamic word.
     */
    fun isKnownLatinWord(token: String): Boolean = KNOWN_AUTOCORRECT_SET.contains(token)

    /**
     * Auto-corrects a misspelled Latin token (Roman Urdu, English, Surah name, Dua, Islamic term)
     * using exact phonetic skeleton matching first and bounded Damerau-Levenshtein distance second.
     * Returns null when the word is already known, too short, or has no confident correction.
     */
    fun autoCorrectToken(rawTok: String): String? {
        if (rawTok.length < 3 || !isLatinToken(rawTok)) return null
        if (KNOWN_AUTOCORRECT_SET.contains(rawTok)) return null

        // 1. Exact cross-spelling phonetic skeleton match (e.g., "muskhil"->"mushkil", "nmaaz"->"namaz", "qyamt"->"qiyamat")
        val skel = romanToUrduPhoneticSkeleton(rawTok)
        if (skel.length >= 3) {
            val skelMatches = AUTOCORRECT_SKELETON_MAP[skel]
            if (!skelMatches.isNullOrEmpty()) {
                var bestWord: String? = null
                var bestDist = Int.MAX_VALUE
                for (cand in skelMatches) {
                    val dist = SearchTextNormalizer.damerauLevenshtein(rawTok, cand)
                    val maxAllowed = when {
                        maxOf(rawTok.length, cand.length) <= 4 -> 1
                        maxOf(rawTok.length, cand.length) <= 7 -> 2
                        else -> 3
                    }
                    if (dist <= maxAllowed && dist < bestDist) {
                        bestDist = dist
                        bestWord = cand
                    }
                }
                if (bestWord != null) return bestWord
            }
        }

        // 2. Bounded Damerau-Levenshtein over known dictionary (catches transpositions, typos, missing/extra keys)
        if (rawTok.length < 4) return null
        val maxDistGlobal = when {
            rawTok.length <= 5 -> 1
            rawTok.length <= 8 -> 2
            else -> 3
        }
        var bestCand: String? = null
        var bestScore = Int.MAX_VALUE
        for (cand in KNOWN_AUTOCORRECT_WORDS) {
            if (kotlin.math.abs(cand.length - rawTok.length) > maxDistGlobal) continue
            // Avoid rewriting short unrelated words with completely different first letter unless transposed
            if (rawTok.length <= 5 && cand[0] != rawTok[0] &&
                !(rawTok.length >= 2 && cand.length >= 2 && cand[0] == rawTok[1] && cand[1] == rawTok[0])
            ) {
                continue
            }
            val dist = SearchTextNormalizer.damerauLevenshtein(rawTok, cand)
            val allowed = when {
                maxOf(rawTok.length, cand.length) <= 5 -> 1
                maxOf(rawTok.length, cand.length) <= 8 -> 2
                else -> if (rawTok[0] == cand[0]) 3 else 2
            }
            if (dist <= allowed) {
                val prefixBonus = if (rawTok.length >= 2 && cand.length >= 2 && rawTok[0] == cand[0] && rawTok[1] == cand[1]) -1 else 0
                val rankScore = dist * 10 + kotlin.math.abs(cand.length - rawTok.length) + prefixBonus
                if (rankScore < bestScore) {
                    bestScore = rankScore
                    bestCand = cand
                }
            }
        }
        return bestCand
    }

    /**
     * Auto-corrects misspelled tokens in a query, skipping tokens that are already strongly
     * present in the app's search index (`isKnownInIndex`).
     * Returns pair of (correctedTokenList, map of original -> corrected).
     */
    fun autoCorrectTokens(
        tokens: List<String>,
        isKnownInIndex: (String) -> Boolean
    ): Pair<List<String>, Map<String, String>> {
        if (tokens.isEmpty()) return tokens to emptyMap()
        val corrections = LinkedHashMap<String, String>()
        val correctedList = ArrayList<String>(tokens.size)
        for (tok in tokens) {
            val shouldSkip = !isLatinToken(tok) ||
                tok.length < 3 ||
                KNOWN_AUTOCORRECT_SET.contains(tok) ||
                isKnownInIndex(tok)
            if (shouldSkip) {
                correctedList.add(tok)
            } else {
                val fix = autoCorrectToken(tok)
                if (fix != null && fix != tok) {
                    corrections[tok] = fix
                    correctedList.add(fix)
                } else {
                    correctedList.add(tok)
                }
            }
        }
        return correctedList to corrections
    }
}

